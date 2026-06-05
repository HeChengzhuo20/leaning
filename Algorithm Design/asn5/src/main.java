import java.io.*;
import java.util.StringTokenizer;

public class main {
    private static int[][] all_edges;
    private static int[][] edges;
    private  static int[][]hole_edge;
    private static int[][] maxT;
    private  static int[][] temp;
    private static int[][] nodes;
    private static int numOfMust0=0;
    private static int numOfSet;
    public static void main(String[] args) {
        QReader in = new QReader();
        QWriter out = new QWriter();
        int n=in.nextInt();
        int m=in.nextInt();
        int k=in.nextInt();
        all_edges=new int[4][m];
        numOfSet=n;
        temp=new int[4][m];
        nodes=new int[2][n];
        for (int i = 0; i < n; i++) {
            nodes[0][i] = i;
            nodes[1][i] = 0;
        }
        for(int i=0;i<m;i++) {
            all_edges[0][i]=in.nextInt();
            all_edges[1][i]=in.nextInt();
            all_edges[2][i]=in.nextInt();
            all_edges[3][i]=in.nextInt();
            if (all_edges[3][i]==0){
                numOfMust0++;
            }
        }
        //1.处理must=1,加入并查集,不需要检查
        //2.处理must=0,排序,从大到小检查
        edges=new int[4][numOfMust0];
        hole_edge=new int[3][m-numOfMust0];
        int cur=0;
        int cur2=0;
        for (int i = 0; i < m; i++) {
            if (all_edges[3][i]==0){
               edges[0][cur]=all_edges[0][i];
               edges[1][cur]=all_edges[1][i];
               edges[2][cur]=all_edges[2][i];
               cur++;
            }else  {
                hole_edge[0][cur2]=all_edges[0][i];
                hole_edge[1][cur2]=all_edges[1][i];
                hole_edge[2][cur2]=all_edges[2][i];
                cur2++;
                if (union(all_edges[0][i],all_edges[1][i])){
                    numOfSet--;
                }
            }
        }
        divide(0,numOfMust0);
        maxT=new int[3][numOfSet-1]; //除开虫洞边的最大生成树边集
        int index=numOfMust0-1;
        cur=0;
        while (numOfSet > 1 && index >= 0) {
            if (union(edges[0][index], edges[1][index])) {
                maxT[0][cur] = edges[0][index];
                maxT[1][cur] = edges[1][index];
                maxT[2][cur] = edges[2][index];
                cur++;
                numOfSet--;
            }
            index--;
        }

        // 如果跑完最大生成树，集合数仍然大于1，说明星球无法全部连通
        if (numOfSet > 1) {
            out.println("-1");
            out.close();
            return;
        }
        //所有虫洞边以及最大生成树其他边准备就绪
        int right = Integer.MAX_VALUE;
        for (int i = 0; i < cur2; i++) {
            right = Math.min(right, hole_edge[2][i]);
        }//找出虫洞边最小

        int left = 1;
        int ans = -1;

        // 二分查找最大稳定性
        while (left <= right) {
            int mid = left + (right - left) / 2;
            if (check(mid, k, cur)) {
                ans = mid;
                left = mid + 1;
            } else {
                right = mid - 1;
            }
        }

        out.println(ans);
        out.close();
    }

    private static boolean check(int goal, int k, int maxTCount) {
        int cost = 0; // 记录总升级次数
        for (int i = 0; i < maxTCount; i++) {
            int s = maxT[2][i]; // 取出最大生成树中每条边的初始容量
            // 如果初始容量小于目标，就翻倍直到满足
            while (s < goal) {
                s *= 2;
                cost++;
                // 剪枝优化：如果当前总次数已经超过了k，直接返回 false
                if (cost > k) {
                    return false;
                }
            }
        }
        return cost <= k;
    }
    public static int find(int i) {
        if (nodes[0][i] != i) {
            nodes[0][i] = find(nodes[0][i]);
        }
        return nodes[0][i];
    }

    public static boolean union(int i, int j) {
        int rootI = find(i);
        int rootJ = find(j);

        if (rootI != rootJ) {
            if (nodes[1][rootI] > nodes[1][rootJ]) {
                nodes[0][rootJ] = rootI;
            } else if (nodes[1][rootI] < nodes[1][rootJ]) {
                nodes[0][rootI] = rootJ;
            } else {
                nodes[0][rootJ] = rootI;
                nodes[1][rootI]++;
            }
            return true;
        }
        return false;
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
            if (edges[2][x] <= edges[2][y]) {
                temp[0][idx] = edges[0][x];
                temp[1][idx] = edges[1][x];
                temp[2][idx] = edges[2][x];
                temp[3][idx++] = edges[3][x++];
            } else {
                temp[0][idx] = edges[0][y];
                temp[1][idx] = edges[1][y];
                temp[2][idx] = edges[2][y];
                temp[3][idx++] = edges[3][y++];
            }
        }


        while (x < mid) {
            temp[0][idx] = edges[0][x];
            temp[1][idx] = edges[1][x];
            temp[2][idx] = edges[2][x];
            temp[3][idx++] = edges[3][x++];
        }
        while (y < right) {
            temp[0][idx] = edges[0][y];
            temp[1][idx] = edges[1][y];
            temp[2][idx] = edges[2][y];
            temp[3][idx++] = edges[3][y++];
        }

        for (int i = left; i < right; i++) {
            edges[0][i] = temp[0][i];
            edges[1][i] = temp[1][i];
            edges[2][i] = temp[2][i];
            edges[3][i] = temp[3][i];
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
