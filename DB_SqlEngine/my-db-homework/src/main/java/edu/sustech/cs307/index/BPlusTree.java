package edu.sustech.cs307.index;

import java.util.*;

/**
 * 泛型内存 B+ 树，支持非唯一索引与叶子链表范围扫描。
 * 由 InMemoryOrderedIndex 封装调用，并附加 JSON 持久化层。
 */
public class BPlusTree<K, V> {

    private Node root;
    private final int order;
    private final int minKeys;
    private int size;
    private final Comparator<K> comparator;

    public BPlusTree(int order, Comparator<K> comparator) {
        this.order = order;
        this.minKeys = (order + 1) / 2;
        this.comparator = comparator;
        this.root = null;
        this.size = 0;
    }

    /** B+ 树节点抽象基类，持有 key 列表，叶子/内部节点继承自此类。 */
    private abstract class Node {
        List<K> keys;
        Node() { this.keys = new ArrayList<>(); }
        abstract boolean isLeaf();
    }

    /** 内部节点：持有子节点引用列表，children.size() == keys.size() + 1。 */
    private class InternalNode extends Node {
        List<Node> children;
        InternalNode() {
            super();
            this.children = new ArrayList<>();
        }
        @Override boolean isLeaf() { return false; }
    }

    /** 叶子节点：持有 value 列表和指向下一叶子节点的 next 指针，支持链式范围扫描。 */
    private class LeafNode extends Node {
        List<V> values;
        LeafNode next;
        LeafNode() {
            super();
            this.values = new ArrayList<>();
            this.next = null;
        }
        @Override boolean isLeaf() { return true; }
    }

    /** 分裂操作的返回值，携带提升的 key 和拆分出的新节点。 */
    private class SplitInfo {
        final K promotedKey;
        final Node newNode;
        SplitInfo(K promotedKey, Node newNode) {
            this.promotedKey = promotedKey;
            this.newNode = newNode;
        }
    }

    /** 插入键值对。若 key 已存在则覆盖 value；插入后若触发分裂则逐级向上传播。 */
    public void insert(K key, V value) {
        if (root == null) {
            LeafNode leaf = new LeafNode();
            leaf.keys.add(key);
            leaf.values.add(value);
            root = leaf;
            size = 1;
            return;
        }
        SplitInfo split = insertRecursive(root, key, value);
        if (split != null) {
            InternalNode newRoot = new InternalNode();
            newRoot.keys.add(split.promotedKey);
            newRoot.children.add(root);
            newRoot.children.add(split.newNode);
            root = newRoot;
        }
    }

    /** 精确查找 key 对应的 value，找不到返回 null。 */
    public V search(K key) {
        LeafNode leaf = findLeaf(key);
        if (leaf == null) return null;
        int pos = indexOfKey(leaf.keys, key);
        if (pos >= 0) return leaf.values.get(pos);
        return null;
    }

    /** 删除指定 key。删除后若节点 key 不足 minKeys，触发 borrow/merge 操作。 */
    public boolean delete(K key) {
        if (root == null) return false;
        boolean deleted = deleteRecursive(root, key);
        if (deleted) size--;
        if (root instanceof InternalNode in && in.keys.isEmpty()) {
            root = in.children.get(0);
        }
        if (root instanceof LeafNode leaf && leaf.keys.isEmpty()) {
            root = null;
        }
        return deleted;
    }

    /**
     * 范围查找 [low, high]。loEq/hiEq 控制边界是否包含等号。
     * 利用叶子链表的 next 指针顺序遍历，无需回溯内部节点。
     */
    public List<Map.Entry<K, V>> rangeSearch(K low, K high, boolean loEq, boolean hiEq) {
        List<Map.Entry<K, V>> results = new ArrayList<>();
        if (root == null) return results;

        LeafNode leaf = findLeaf(low);
        if (leaf == null) return results;

        while (leaf != null) {
            for (int i = 0; i < leaf.keys.size(); i++) {
                K key = leaf.keys.get(i);
                int cmpLo = compare(key, low);
                int cmpHi = compare(key, high);

                boolean aboveLow = loEq ? cmpLo >= 0 : cmpLo > 0;
                boolean belowHigh = hiEq ? cmpHi <= 0 : cmpHi < 0;

                if (aboveLow && belowHigh) {
                    results.add(Map.entry(key, leaf.values.get(i)));
                }
                if (!belowHigh) return results;
            }
            leaf = leaf.next;
        }
        return results;
    }

