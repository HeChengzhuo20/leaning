import java.io.*;
import java.util.StringTokenizer;

public class divide_conquer {
    private static int[] arr;
    private static int[] temp;
    private static long inverse;

    public static void main(String[] args) {
        boolean readFile = true;
        if(readFile){
            String filePath ="D:/code/java课程学习/test/Algorithm Design/week9/1.in" ;
            File file = new File(filePath);

            if (file.exists()) {
                try {
                    System.setIn(new FileInputStream(file));
                } catch (FileNotFoundException e) {
                    throw new RuntimeException(e);
                }
                System.out.println("成功加载测试用例文件，开始测试...");
            } else {
                System.err.println("找不到文件: " + filePath + "，请确认路径是否正确！");
                return;
            }
        }
        QReader in = new QReader();
        QWriter out = new QWriter();

        int n = in.nextInt();
        arr = new int[n];
        temp = new int[n];

        for (int i = 0; i < n; i++) {
            arr[i] = in.nextInt();
        }
        long startTime = System.currentTimeMillis();

        inverse = 0L;
        divide(0, n);
        long endTime = System.currentTimeMillis();

        out.println(inverse);
        out.println(endTime - startTime+"ms");
        out.close();
    }

    private static void divide(int left, int right) {
        if (right - left <= 1) {
            return;
        }

        int mid = left + (right - left) / 2;

        divide(left, mid);
        divide(mid, right);

        conquer(left, mid, right);
    }

    private static void conquer(int left, int mid, int right) {
        int x = left;  // 左半区间的指针
        int y = mid;   // 右半区间的指针
        int idx = left; // 临时数组的指针

        while (x < mid && y < right) {
            if (arr[x] <= arr[y]) {
                temp[idx++] = arr[x++];
            } else {
                inverse += (mid - x);
                temp[idx++] = arr[y++];
            }
        }


        while (x < mid) {
            temp[idx++] = arr[x++];
        }
        while (y < right) {
            temp[idx++] = arr[y++];
        }

        for (int i = left; i < right; i++) {
            arr[i] = temp[i];
        }
    }
}

// QReader 和 QWriter 保持你的原样即可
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