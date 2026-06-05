import java.io.*;
import java.util.*;
public class main {
    private static int[] head;
    private static int[] to;
    private static int[] next;
    private static int cnt = 0;

    private static int[] ai;
    private static int[] bi;
    private static int[] min_k; // 剪枝用：记录到达每个点的最小惩罚值

    private static final int MAX_HEAP = 2000000;
    private static int[] heap_u = new int[MAX_HEAP];
    private static int[] heap_c = new int[MAX_HEAP];
    private static int[] heap_k = new int[MAX_HEAP];
    private static int heap_size = 0;

    // 弹出堆顶元素时，将值暂存到这三个全局变量中
    private static int pop_u, pop_c, pop_k;

    public static void main(String[] args) {
        QReader in = new QReader();
        QWriter out = new QWriter();

        int n = in.nextInt();
        int m = in.nextInt();

        ai = new int[n + 1];
        bi = new int[n + 1];
        min_k = new int[n + 1];

        for (int i = 1; i <= n; i++) {
            ai[i] = in.nextInt();
            min_k[i] = Integer.MAX_VALUE;
        }
        for (int i = 1; i <= n; i++) {
            bi[i] = in.nextInt();
        }

        head = new int[n + 1];
        to = new int[2 * m];
        next = new int[2 * m];
        Arrays.fill(head, -1);

        for (int i = 0; i < m; i++) {
            int a = in.nextInt();
            int b = in.nextInt();
            addUndirectedEdge(a, b);
        }

        // 初始状态入堆
        pushHeap(1, 0, 0);

        while (heap_size > 0) {
            popHeap();
            int u = pop_u;
            int c = pop_c;
            int k = pop_k;

            // 到达终点，直接输出最优解
            if (u == n) {
                out.println(c);
                out.close();
                return;
            }

            //剪枝
            if (k >= min_k[u]) continue;
            min_k[u] = k;

            // 3. 扩展邻居节点
            for (int i = head[u]; i != -1; i = next[i]) {
                int v = to[i];
                int new_c = c + ai[v] + k;
                int new_k = k + bi[v];

                // 提前剪枝后入堆
                if (new_k < min_k[v]) {
                    pushHeap(v, new_c, new_k);
                }
            }
        }
        out.close();
    }

    public static void addEdge(int u, int v) {
        to[cnt] = v;
        next[cnt] = head[u];
        head[u] = cnt;
        cnt++;
    }

    public static void addUndirectedEdge(int u, int v) {
        addEdge(u, v);
        addEdge(v, u);
    }


    public static void pushHeap(int u, int c, int k) {
        int i = heap_size++;
        while (i > 0) {
            int parent = (i - 1) / 2;
            // 如果父节点的代价已经比当前要插入的代价小或相等，说明找对位置了
            if (heap_c[parent] <= c) break;

            // 否则把父节点拉下来
            heap_u[i] = heap_u[parent];
            heap_c[i] = heap_c[parent];
            heap_k[i] = heap_k[parent];
            i = parent;
        }
        // 放到最终位置
        heap_u[i] = u;
        heap_c[i] = c;
        heap_k[i] = k;
    }

    public static void popHeap() {
        // 记录堆顶
        pop_u = heap_u[0];
        pop_c = heap_c[0];
        pop_k = heap_k[0];

        heap_size--;
        if (heap_size == 0) return;

        // 取出最后一个元素，准备从堆顶开始下沉
        int last_u = heap_u[heap_size];
        int last_c = heap_c[heap_size];
        int last_k = heap_k[heap_size];

        int i = 0;
        while (i * 2 + 1 < heap_size) {
            int left = i * 2 + 1;
            int right = i * 2 + 2;
            int minChild = left;

            // 找到代价较小的那个子节点
            if (right < heap_size && heap_c[right] < heap_c[left]) {
                minChild = right;
            }

            // 如果最后一个元素的代价比最小的子节点还要小或相等，下沉结束
            if (last_c <= heap_c[minChild]) break;

            // 否则把较小的子节点提上去
            heap_u[i] = heap_u[minChild];
            heap_c[i] = heap_c[minChild];
            heap_k[i] = heap_k[minChild];
            i = minChild;
        }
        // 放到最终位置
        heap_u[i] = last_u;
        heap_c[i] = last_c;
        heap_k[i] = last_k;
    }
}
class QReader {
    private BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
    private StringTokenizer tokenizer = new StringTokenizer("");

    private String innerNextLine() {
        try {
            return reader.readLine();
        } catch (IOException e) {
            return null;
        }
    }

    public boolean hasNext() {
        while (!tokenizer.hasMoreTokens()) {
            String nextLine = innerNextLine();
            if (nextLine == null) {
                return false;
            }
            tokenizer = new StringTokenizer(nextLine);
        }
        return true;
    }

    public String nextLine() {
        tokenizer = new StringTokenizer("");
        return innerNextLine();
    }

    public String next() {
        hasNext();
        return tokenizer.nextToken();
    }

    public int nextInt() {
        return Integer.parseInt(next());
    }

    public long nextLong() {
        return Long.parseLong(next());
    }
}

class QWriter implements Closeable {
    private BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(System.out));

    public void print(Object object) {
        try {
            writer.write(object.toString());
        } catch (IOException e) {
            return;
        }
    }

    public void println(Object object) {
        try {
            writer.write(object.toString());
            writer.write("\n");
        } catch (IOException e) {
            return;
        }
    }

    @Override
    public void close() {
        try {
            writer.close();
        } catch (IOException e) {
            return;
        }
    }
}