    /** 返回按 key 升序遍历所有条目的迭代器，利用叶子链表 next 指针顺序扫描。 */
    public Iterator<Map.Entry<K, V>> entryIterator() {
        if (root == null) return Collections.emptyIterator();
        LeafNode first = findFirstLeaf();
        return new Iterator<>() {
            private LeafNode leaf = first;
            private int idx = 0;

            @Override
            public boolean hasNext() {
                while (leaf != null && idx >= leaf.keys.size()) {
                    leaf = leaf.next;
                    idx = 0;
                }
                return leaf != null;
            }

            @Override
            public Map.Entry<K, V> next() {
                if (!hasNext()) throw new NoSuchElementException();
                Map.Entry<K, V> entry = Map.entry(leaf.keys.get(idx), leaf.values.get(idx));
                idx++;
                return entry;
            }
        };
    }

    public int size() { return size; }

    /** 分层打印 B+ 树结构（调试用），BFS 遍历，标注 Root/Internal/Leaves 层级。 */
    public String print() {
        if (root == null) return "(empty tree)";
        StringBuilder sb = new StringBuilder();
        Queue<Node> queue = new LinkedList<>();
        queue.add(root);
        int level = 0;
        int totalLevels = computeDepth(root);
        while (!queue.isEmpty()) {
            int sz = queue.size();
            List<Node> levelNodes = new ArrayList<>();
            for (int i = 0; i < sz; i++) {
                Node node = queue.poll();
                levelNodes.add(node);
                if (node instanceof InternalNode in) {
                    for (Node child : in.children) queue.add(child);
                }
            }
            String label = level == 0 ? "Root" : (level == totalLevels - 1 ? "Leaves" : "Internal");
            sb.append("  \u25BC Level ").append(level).append(" (").append(label)
              .append(") ").append("-".repeat(Math.max(0, 48 - sb.length() % 56))).append("\n");
            for (int i = 0; i < levelNodes.size(); i++) {
                Node node = levelNodes.get(i);
                if (node.isLeaf()) {
                    LeafNode leaf = (LeafNode) node;
                    String nextInfo = leaf.next != null ? (" \u2192 Leaf #" + (i + 2)) : " \u2192 (end)";
                    sb.append("  [Leaf #").append(i + 1).append("]  keys: ")
                      .append(leaf.keys.size());
                    if (leaf.keys.size() > 0) {
                        sb.append("  [");
                        for (int j = 0; j < leaf.keys.size(); j++) {
                            if (j > 0) sb.append(" | ");
                            sb.append(leaf.keys.get(j));
                        }
                        sb.append("]");
                    }
                    sb.append(nextInfo).append("\n");
                } else {
                    InternalNode in = (InternalNode) node;
                    sb.append("  [Internal #").append(i + 1).append("]  keys: ")
                      .append(in.keys.size()).append("  children: ").append(in.children.size());
                    if (in.keys.size() > 0) {
                        sb.append("  [");
                        for (int j = 0; j < in.keys.size(); j++) {
                            if (j > 0) sb.append(" | ");
                            sb.append(in.keys.get(j));
                        }
                        sb.append("]");
                    }
                    sb.append("\n");
                }
            }
            sb.append("\n");
            level++;
        }
        return sb.toString();
    }

    /** 递归计算树高（调试用）。 */
    private int computeDepth(Node node) {
        if (node == null) return 0;
        if (node.isLeaf()) return 1;
        return 1 + computeDepth(((InternalNode) node).children.get(0));
    }

    private int compare(K a, K b) {
        return comparator.compare(a, b);
    }

    /** 沿内部节点逐级下降，定位 key 所在（或应插入的）叶子节点。 */
    private LeafNode findLeaf(K key) {
        Node node = root;
        while (node != null && !node.isLeaf()) {
            InternalNode in = (InternalNode) node;
            node = in.children.get(findChildIndex(in, key));
        }
        return (LeafNode) node;
    }

    /** 从根节点沿最左子节点下降，找到第一个叶子节点（entryIterator 用）。 */
    private LeafNode findFirstLeaf() {
        Node node = root;
        while (node != null && !node.isLeaf()) {
            node = ((InternalNode) node).children.get(0);
        }
        return (LeafNode) node;
    }

