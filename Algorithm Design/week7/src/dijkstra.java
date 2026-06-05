import java.io.*;
import java.util.*;

public class dijkstra {
    private static int[] head ;
    private static int[] to ;
    private static int[] weight ;
    private static int[] next;
    private static int cnt=0;
    public static void main(String[] args) {
        boolean readFile = true;
        if(readFile){
            String filePath = "C:\\Users\\Lenovo\\AppData\\Local\\Temp\\d12cd16f-1745-4a5f-98a1-475770be11e6_Test Data.zip.1e6\\Test Data\\1.in";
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
        long startTime = System.currentTimeMillis();
        QReader in=new QReader();
        QWriter out=new QWriter();
        int n=in.nextInt();
        int m=in.nextInt();
        int[] shortest=new int[n];
        boolean[] visited=new boolean[n];
        head=new int[n];
        to=new int[2*m];
        weight=new int[2*m];
        next=new int[2*m];
        Arrays.fill(head, -1);
        Arrays.fill(shortest,Integer.MAX_VALUE);
        for (int i = 0; i < m; i++) {
            int a=in.nextInt();
            int b=in.nextInt();
            int c=in.nextInt();
            addUndirectedEdge(a,b,c);
        }
        PriorityQueue<int[]> pq = new PriorityQueue<>(Comparator.comparingInt(a -> a[1]));
        shortest[0] = 0;
        pq.offer(new int[]{0, 0});

        while (!pq.isEmpty()) {
            int[] current = pq.poll();
            int now = current[0];
            if (visited[now]) {
                continue;
            }
            visited[now] = true;

            for (int i = head[now]; i != -1; i = next[i]) {
                int targetNode = to[i];
                int edgeWeight = weight[i];
                if (shortest[now] + edgeWeight < shortest[targetNode]) {
                    shortest[targetNode] = shortest[now] + edgeWeight;
                    pq.offer(new int[]{targetNode, shortest[targetNode]});
                }
            }
        }
        long endTime = System.currentTimeMillis();
        out.print(endTime - startTime);
        out.println("");
        for (int i = 0; i < n; i++) {
            out.print(shortest[i] + " ");
        }
        out.close();
    }
    public static void addEdge(int u, int v, int w) {
        to[cnt] = v;          // 记录这条边的终点
        weight[cnt] = w;      // 记录这条边的权重
        // 头插法：将当前边的 next 指向 u 节点之前的“第一条边”
        next[cnt] = head[u];
        // 更新 u 节点的“第一条边”为当前边
        head[u] = cnt;
        cnt++;                // 边计数器加 1
    }
    public static void addUndirectedEdge(int u, int v, int w) {
        addEdge(u, v, w);
        addEdge(v, u, w);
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