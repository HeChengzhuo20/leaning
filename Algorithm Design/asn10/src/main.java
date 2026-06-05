import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.util.Arrays;
import java.util.StringTokenizer;

public class main {
    static int[] head;
    static int[] to;          // 反应产物
    static int[] other;       // 反应需要的另一种原料
    static int[] cost;        // 反应的耗时 max(Tx, Ty)
    static int[] nextEdge;    // 下一条边的索引
    static int edgeCount = 0;

    // 添加一条从 u 参与的反应边
    static void addEdge(int u, int v_other, int w_product, int reactTime) {
        to[edgeCount] = w_product;
        other[edgeCount] = v_other;
        cost[edgeCount] = reactTime;
        nextEdge[edgeCount] = head[u];
        head[u] = edgeCount++;
    }

    public static void main(String[] args) {
        QReader in = new QReader();
        QWriter out = new QWriter();

        if (!in.hasNext()) return;

        int n = in.nextInt();
        int m = in.nextInt();
        int k = in.nextInt();
        int target = in.nextInt();

        // 物质自身的准备时间
        int[] time = new int[n + 1];
        for (int i = 1; i <= n; i++) {
            time[i] = in.nextInt();
        }

        // 初始拥有的物质
        int[] initial = new int[m];
        for (int i = 0; i < m; i++) {
            initial[i] = in.nextInt();
        }

        // 初始化链式前向星
        int maxEdges = 2 * k + 5;
        head = new int[n + 1];
        Arrays.fill(head, -1); // -1 表示没有相邻边
        to = new int[maxEdges];
        other = new int[maxEdges];
        cost = new int[maxEdges];
        nextEdge = new int[maxEdges];

        // 读入反应规则并建图
        for (int i = 0; i < k; i++) {
            int u = in.nextInt();
            int v = in.nextInt();
            int w = in.nextInt();

            int reactTime = Math.max(time[u], time[v]);

            addEdge(u, v, w, reactTime);
            if (u != v) {
                addEdge(v, u, w, reactTime);
            }
        }

        // f 数组记录获取各物质的最短时间
        long[] f = new long[n + 1];
        Arrays.fill(f, Long.MAX_VALUE);

        // 手写循环队列
        int[] queue = new int[n + 5];
        int headQ = 0, tailQ = 0;
        boolean[] inQueue = new boolean[n + 1];

        // 初始化：将已有物质入队
        for (int i = 0; i < m; i++) {
            int sub = initial[i];
            f[sub] = 0;
            queue[tailQ++] = sub;
            if (tailQ == queue.length) tailQ = 0; // 环形队列处理
            inQueue[sub] = true;
        }

        // SPFA 核心逻辑
        while (headQ != tailQ) {
            int curr = queue[headQ++];
            if (headQ == queue.length) headQ = 0;
            inQueue[curr] = false;

            // 遍历所有 curr 参与的反应
            for (int e = head[curr]; e != -1; e = nextEdge[e]) {
                int otherReactant = other[e];

                // 如果另一半原料还没生成，当前反应无法进行
                if (f[otherReactant] == Long.MAX_VALUE) continue;

                int product = to[e];
                long newTime = Math.max(f[curr], f[otherReactant]) + cost[e];

                // 松弛操作
                if (newTime < f[product]) {
                    f[product] = newTime;

                    if (!inQueue[product]) {
                        queue[tailQ++] = product;
                        if (tailQ == queue.length) tailQ = 0;
                        inQueue[product] = true;
                    }
                }
            }
        }

        out.println(f[target]);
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