    /** 二分查找 key 在内部节点中对应的子节点下标。若 key 存在于 keys，返回 idx+1；否则返回插入点。 */
    private int findChildIndex(InternalNode node, K key) {
        int idx = Collections.binarySearch(node.keys, key, comparator);
        if (idx < 0) idx = -idx - 1;
        else idx = idx + 1;
        return idx;
    }

    /** 二分查找 key 在 key 列表中的精确位置，找不到返回 -1。 */
    private int indexOfKey(List<K> keys, K key) {
        int idx = Collections.binarySearch(keys, key, comparator);
        return idx >= 0 ? idx : -1;
    }

    /** 二分查找 key 在 key 列表中的插入位置（允许重复 key 时返回已存在位置）。 */
    private int insertPos(List<K> keys, K key) {
        int idx = Collections.binarySearch(keys, key, comparator);
        return idx >= 0 ? idx : (-idx - 1);
    }

    /** 递归插入算法：自顶向下找到目标叶子节点插入，自底向上传播分裂结果。 */
    private SplitInfo insertRecursive(Node node, K key, V value) {
        if (node.isLeaf()) {
            // 到达叶子节点：找到插入位置
            LeafNode leaf = (LeafNode) node;
            int pos = insertPos(leaf.keys, key);
            if (pos < leaf.keys.size() && compare(leaf.keys.get(pos), key) == 0) {
                // key 已存在，覆盖 value（不再传播分裂）
                leaf.values.set(pos, value);
                return null;
            }
            // 插入新 key-value
            leaf.keys.add(pos, key);
            leaf.values.add(pos, value);
            size++;

            // 叶子节点 key 数量未超 order，无需分裂
            if (leaf.keys.size() <= order) return null;
            // 叶子节点溢出，执行分裂
            return splitLeaf(leaf);
        } else {
            // 内部节点：二分查找目标子节点
            InternalNode in = (InternalNode) node;
            int childIdx = findChildIndex(in, key);
            // 递归插入子节点
            SplitInfo split = insertRecursive(in.children.get(childIdx), key, value);
            if (split == null) return null;

            // 子节点发生了分裂，将提升的 key 和新节点插入当前内部节点
            in.keys.add(childIdx, split.promotedKey);
            in.children.add(childIdx + 1, split.newNode);

            // 内部节点 key 数量未超 order，无需继续分裂
            if (in.keys.size() <= order) return null;
            // 内部节点溢出，执行分裂并继续向上传播
            return splitInternal(in);
        }
    }

    /** 分裂叶子节点：中位切分 key/value，保留前半在旧节点，后半移至新节点，维护 next 链表。 */
    private SplitInfo splitLeaf(LeafNode leaf) {
        LeafNode newLeaf = new LeafNode();
        int mid = leaf.keys.size() / 2;

        // 后半部分 key/value 迁移到新叶子
        newLeaf.keys.addAll(leaf.keys.subList(mid, leaf.keys.size()));
        newLeaf.values.addAll(leaf.values.subList(mid, leaf.values.size()));

        // 清除旧叶子的后半部分
        leaf.keys.subList(mid, leaf.keys.size()).clear();
        leaf.values.subList(mid, leaf.values.size()).clear();

        // 维护叶子链表：旧叶子 -> 新叶子 -> 原旧叶子的 next
        newLeaf.next = leaf.next;
        leaf.next = newLeaf;

        // 返回新叶子的第一个 key 作为提升 key
        return new SplitInfo(newLeaf.keys.get(0), newLeaf);
    }

    /** 分裂内部节点：中位切分，中位 key 提升到父节点，其余分给新节点。 */
    private SplitInfo splitInternal(InternalNode node) {
        InternalNode newNode = new InternalNode();
        int mid = node.keys.size() / 2;
        // 中位 key 提升到父节点
        K promoteKey = node.keys.get(mid);

        // mid+1 及其后的 key 和子节点迁移到新节点
        newNode.keys.addAll(node.keys.subList(mid + 1, node.keys.size()));
        newNode.children.addAll(node.children.subList(mid + 1, node.children.size()));

        // 清除旧节点的提升 key 及之后的部分（含 mid 位置的 key 和 mid+1 位置的 children）
        node.keys.subList(mid, node.keys.size()).clear();
        node.children.subList(mid + 1, node.children.size()).clear();

        return new SplitInfo(promoteKey, newNode);
    }

