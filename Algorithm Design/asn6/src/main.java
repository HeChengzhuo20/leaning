import java.io.*;
import java.util.StringTokenizer;

public class main {
    public static void main(String[] args) {
        QReader in = new QReader();
        QWriter out = new QWriter();

        int lower = in.nextInt();
        int upper = in.nextInt();
        int n = in.nextInt();

        // 构建前缀和数组，长度为 n+1，preSum[0] 默认为 0
        // 累加的利润总和可能会非常大，必须使用 long 类型防止溢出
        long[] preSum = new long[n + 1];
        for (int i = 0; i < n; i++) {
            preSum[i + 1] = preSum[i] + in.nextLong();
        }

        // 用于归并排序的辅助数组
        long[] temp = new long[n + 1];

        long result = mergeSortAndCount(preSum, temp, 0, n, lower, upper);

        out.println(result);
        out.close();
    }

    private static long mergeSortAndCount(long[] preSum, long[] temp, int left, int right, int lower, int upper) {
        // 如果区间内只有一个元素，不产生区间对，返回 0
        if (left >= right) {
            return 0;
        }

        int mid = left + (right - left) / 2;

        // 递归对左右两半进行分治，并把它们各自内部合法的区间数加起来
        long count = mergeSortAndCount(preSum, temp, left, mid, lower, upper)
                + mergeSortAndCount(preSum, temp, mid + 1, right, lower, upper);

        // 统计跨越左右两部分的合法区间对数
        // 此时 left 到 mid 是有序的，mid + 1 到 right 也是有序的
        int l = mid + 1;
        int r = mid + 1;
        // 遍历左半边的每一个元素 preSum[i]
        for (int i = left; i <= mid; i++) {
            // 寻找右半部分下界，找到第一个满足 preSum[l] - preSum[i] >= lower 的位置
            while (l <= right && preSum[l] - preSum[i] < lower) {
                l++;
            }
            // 寻找右半部分上界，找到第一个满足 preSum[r] - preSum[i] > upper 的位置
            while (r <= right && preSum[r] - preSum[i] <= upper) {
                r++;
            }
            // [l, r) 之间的元素即为满足条件的 preSum[j]
            count += (r - l);
        }

        // 合并供上层继续使用
        int i = left;
        int j = mid + 1;
        int p = left;
        while (i <= mid && j <= right) {
            if (preSum[i] <= preSum[j]) {
                temp[p++] = preSum[i++];
            } else {
                temp[p++] = preSum[j++];
            }
        }
        while (i <= mid) {
            temp[p++] = preSum[i++];
        }
        while (j <= right) {
            temp[p++] = preSum[j++];
        }
        // 将排好序的结果拷贝回原数组
        for (int k = left; k <= right; k++) {
            preSum[k] = temp[k];
        }

        return count;
    }
}

// 快速输入类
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

// 快速输出类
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