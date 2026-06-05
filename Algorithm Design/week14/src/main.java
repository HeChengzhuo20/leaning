import java.io.*;
import java.util.*;

public class main {

    static class Edge {
        int to;
        long cap;      // 边的初始容量
        long flow;     // 当前已经流过的量
        Edge rev;      // 反向边指针，用于实现撤销（退流）机制

        public Edge(int to, long cap) {
            this.to = to;
            this.cap = cap;
            this.flow = 0;
        }
    }

    static List<Edge>[] graph;
    static int n, m;

    public static void addEdge(int from, int to, long cap) {
        Edge a = new Edge(to, cap);
        Edge b = new Edge(from, 0);
        a.rev = b;
        b.rev = a;

        graph[from].add(a);
        graph[to].add(b);
    }

    // BFS
    public static boolean bfs(int s, int t, Edge[] parentEdge) {
        Arrays.fill(parentEdge, null);
        Queue<Integer> queue = new LinkedList<>();
        queue.offer(s);

        while (!queue.isEmpty()) {
            int curr = queue.poll();

            for (Edge e : graph[curr]) {
                if (e.cap - e.flow > 0 && parentEdge[e.to] == null && e.to != s) {
                    parentEdge[e.to] = e;
                    queue.offer(e.to);

                    if (e.to == t) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
    public static long edmondsKarp(int s, int t) {
        long maxFlow = 0;
        Edge[] parentEdge = new Edge[n]; // 记录bfs的前驱边

        while (bfs(s, t, parentEdge)) {
            long limit = Long.MAX_VALUE;

            // 找出这条路径上的瓶颈容量
            int curr = t;
            while (curr != s) {
                Edge e = parentEdge[curr];
                limit = Math.min(limit, e.cap - e.flow);
                curr = e.rev.to; // 通过反向边找到前驱节点
            }

            // 更新路径上所有正向边和反向边的流量
            curr = t;
            while (curr != s) {
                Edge e = parentEdge[curr];
                e.flow += limit;        // 正向边增加流量
                e.rev.flow -= limit;    // 反向边减少流量
                curr = e.rev.to;
            }

            maxFlow += limit;
        }

        return maxFlow;
    }

    public static void main(String[] args) {
        boolean readFile = false;
        if(readFile){
            String filePath = "D:/code/java课程学习/test/Algorithm Design/week14/1.in";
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

        n = in.nextInt();
        m = in.nextInt();
        graph = new ArrayList[n];
        for (int i = 0; i < n; i++) {
            graph[i] = new ArrayList<>();
        }

        // 读取输入的边
        for (int i = 0; i < m; i++) {
            int u = in.nextInt();
            int v = in.nextInt();
            long w = in.nextLong();
            addEdge(u, v, w);
        }
        long result = edmondsKarp(0, n - 1);
        out.println(result);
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