    /** 递归删除算法：自顶向下找到叶子并删除，回溯时检查子节点是否低于 minKeys。 */
    private boolean deleteRecursive(Node node, K key) {
        if (node.isLeaf()) {
            // 到达叶子节点：二分查找并删除
            LeafNode leaf = (LeafNode) node;
            int pos = indexOfKey(leaf.keys, key);
            if (pos < 0) return false;
            leaf.keys.remove(pos);
            leaf.values.remove(pos);
            return true;
        } else {
            // 内部节点：二分查找子节点，递归删除
            InternalNode in = (InternalNode) node;
            int childIdx = findChildIndex(in, key);
            Node child = in.children.get(childIdx);

            boolean deleted = deleteRecursive(child, key);
            if (!deleted) return false;

            // 回溯：子节点 key 不足 minKeys，触发借或合并
            if (child.keys.size() < minKeys) {
                handleUnderflow(in, childIdx);
            }
            return true;
        }
    }

    /** 处理下溢：优先从兄弟借 key，否则合并。 */
    private void handleUnderflow(InternalNode parent, int childIdx) {
        Node child = parent.children.get(childIdx);
        Node leftSibling = childIdx > 0 ? parent.children.get(childIdx - 1) : null;
        Node rightSibling = childIdx < parent.children.size() - 1
                ? parent.children.get(childIdx + 1) : null;

        // 优先：左兄弟富裕，从左借
        if (leftSibling != null && leftSibling.keys.size() > minKeys) {
            borrowFromLeft(parent, childIdx);
            return;
        }
        // 其次：右兄弟富裕，从右借
        if (rightSibling != null && rightSibling.keys.size() > minKeys) {
            borrowFromRight(parent, childIdx);
            return;
        }
        // 兄弟都不富裕，执行合并
        if (leftSibling != null) {
            mergeWithLeft(parent, childIdx);
        } else if (rightSibling != null) {
            mergeWithRight(parent, childIdx);
        }
    }

    /**
     * 从左兄弟借一个 key。
     * 叶子节点：直接搬运最后一个 key-value，更新父节点分隔 key 为被借后 child 的首 key。
     * 内部节点：左兄弟最后一个 key 下沉到父节点分隔位，原分隔 key 下放到 child 首位，子节点一并转移。
     */
    @SuppressWarnings("unchecked")
    private void borrowFromLeft(InternalNode parent, int childIdx) {
        Node left = parent.children.get(childIdx - 1);
        Node child = parent.children.get(childIdx);
        K separator = parent.keys.get(childIdx - 1);

        if (left.isLeaf() && child.isLeaf()) {
            LeafNode leftLeaf = (LeafNode) left;
            LeafNode childLeaf = (LeafNode) child;

            // 从左叶子取最后一个 key-value
            K borrowedKey = leftLeaf.keys.remove(leftLeaf.keys.size() - 1);
            V borrowedVal = leftLeaf.values.remove(leftLeaf.values.size() - 1);

            // 插入到 child 叶子的首位
            childLeaf.keys.add(0, borrowedKey);
            childLeaf.values.add(0, borrowedVal);

            // 更新父节点分隔 key 为 child 的新首 key
            parent.keys.set(childIdx - 1, childLeaf.keys.get(0));
        } else {
            InternalNode leftIn = (InternalNode) left;
            InternalNode childIn = (InternalNode) child;

            // 左内部节点最后一个 key 上移至父分隔位
            K borrowedKey = leftIn.keys.remove(leftIn.keys.size() - 1);
            // 左内部节点最后一个子节点随 key 一起转移
            Node borrowedChild = leftIn.children.remove(leftIn.children.size() - 1);

            // 父分隔 key 下放到 child 首位
            childIn.keys.add(0, separator);
            childIn.children.add(0, borrowedChild);

            // 更新父分隔 key 为上移的 borrowedKey
            parent.keys.set(childIdx - 1, borrowedKey);
        }
    }

