import java.io.*;
import java.util.ArrayList;
import java.util.StringTokenizer;

public class main {
    private static int[][] edges;
    private static int[][] nodes;

    public static void main(String[] args) {
        boolean readFile = false;
        if(readFile){
//            String filePath = "D:/code/java课程学习/test/Algorithm Design/week8/1.in.txt";
            String filePath = "./week8/1.in";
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
        int m = in.nextInt();

        edges = new int[3][m];
        nodes = new int[2][n];

        for (int i = 0; i < n; i++) {
            nodes[0][i] = i;
            nodes[1][i] = 0;
        }
        long startTime = System.currentTimeMillis();

        ArrayList<Integer> heap = new ArrayList<>();
        for (int i = 0; i < m; i++) {
            edges[0][i] = in.nextInt();
            edges[1][i] = in.nextInt();
            edges[2][i] = in.nextInt();
            buildHeap(heap, i, edges);
        }

        long totalWeight = 0;
        int edgeCount = 0;

        while (!heap.isEmpty() && edgeCount < n - 1) {
            int minEdgeIdx = heap.get(0);
            deleteMin(heap, edges);

            int u = edges[0][minEdgeIdx];
            int v = edges[1][minEdgeIdx];
            int weight = edges[2][minEdgeIdx];

            if (union(u, v)) {
                totalWeight += weight;
                edgeCount++;
            }
        }
        long endTime = System.currentTimeMillis();
        out.println(totalWeight);
        out.println("运行时间:"+(endTime - startTime));
        out.close();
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

    public static void buildHeap(ArrayList<Integer> heap, int insert, int[][] edges) {
        heap.add(insert);
        int size = heap.size() - 1;
        while (size > 0 && edges[2][heap.get(size)] < edges[2][heap.get((size - 1) / 2)]) {
            int temp = heap.get((size - 1) / 2);
            heap.set((size - 1) / 2, heap.get(size));
            heap.set(size, temp);
            size = (size - 1) / 2;
        }
    }

    public static void deleteMin(ArrayList<Integer> heap, int[][] edges) {
        if (heap.size() <= 1) {
            if (!heap.isEmpty()) {
                heap.remove(0);
            }
            return;
        }
        heap.set(0, heap.get(heap.size() - 1));
        heap.remove(heap.size() - 1);
        int x = 0;
        while (2 * x + 2 < heap.size() && edges[2][heap.get(x)] > (edges[2][heap.get(2 * x + 1)] < edges[2][heap.get(2 * x + 2)] ? edges[2][heap.get(2 * x + 1)] : edges[2][heap.get(2 * x + 2)])) {
            int temp = heap.get(x);
            if (edges[2][heap.get(2 * x + 2)] < edges[2][heap.get(2 * x + 1)]) {
                heap.set(x, heap.get(2 * x + 2));
                heap.set(2 * x + 2, temp);
                x = 2 * x + 2;
            } else {
                heap.set(x, heap.get(2 * x + 1));
                heap.set(2 * x + 1, temp);
                x = 2 * x + 1;
            }
        }
        while (2 * x + 2 >= heap.size() && 2 * x + 1 < heap.size() && edges[2][heap.get(x)] > edges[2][heap.get(2 * x + 1)]) {
            int temp = heap.get(x);
            heap.set(x, heap.get(2 * x + 1));
            heap.set(2 * x + 1, temp);
            x = 2 * x + 1;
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