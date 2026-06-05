import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public class common {
}

 class BitReader {
    private int buffer = 0;
    private int count = 0;
    private final InputStream in;

    public BitReader(InputStream in) {
        this.in = in;
    }

    public int readBit() throws IOException {
        if (count == 0) {
            buffer = in.read(); // 返回0-255 的 int，如果是 -1 说明到文件末尾了
            if (buffer == -1) {
                return -1;
            }
            count = 8;
        }

        count--;
        // 提取当前最高位
        return (buffer >> count) & 1;
    }

    //读出叶子节点的字符
    public int read8Bits() throws IOException {
        int value = 0;
        for (int i = 0; i < 8; i++) {
            int bit = readBit();
            if (bit == -1) {
                throw new IOException("文件损坏或过早结束 (Unexpected EOF)");
            }
            // 将读到的 bit 拼接到最低位
            value = (value << 1) | bit;
        }
        return value;
    }

    public void close() throws IOException {
        in.close();
    }
}

class BitWriter {
    private int buffer = 0;   // 8位缓冲区
    private int count = 0;    // 当前缓冲区里的 bit 数量
    private final OutputStream out; // 输出流

    public BitWriter(OutputStream out) {
        this.out = out;
    }


    public void writeBit(int bit) throws IOException {
        // 安全保障：确保传入的值只有最后一位有效（强制转为 0 或 1）
        bit = bit & 1;

        // 核心逻辑：向左移位，并把新的 bit 放到最低位
        buffer = (buffer << 1) | bit;
        count++;

        // 凑满 8 个 bit，写入文件
        if (count == 8) {
            out.write(buffer); // write() 方法会自动只取最低的 8 位写入
            buffer = 0;
            count = 0;
        }
    }

    public void write8Bits(int byteValue) throws IOException {
        // 从最高位(第7位)到最低位(第0位)逐个拆解写入
        for (int i = 7; i >= 0; i--) {
            writeBit((byteValue >> i) & 1);
        }
    }

    /*
     处理结尾的 Padding。压缩结束前必须调用！
     */
    public void flush() throws IOException {
        if (count > 0) {
            // 将剩下的 bit 统一向左推，右侧自动补 0
            buffer = buffer << (8 - count);
            out.write(buffer);
            count = 0;
        }
        // 调用底层流的 flush，确保数据刷入磁盘
        out.flush();
    }

    public void close() throws IOException {
        flush();      // 关闭前确保最后的 Padding 已经写入
        out.close();
    }
}

class HuffmanNode implements Comparable<HuffmanNode> {
    public int byteValue;
    public int weight;
    public HuffmanNode left;
    public HuffmanNode right;
    //叶子
    public HuffmanNode(int byteValue, int weight) {
        this.byteValue = byteValue;
        this.weight = weight;
        this.left = null;
        this.right = null;
    }
    //内部
    public HuffmanNode(HuffmanNode left, HuffmanNode right) {
        // 内部节点不存储真实的字节数据，可以用 -1 占位表示无效值
        this.byteValue = -1;
        this.weight = left.weight + right.weight;
        this.left = left;
        this.right = right;
    }

    //判断是不是叶子节点
    public boolean isLeaf() {
        return this.left == null && this.right == null;
    }

    @Override
    public int compareTo(HuffmanNode other) {
        // 从小到大排序。权重小的节点会被排在优先队列的前面。
        return Integer.compare(this.weight, other.weight);
    }
}