    /**
     * 从右兄弟借一个 key。
     * 叶子节点：搬运第一个 key-value 到 child 末尾，更新父分隔 key 为右兄弟新首 key。
     * 内部节点：右兄弟第一个 key 上移至父分隔位，原分隔 key 下放到 child 末尾。
     */
    @SuppressWarnings("unchecked")
    private void borrowFromRight(InternalNode parent, int childIdx) {
        Node child = parent.children.get(childIdx);
        Node right = parent.children.get(childIdx + 1);
        K separator = parent.keys.get(childIdx);

        if (child.isLeaf() && right.isLeaf()) {
            LeafNode childLeaf = (LeafNode) child;
            LeafNode rightLeaf = (LeafNode) right;

            // 从右叶子取第一个 key-value
            K borrowedKey = rightLeaf.keys.remove(0);
            V borrowedVal = rightLeaf.values.remove(0);

            // 追加到 child 叶子末尾
            childLeaf.keys.add(borrowedKey);
            childLeaf.values.add(borrowedVal);

            // 更新父分隔 key 为右兄弟新首 key
            parent.keys.set(childIdx, rightLeaf.keys.get(0));
        } else {
            InternalNode childIn = (InternalNode) child;
            InternalNode rightIn = (InternalNode) right;

            // 右兄弟第一个 key 上移到父分隔位
            K borrowedKey = rightIn.keys.remove(0);
            // 右兄弟第一个子节点随 key 转移
            Node borrowedChild = rightIn.children.remove(0);

            // 父分隔 key 下放到 child 末尾
            childIn.keys.add(separator);
            childIn.children.add(borrowedChild);

            // 更新父分隔 key 为上移的 borrowedKey
            parent.keys.set(childIdx, borrowedKey);
        }
    }

    /**
     * 将 child 合并到左兄弟。
     * 叶子节点：child 的 key/value 全部追加到左兄弟，更新 next 指针，删除父分隔 key。
     * 内部节点：父分隔 key 下放到左兄弟，再追加 child 的全部 key/children。
     */
    @SuppressWarnings("unchecked")
    private void mergeWithLeft(InternalNode parent, int childIdx) {
        Node left = parent.children.get(childIdx - 1);
        Node child = parent.children.get(childIdx);

        if (left.isLeaf()) {
            LeafNode leftLeaf = (LeafNode) left;
            LeafNode childLeaf = (LeafNode) child;

            // child 全部 key/value 追加到左叶子
            leftLeaf.keys.addAll(childLeaf.keys);
            leftLeaf.values.addAll(childLeaf.values);
            // 跳过 child，链表指向 child 的原 next
            leftLeaf.next = childLeaf.next;
            // 删除父节点中指向 child 的分隔 key
            parent.keys.remove(childIdx - 1);
        } else {
            InternalNode leftIn = (InternalNode) left;
            InternalNode childIn = (InternalNode) child;

            // 父分隔 key 下放到左兄弟（位于 child 数据之前）
            K separator = parent.keys.remove(childIdx - 1);
            leftIn.keys.add(separator);
            // 追加 child 的全部 key 和 children
            leftIn.keys.addAll(childIn.keys);
            leftIn.children.addAll(childIn.children);
        }
        // 从父节点移除 child 引用
        parent.children.remove(childIdx);
    }

    /**
     * 将右兄弟合并到 child。
     * 逻辑与 mergeWithLeft 对称：父分隔 key 下放到 child，右兄弟数据全部并入。
     */
    @SuppressWarnings("unchecked")
    private void mergeWithRight(InternalNode parent, int childIdx) {
        Node child = parent.children.get(childIdx);
        Node right = parent.children.get(childIdx + 1);

        if (child.isLeaf()) {
            LeafNode childLeaf = (LeafNode) child;
            LeafNode rightLeaf = (LeafNode) right;

            // 右叶子全部 key/value 追加到 child
            childLeaf.keys.addAll(rightLeaf.keys);
            childLeaf.values.addAll(rightLeaf.values);
            // child 跳过右兄弟
            childLeaf.next = rightLeaf.next;
            parent.keys.remove(childIdx);
        } else {
            InternalNode childIn = (InternalNode) child;
            InternalNode rightIn = (InternalNode) right;

            // 父分隔 key 下放到 child
            K separator = parent.keys.remove(childIdx);
            childIn.keys.add(separator);
            // 追加右兄弟的全部 key 和 children
            childIn.keys.addAll(rightIn.keys);
            childIn.children.addAll(rightIn.children);
        }
        // 从父节点移除右兄弟引用
        parent.children.remove(childIdx + 1);
    }
}
