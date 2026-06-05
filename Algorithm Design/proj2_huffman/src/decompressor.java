import java.io.*;

public class decompressor {
    public static void main(String[] args) {
        if (args.length < 2) {
            System.out.println("Usage: java decompressor <compressed_file> <output_file>");
            return;
        }

        // 动态获取脚本传进来的压缩文件路径和解压输出路径
        String inputFilePath = args[0];
        String outputFilePath = args[1];

        decompressor d=new decompressor();
        try (InputStream fis = new BufferedInputStream(new FileInputStream(inputFilePath));
             OutputStream fos = new BufferedOutputStream(new FileOutputStream(outputFilePath))){
            BitReader reader = new BitReader(fis);
            int b1 = reader.read8Bits();
            int b2 = reader.read8Bits();
            int b3 = reader.read8Bits();
            int b4 = reader.read8Bits();
            if (b1 == -1) return;
            int originalFileSize = (b1 << 24) | (b2 << 16) | (b3 << 8) | b4;
            if (originalFileSize == 0) {
                System.out.println("这是一个空文件，解压完成！");
                return;
            }
            HuffmanNode root = d.deserializeTree(reader);
            HuffmanNode current = root;
            int bytesDecoded = 0; // 记录已经成功解压了多少个字节

            // 依靠原文件大小来控制循环，抛弃末尾的 Padding bit
            while (bytesDecoded < originalFileSize) {

                // 边缘情况处理：整个文件只有一种字符

                if (root.isLeaf()) {
                    fos.write(root.byteValue);
                    bytesDecoded++;
                    reader.readBit(); // 消耗掉对应的一位占位符，一个字符的情况下我们给它的路径设为0
                    continue;
                }

                // 正常情况：读取 1 个 bit
                int bit = reader.readBit();
                if (bit == -1) {
                    throw new IOException("文件损坏：数据段意外结束");
                }

                if (bit == 0) {
                    current = current.left;
                } else {
                    current = current.right;
                }

                // 如果走到了叶子节点，说明成功破译了一个字节
                if (current.isLeaf()) {
                    // 把真实的原始字节写回硬盘
                    fos.write(current.byteValue);
                    bytesDecoded++;
                    current = root;
                }
            }

            System.out.println("解压成功！共还原字节数: " + bytesDecoded);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
    private HuffmanNode deserializeTree(BitReader reader) throws IOException {
        int bit = reader.readBit();
        if (bit == -1) {
            throw new IOException("文件损坏");
        }

        // 叶子节点
        if (bit == 1) {
            // 紧接着读8 个 bit
            int byteValue = reader.read8Bits();
            if (byteValue == -1) {
                throw new IOException("文件损坏：无法读取完整的叶子节点数据");
            }
            // 使用 HuffmanNode 的构造函数 1 创建叶子节点
            // weight已经没用了，传个 0 就行
            return new HuffmanNode(byteValue, 0);
        }
        // 内部节点
        else {
            // 递归重建左子树
            HuffmanNode left = deserializeTree(reader);
            // 递归重建右子树
            HuffmanNode right = deserializeTree(reader);

            // 使用 HuffmanNode 的构造函数 2 创建内部节点
            return new HuffmanNode(left, right);
        }
    }
}

