import java.io.*;
import java.util.*;

public class main {
    private static int bitNum;
    private static int maxState;

    //0代表正向，1代表反向
    private static int[][] q;
    private static int[] head, tail;
    private static int[][] steps;

    public static void main(String[] args) {
        QReader in = new QReader();
        QWriter out = new QWriter();
        int n = in.nextInt();
        int m = in.nextInt();
        int k = in.nextInt();
        bitNum = n;

        maxState = 1 << n;
        boolean[] is_safe = new boolean[maxState];
        int[] danger = new int[n];
        for (int i = 0; i < k; i++) {
            int u = in.nextInt();
            int v = in.nextInt();
            danger[u] |= (1 << v);
            danger[v] |= (1 << u);
        }
        is_safe[0] = true;
        for (int mask = 1; mask < maxState; mask++) {
            int v = Integer.numberOfTrailingZeros(mask);
            int prevMask = mask ^ (1 << v);
            if (is_safe[prevMask] && (prevMask & danger[v]) == 0) {
                is_safe[mask] = true;
            } else {
                is_safe[mask] = false;
            }
        }

        int step = bfs(m, is_safe, n);
        out.print(step);
        out.close();
    }

    private static int bfs(int m, boolean[] is_safe, int n) {
        int maxEncoded = 2 << n;

        // 初始化二维数组队列和步数数组
        q = new int[2][maxEncoded];
        head = new int[2];
        tail = new int[2];
        steps = new int[2][maxEncoded];

        Arrays.fill(steps[0], -1);
        Arrays.fill(steps[1], -1);

        int startEncoded = (0 << n) | (maxState - 1); // 正向起点
        int endEncoded = (1 << n) | 0;                // 反向起点

        if (startEncoded == endEncoded) return 0;

        // 起点分别入队
        q[0][tail[0]++] = startEncoded;
        steps[0][startEncoded] = 0;

        q[1][tail[1]++] = endEncoded;
        steps[1][endEncoded] = 0;

        int[] available = new int[n];

        while (head[0] < tail[0] && head[1] < tail[1]) {
            // 谁的队列短，就拓展谁
            int dir = (tail[0] - head[0] <= tail[1] - head[1]) ? 0 : 1;

            int curEncoded = q[dir][head[dir]++];
            int curPos = curEncoded >> n;
            int curPileState = curEncoded & (maxState - 1);
            int curStep = steps[dir][curEncoded];

            int curState = (curPos == 0) ? curPileState : ((maxState - 1) ^ curPileState);
            int itemCount = 0;
            for (int i = 0; i < n; i++) {
                if ((curState & (1 << i)) != 0) {
                    available[itemCount++] = i;
                }
            }

            // 正向时对岸(pos=1)可空船，反向时原岸(pos=0)可空船
            if ((dir == 0 && curPos == 1) || (dir == 1 && curPos == 0)) {
                int res = tryPushState(dir, 0, curPos, curPileState, curState, curStep, is_safe, n);
                if (res != -1) return res;
            }

            int res = dfsProcess(dir, available, 0, 0, 0, m, itemCount, curPos, curPileState, curState, curStep, is_safe, n);
            if (res != -1) return res;
        }
        return -1;
    }

    // DFS 返回 int，遇到相交直接把结果一路 return 出去
    private static int dfsProcess(int dir, int[] available, int index, int currentCount, int currentMask, int m, int itemCount,
                                  int curPos, int curPileState, int curState, int curStep, boolean[] is_safe, int n) {
        if (currentCount > 0 && currentCount <= m) {
            int res = tryPushState(dir, currentMask, curPos, curPileState, curState, curStep, is_safe, n);
            if (res != -1) return res;
        }
        if (currentCount == m || index == itemCount) {
            return -1;
        }
        for (int i = index; i < itemCount; i++) {
            int itemBit = 1 << available[i];
            int res = dfsProcess(dir, available, i + 1, currentCount + 1, currentMask | itemBit, m, itemCount,
                    curPos, curPileState, curState, curStep, is_safe, n);
            if (res != -1) return res;
        }
        return -1;
    }

    // 状态转移和入队逻辑，返回 int
    private static int tryPushState(int dir, int bring, int curPos, int curPileState, int curState, int curStep, boolean[] is_safe, int n) {
        int left = bring ^ curState;
        if (is_safe[left]) {
            int nextPos = 1 - curPos;
            int nextPileState = (curPos == 0) ? left : (curPileState | bring);
            int nextEncoded = (nextPos << n) | nextPileState;

            // 发现对方已经访问过了，双向奔赴成功，直接返回总步数！
            if (steps[1 - dir][nextEncoded] != -1) {
                return curStep + 1 + steps[1 - dir][nextEncoded];
            }

            if (steps[dir][nextEncoded] == -1) {
                steps[dir][nextEncoded] = curStep + 1;
                q[dir][tail[dir]++] = nextEncoded;
            }
        }
        return -1;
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
