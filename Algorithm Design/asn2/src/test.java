import java.io.*;
import java.util.*;

public class test {
    static int globalTime = 0;
    static int[] visVersion = new int[20000];

    // 用于记忆化 DFS 求值的时间戳和缓存
    static int globalEvalTime = 1; // 初始设为 1
    static int[] evalVersion = new int[20000];
    static int[] evalCache = new int[20000];
    public static void main(String[] args) {
        QReader in = new QReader();
        QWriter out = new QWriter();
        int n = in.nextInt();
        int m = in.nextInt();//输出端口数量
        int k = in.nextInt();//操作数
        int maxNode=n-1;
        String[] gate= new String[20000];
        int[][] input=new int[2][20000];
        boolean[] deleted=new boolean[20000];
        int[]output=new int[m];
        ArrayList<ArrayList<Integer>> graph=new ArrayList<>();
        for(int i=0;i<n;i++){
            graph.add(new ArrayList<>());
        }
        for (int i = 0; i < n; i++) {
            String str = in.next();
            if (str.equals("INPUT")) {
                gate[i] = "INPUT";
                input[0][i] = in.nextInt();
            } else if (str.equals("GATE")) {
                String type = in.next(); // 单独把 "AND", "OR", "NOT" 读出来
                gate[i] = type; // 存入数组时最好也只存类型名，方便后续统一判断

                switch (type) {
                    case "AND", "OR", "XOR":
                        input[0][i] = in.nextInt();
                        input[1][i] = in.nextInt();
                        graph.get(input[0][i]).add(i);
                        graph.get(input[1][i]).add(i);
                        break;
                    case "NOT":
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
                gate[maxNode]=str2;
                switch (str2)  {
                    case "INPUT": input[0][maxNode]=in.nextInt();
                        break;
                    case "AND" ,"OR","XOR":input[0][maxNode]=in.nextInt();
                        input[1][maxNode]=in.nextInt();
                        graph.get(input[0][maxNode]).add(maxNode);
                        graph.get(input[1][maxNode]).add(maxNode);
                        break;
                    case "NOT":input[0][maxNode]=in.nextInt();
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

                if (circleTest(a, c, graph,gate,input)) {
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
                out.println(""); // 换行
            }
        }
        out.close();
    }

    private static int dfs(int u, int[][] input, String[] gate) {
        // 如果当前节点在这个版本已经算过了，直接返回
        if (evalVersion[u] == globalEvalTime) {
            return evalCache[u];
        }
        int res = 0;

        // 递归求值
        if (gate[u].equals("INPUT")) {
            res = input[0][u];
        } else if (gate[u].equals("NOT")) {
            res = 1 ^ dfs(input[0][u], input, gate); // 异或 1 实现快速取反
        } else {
            // AND, OR, XOR 都需要先算出两个输入端口的值
            int v1 = dfs(input[0][u], input, gate);
            int v2 = dfs(input[1][u], input, gate);

            if (gate[u].equals("AND")) {
                res = v1 & v2;
            } else if (gate[u].equals("OR")) {
                res = v1 | v2;
            } else if (gate[u].equals("XOR")) {
                res = v1 ^ v2;
            }
        }

        // 写入缓存并打上当前时间戳
        evalCache[u] = res;
        evalVersion[u] = globalEvalTime;

        return res;
    }

    private static boolean nextTest(int u, int v, int[][] input, String[] gate){
        // 任何门都会用第 0 个引脚
        if (input[0][v] == u) return true;

        //只有 AND, OR, XOR 才会用第 1 个引脚
        if (gate[v].equals("AND") || gate[v].equals("OR") || gate[v].equals("XOR")) {
            if (input[1][v] == u) return true;
        }
        return false;
    }

    private static boolean circleTest(int u, int v, ArrayList<ArrayList<Integer>> graph, String[] gate,int[][] input) {
        if (u == v) return true;

        // 每次检测前，时间戳 +1，相当于以 O(1) 的代价清空了整个 visVersion 数组
        globalTime++;
        Queue<Integer> q = new LinkedList<>();
        q.add(u);
        visVersion[u] = globalTime; // 入队立刻标记！
        while (!q.isEmpty()) {
            int curr = q.poll();
            for (int next : graph.get(curr)) {
                if (!nextTest(curr, next, input, gate)) {
                    continue;
                }//幽灵边检测
                if (next == v) {
                    return true; // 找到了终点，提前结束
                }
                // 如果 next 还没有在这一轮被访问过
                if (visVersion[next] != globalTime) {
                    visVersion[next] = globalTime; // 入队前立刻标记！
                    q.add(next);
                }
            }
        }
        return false;
    }
}

