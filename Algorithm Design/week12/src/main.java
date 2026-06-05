import java.io.*;
import java.sql.Array;
import java.util.StringTokenizer;

public class main {
    private static int[] start;
    private static int[] end;
    private static int[] weight;
    private static int[] temp1;
    private static int[] temp2;
    private static int[] temp3;
    public static void main(String[] args) {
        QReader in = new QReader();
        QWriter out = new QWriter();
        int n = in.nextInt();
         start=new int[n];
         end=new int[n];
         weight=new int[n];
         temp1=new int[n];
         temp2=new int[n];
         temp3=new int[n];
         boolean[] choose=new boolean[n];
         int[] opt=new int[n];
        int[] pre=new int[n];
        for (int i = 0; i < n; i++) {
            start[i]=in.nextInt();
            end[i]=in.nextInt();
            weight[i]=in.nextInt();
        }
        divide(0,n);
        for (int i = 0; i < n; i++) {
            start[i]=temp1[i];
            end[i]=temp2[i];
            weight[i]=temp3[i];
        }
        for (int i = 0; i < n; i++) {
            pre[i]=binarySearch(i);
        }
        opt[0]=weight[0];
        choose[0]=true;
        for (int i = 1; i < n; i++) {
            int includeWeight = weight[i];
            if (pre[i] != -1) {
                includeWeight += opt[pre[i]];
            }
            if (includeWeight > opt[i - 1]) {
                opt[i] = includeWeight;
                choose[i] = true;
            } else {
                opt[i] = opt[i - 1];
            }
        }
        int i=n-1;
        out.println(opt[i]);
        while(i>=0){
            if (choose[i]) {
                out.println("("+start[i]+"-"+end[i]+") "+weight[i]);
                i=pre[i];
            }else i--;
        }
        out.close();
    }

    private static int binarySearch(int i) {
        int left = 0;
        int right = i - 1;
        int pre = -1;

        while (left <= right) {
            int mid = left + (right - left) / 2;
            if (end[mid] <= start[i]) {
                pre = mid;
                left = mid + 1;
            } else {
                right = mid - 1;
            }
        }
        return pre;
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
        int x = left;
        int y = mid;
        int idx = left;
        while (x < mid && y < right) {
            if (end[x] <= end[y]) {
                temp1[idx] = start[x];
                temp2[idx] = end[x];
                temp3[idx] = weight[x];
                x++;
            } else {
                temp1[idx] = start[y];
                temp2[idx] = end[y];
                temp3[idx] = weight[y];
                y++;
            }
            idx++;
        }
        while (x < mid) {
            temp1[idx] = start[x];
            temp2[idx] = end[x];
            temp3[idx] = weight[x];
            x++;
            idx++;
        }

        while (y < right) {
            temp1[idx] = start[y];
            temp2[idx] = end[y];
            temp3[idx] = weight[y];
            y++;
            idx++;
        }
        for (int i = left; i < right; i++) {
            start[i] = temp1[i];
            end[i] = temp2[i];
            weight[i] = temp3[i];
        }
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
