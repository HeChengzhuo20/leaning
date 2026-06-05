import java.io.*;
import java.util.StringTokenizer;

public class main {
    static QReader in = new QReader();
    static QWriter out = new QWriter();
    static long[] arr;
    public static void main(String[] args) {
        int n=in.nextInt();
        arr=new long[n+2];
        for(int i=1;i<n+1;i++){
            arr[i]=in.nextLong();
        }
        arr[0]=1;
        arr[n+1]=1;
       long[][] dp = new long[n+2][n+2];
       for (int i = 0; i < n+2; i++) {
           for (int j = 0; j < n+2; j++) {
               dp[i][j]=0;
           }
       }
       int diff=2;
       int j=0;
       while(diff<n+2){
           for(int i=0;i<n+2;i++){
               j=i+diff;
               if(j>n+1){
                   diff++;
                   break;
               }
               for(int k=i+1;k<j;k++){
                   long update = dp[i][k] + dp[k][j] + arr[i] * arr[k] * arr[j];
                   if (update>dp[i][j]) {
                       dp[i][j]=update;
                   }
               }
           }
       }
       out.print(dp[0][n+1]);
       out.close();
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

