import java.io.*;
import java.util.*;

public class main {
    static int globalTime = 0;
    static int[] visVersion = new int[20000]; // 稍微开大到25000防止极端越界

    // 用于记忆化 DFS 求值的时间戳和缓存
    static int globalEvalTime = 1; // 初始设为 1
    static int[] evalVersion = new int[20000];
    static int[] evalCache = new int[20000];

    // 减少string比对
    static final int TYPE_INPUT = 0;
    static final int TYPE_AND = 1;
    static final int TYPE_OR = 2;
    static final int TYPE_XOR = 3;
    static final int TYPE_NOT = 4;

    static int[] q = new int[20000];

    public static void main(String[] args) {
        QReader in = new QReader();
        QWriter out = new QWriter();
        int n = in.nextInt();
        int m = in.nextInt();//输出端口数量
        int k = in.nextInt();//操作数
        int maxNode=n-1;

        int[] gate = new int[20000]; // 结构不变，仅仅将 String[] 改为 int[]
        int[][] input = new int[2][20000];
        boolean[] deleted = new boolean[20000];
        int[] output = new int[m];

        ArrayList<ArrayList<Integer>> graph = new ArrayList<>();
        for(int i=0;i<n;i++){
            graph.add(new ArrayList<>());
        }
        for (int i = 0; i < n; i++) {
            String str = in.next();
            if (str.equals("INPUT")) {
                gate[i] = TYPE_INPUT;
                input[0][i] = in.nextInt();
            } else if (str.equals("GATE")) {
                String type = in.next(); // 单独把 "AND", "OR", "NOT" 读出来


                switch (type) {
                    case "AND", "OR", "XOR":
                        if (type.equals("AND")) gate[i] = TYPE_AND;
                        if (type.equals("OR")) gate[i] = TYPE_OR;
                        if (type.equals("XOR")) gate[i] = TYPE_XOR;

                        input[0][i] = in.nextInt();
                        input[1][i] = in.nextInt();
                        graph.get(input[0][i]).add(i);
                        graph.get(input[1][i]).add(i);
                        break;
                    case "NOT":
                        gate[i] = TYPE_NOT;
                        input[0][i] = in.nextInt();
                        graph.get(input[0][i]).add(i);
                        break;
                }
            }
        }
        for(int i=0;i<m;i++){
            output[i]=in.nextInt();
        }
        for (int i=0;i<k;i++){
            String str1 = in.next();
            boolean loopDetected = false; // 用于标记是否成环
            if (str1.equals("ADD")) {
                graph.add(new ArrayList<>());
                maxNode++;
                String str2 = in.next();


                switch (str2)  {
                    case "INPUT":
                        gate[maxNode] = TYPE_INPUT;
                        input[0][maxNode]=in.nextInt();
                        break;
                    case "AND" ,"OR","XOR":
                        if (str2.equals("AND")) gate[maxNode] = TYPE_AND;
                        if (str2.equals("OR")) gate[maxNode] = TYPE_OR;
                        if (str2.equals("XOR")) gate[maxNode] = TYPE_XOR;

                        input[0][maxNode]=in.nextInt();
                        input[1][maxNode]=in.nextInt();
                        graph.get(input[0][maxNode]).add(maxNode);
                        graph.get(input[1][maxNode]).add(maxNode);
                        break;
                    case "NOT":
                        gate[maxNode] = TYPE_NOT;
                        input[0][maxNode]=in.nextInt();
                        graph.get(input[0][maxNode]).add(maxNode);
                        break;
                }
            }

            if (str1.equals("DELETE")) {
                int delete=in.nextInt();
                deleted[delete]=true;
            }
            if (str1.equals("MODIFY")) {
                int a = in.nextInt();
                int b = in.nextInt();
                int c = in.nextInt();

                if (circleTest(a, c, graph, gate, input)) {
                    out.println("Loop");
                    loopDetected = true; // 标记成环
                } else {
                    input[b][a] = c;
                    graph.get(c).add(a);//这里不进行边的删除，在遍历时需判断下一个节点的input是否存在当前节点
                    globalEvalTime++;//更新时间截
                }
            }
            if (!loopDetected) {
                for (int j = 0; j < m; j++) {

                    out.print(dfs(output[j], input, gate));

                    if (j < m - 1) {
                        out.print(" "); // 空格分隔
                    }
                }
                out.println("");
            }
        }
        out.close();
    }

    private static int dfs(int u, int[][] input, int[] gate) {
        // 如果当前节点在这个版本已经算过了，直接返回
        if (evalVersion[u] == globalEvalTime) {
            return evalCache[u];
        }
        int res = 0;

        // 递归求值
        if (gate[u] == TYPE_INPUT) {
            res = input[0][u];
        } else if (gate[u] == TYPE_NOT) {
            res = 1 ^ dfs(input[0][u], input, gate); // 异或 1 实现快速取反
        } else {
            // AND, OR, XOR 都需要先算出两个输入端口的值
            int v1 = dfs(input[0][u], input, gate);
            int v2 = dfs(input[1][u], input, gate);

            if (gate[u] == TYPE_AND) {
                res = v1 & v2;
            } else if (gate[u] == TYPE_OR) {
                res = v1 | v2;
            } else if (gate[u] == TYPE_XOR) {
                res = v1 ^ v2;
            }
        }

        // 写入缓存并打上当前时间戳
        evalCache[u] = res;
        evalVersion[u] = globalEvalTime;

        return res;
    }

    private static boolean nextTest(int u, int v, int[][] input, int[] gate){
        // 任何门都会用第 0 个引脚
        if (input[0][v] == u) return true;

        //只有 AND, OR, XOR 才会用第 1 个引脚
        if (gate[v] == TYPE_AND || gate[v] == TYPE_OR || gate[v] == TYPE_XOR) {
            if (input[1][v] == u) return true;
        }
        return false;
    }

    private static boolean circleTest(int u, int v, ArrayList<ArrayList<Integer>> graph, int[] gate, int[][] input) {
        if (u == v) return true;

        // 每次检测前，时间戳 +1
        globalTime++;

        int head = 0, tail = 0;
        q[tail++] = u; // 入队

        visVersion[u] = globalTime; // 入队立刻标记

        while (head < tail) {
            int curr = q[head++]; // 出队

            ArrayList<Integer> list = graph.get(curr);
            int size = list.size();
            for (int i = 0; i < size; i++) {
                int next = list.get(i);

                if (!nextTest(curr, next, input, gate)) {
                    continue;
                }//幽灵边检测

                if (next == v) {
                    return true; // 找到了终点，提前结束
                }
                // 如果 next 还没有在这一轮被访问过
                if (visVersion[next] != globalTime) {
                    visVersion[next] = globalTime; // 入队前立刻标记！
                    q[tail++] = next; // 入队
                }
            }
        }
        return false;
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
