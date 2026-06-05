import java.io.*;
import java.util.PriorityQueue;

public class compressor {
    private int[] frequencies=new int[256];
    private String[] codeTable=new String[256];
    //1.统计频率。2.建huffmanTree.3.write
    public static void main(String[] args) {
        if (args.length < 2) {
            System.out.println("Usage: java compressor <input_file> <output_file>");
            return;
        }

        // 动态获取外部脚本传进来的输入和输出路径
        String filePath = args[0];
        String outputFilePath = args[1];

        compressor c=new compressor();
        try {
            c.countFrequencies(filePath);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        HuffmanNode root= c.buildTree(c.frequencies);
        c.generateCodes(root,"");

        File inFile = new File(filePath);
        int originalFileSize = (int) inFile.length();
        try (OutputStream fos = new BufferedOutputStream(new FileOutputStream(outputFilePath))) {
            BitWriter writer = new BitWriter(fos);

            // 写入 4 字节的原文件大小 (把 int 拆成 4 个 byte 写进去)
            writer.write8Bits((originalFileSize >> 24) & 0xFF);
            writer.write8Bits((originalFileSize >> 16) & 0xFF);
            writer.write8Bits((originalFileSize >> 8) & 0xFF);
            writer.write8Bits(originalFileSize & 0xFF);

            // 序列化哈夫曼树写入文件

            c.serializeTree(root, writer);

            // 打开原文件开始读
            try (InputStream fis = new BufferedInputStream(new FileInputStream(filePath))) {
                int byteRead;
                while ((byteRead = fis.read()) != -1) {
                    String bitString = c.codeTable[byteRead];
                    for (int i = 0; i < bitString.length(); i++) {
                        if (bitString.charAt(i) == '0') {
                            writer.writeBit(0);
                        } else {
                            writer.writeBit(1);
                        }
                    }
                }
            }
            writer.flush();
            File outFile = new File(outputFilePath);
            long compressedFileSize = outFile.length(); // 获取压缩后在硬盘上的真实大小
            System.out.println("压缩完成！"+originalFileSize+"字节压缩至"+compressedFileSize+"字节");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    //这里采用前序遍历
    private void serializeTree(HuffmanNode root, BitWriter writer) throws IOException {
        if (root == null) {
            return;
        }

        // 叶子节点
        if (root.isLeaf()) {
            writer.writeBit(1);
            writer.write8Bits(root.byteValue);
        }
        // 内部节点
        else {
            writer.writeBit(0);
            serializeTree(root.left, writer);
            serializeTree(root.right, writer);
        }
    }

    private  void countFrequencies(String inputFilePath) throws IOException {
        // 打开原文件进行读取（务必使用 BufferedInputStream 加速）
        try (InputStream fis = new BufferedInputStream(new FileInputStream(inputFilePath))) {
            int byteRead;
            // fis.read() 每次读出一个 0-255 的整数。如果读到 -1，说明文件到底了
            while ((byteRead = fis.read()) != -1) {
                frequencies[byteRead]++; // 直接把读到的字节值当作数组下标，对应计数器 +1
            }
        }
    }
    private HuffmanNode buildTree(int[] freqs) {
        // 创建优先队列（最小堆）。
        // HuffmanNode 已经实现了 Comparable 接口，队列会自动按 weight 从小到大排序
        PriorityQueue<HuffmanNode> minHeap = new PriorityQueue<>();

        // 遍历 256 个可能的字节
        for (int i = 0; i < 256; i++) {
            if (freqs[i] > 0) {
                // 创建叶子节点，并加入最小堆
                minHeap.add(new HuffmanNode(i, freqs[i]));
            }
        }

        // 如果是一个完全空的文件
        if (minHeap.isEmpty()) {
            return null;
        }

        // 不断合并
        while (minHeap.size() > 1) {
            // 弹出权重最小的两个节点
            HuffmanNode left = minHeap.poll();
            HuffmanNode right = minHeap.poll();

            // 将它们合并成一个新的内部节点
            HuffmanNode parent = new HuffmanNode(left, right);

            // 把合并后的新节点扔回堆里，参与下一次排序和合并
            minHeap.add(parent);
        }

        // 哈夫曼树的根节点
        return minHeap.poll();
    }
    private void generateCodes(HuffmanNode node, String currentPath) {
        if (node == null) return;

        if (node.isLeaf()) {
            // 树只有一个节点，路径是空的
            if (currentPath.isEmpty()) {
                codeTable[node.byteValue] = "0"; // 强行给它一个 0
            } else {
                // 把路径存入数组中对应的位置
                codeTable[node.byteValue] = currentPath;
            }
            return;
        }
        // 往左走，路径追加 "0"
        generateCodes(node.left, currentPath + "0");
        // 往右走，路径追加 "1"
        generateCodes(node.right, currentPath + "1");
    }
}
