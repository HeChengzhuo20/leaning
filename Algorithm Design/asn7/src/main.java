import java.io.*;
import java.util.PriorityQueue;
import java.util.StringTokenizer;

public class main {
    public static void main(String[] args) {
        QReader in = new QReader();
        QWriter out = new QWriter();
        int n = in.nextInt();
        long a = in.nextInt();
        long b = in.nextInt();
        long c = in.nextInt();

        PriorityQueue<int[]> pq = new PriorityQueue<>((arr1, arr2) -> arr1.length - arr2.length);

        for (int i = 1; i <= n; i++) {
            long mul = a * i * i + b * i + c;
            int size = transformSize(mul);
            int[] arr = transform(mul, size);
            pq.add(arr);
        }

        while (pq.size() > 1) {
            int[] num1 = pq.poll();
            int[] num2 = pq.poll();
            pq.add(Karatsuba(num1, num2));
        }

        int[] result = pq.poll();
        printResult(result, out);
        out.close();
    }

    private static int[] Karatsuba(int[] x, int[] y) {

        if (x.length <= 32 || y.length <= 32) {
            return standardMultiply(x, y);
        }

        int m = Math.max(x.length, y.length) / 2;

        int[] low1 = splitArray(x, 0, m);
        int[] high1 = splitArray(x, m, x.length);
        int[] low2 = splitArray(y, 0, m);
        int[] high2 = splitArray(y, m, y.length);

        int[] z0 = Karatsuba(low1, low2);
        int[] z2 = Karatsuba(high1, high2);

        int[] sum1 = add(low1, high1);
        int[] sum2 = add(low2, high2);


        int[] z1 = Karatsuba(sum1, sum2);
        z1 = subInPlace(z1, z0);
        z1 = subInPlace(z1, z2);
        return combine(z0, z1, z2, m);
    }
    private static int[] combine(int[] z0, int[] z1, int[] z2, int m) {
        int len = Math.max(z2.length + 2 * m, Math.max(z1.length + m, z0.length));
        int[] res = new int[len + 2];
        for (int i = 0; i < z0.length; i++) res[i] += z0[i];
        for (int i = 0; i < z1.length; i++) res[i + m] += z1[i];
        for (int i = 0; i < z2.length; i++) res[i + 2 * m] += z2[i];
        int carry = 0;
        for (int i = 0; i < res.length; i++) {
            int sum = res[i] + carry;
            if (sum >= 10000) {
                res[i] = sum % 10000;
                carry = sum / 10000;
            } else {
                res[i] = sum;
                carry = 0;
            }
        }
        return trim(res);
    }

    // 传统 乘法
    private static int[] standardMultiply(int[] x, int[] y) {
        int[] res = new int[x.length + y.length];
        for (int i = 0; i < x.length; i++) {
            long carry = 0;
            for (int j = 0; j < y.length; j++) {
                long sum = (long) res[i + j] + (long) x[i] * y[j] + carry;
                res[i + j] = (int) (sum % 10000);
                carry = sum / 10000;
            }
            if (carry > 0) {
                res[i + y.length] += (int) carry;
            }
        }
        return trim(res);
    }

    //大数加法
    private static int[] add(int[] x, int[] y) {
        int len = Math.max(x.length, y.length);
        int[] res = new int[len + 1];
        int carry = 0;
        for (int i = 0; i < len; i++) {
            int sum = carry;
            if (i < x.length) sum += x[i];
            if (i < y.length) sum += y[i];
            res[i] = sum % 10000;
            carry = sum / 10000;
        }
        res[len] = carry;
        return trim(res);
    }

    // 大数减法
    private static int[] subInPlace(int[] x, int[] y) {
        int borrow = 0;
        for (int i = 0; i < x.length; i++) {
            int diff = x[i] - borrow - (i < y.length ? y[i] : 0);
            if (diff < 0) {
                diff += 10000;
                borrow = 1;
            } else {
                borrow = 0;
            }
            x[i] = diff;
        }
        return trim(x); // 只有当最高位归零时才会产生一次必要的复制
    }

    // 数组切片
    private static int[] splitArray(int[] arr, int start, int end) {
        if (start >= arr.length) return new int[]{0};
        int actualEnd = Math.min(end, arr.length);
        int[] res = new int[actualEnd - start];
        System.arraycopy(arr, start, res, 0, actualEnd - start);
        return trim(res);
    }



    // 去除前导零
    private static int[] trim(int[] arr) {
        int i = arr.length - 1;
        while (i > 0 && arr[i] == 0) i--;
        if (i == arr.length - 1) {
            return arr;
        }
        int[] res = new int[i + 1];
        System.arraycopy(arr, 0, res, 0, i + 1);
        return res;
    }

    private static int transformSize(long large) {
        int cnt = 1;
        while (large / 10000 > 0) {
            cnt++;
            large /= 10000;
        }
        return cnt;
    }

    private static int[] transform(long large, int cnt) {
        int[] arr = new int[cnt];
        int index = 0;
        while (cnt-- > 0) {
            arr[index] = (int) (large % 10000);
            large /= 10000;
            index++;
        }
        return arr;
    }

    private static void printResult(int[] res, QWriter out) {
        // 最高位不需要补零
        out.print(res[res.length - 1]);
        // 后续位数需要补足 4 位，比如 5 应该输出为 0005
        for (int i = res.length - 2; i >= 0; i--) {
            out.print(String.format("%04d", res[i]));
        }
        out.println("");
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
