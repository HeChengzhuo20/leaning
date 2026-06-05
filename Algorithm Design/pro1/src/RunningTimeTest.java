import java.io.File;
import java.lang.reflect.Method;
import java.util.*;

import jxl.Workbook;
import jxl.write.Label;
import jxl.write.Number; // 引入 Number 用于写入数字格式，方便后续在 Excel 生成图表
import jxl.write.WritableSheet;
import jxl.write.WritableWorkbook;

public class RunningTimeTest {

    public static void main(String[] args) {
        String osName = System.getProperty("os.name");
        System.out.println("Operating System: " + osName);

        try {
            File xlsFile = new File("RunningTimeSurvey.xls");
            WritableWorkbook workbook = Workbook.createWorkbook(xlsFile);
            WritableSheet sheet = workbook.createSheet("ScalabilityAnalysis", 0);

            // 1. 设置纵向表头 (匹配截图格式)
            sheet.addCell(new Label(0, 0, "N"));
            sheet.addCell(new Label(1, 0, "N^2"));
            sheet.addCell(new Label(2, 0, "Time (ms)"));
            sheet.addCell(new Label(3, 0, "Time(ns)/N^2"));

            // 获取要测试的方法
            Class<?> me = Class.forName(Thread.currentThread().getStackTrace()[1].getClassName());
            Method method = me.getMethod("QuadraticTime", int.class);

            // 2. 按照截图要求，N 从 200 到 2000，步长 200
            int row = 1; // 从第2行开始写数据
            for (int n = 200; n <= 3000; n += 200) {
                // 调用算法并获取纳秒级时间
                Long timeNs = (Long) method.invoke(null, n);

                // 计算所需的数据列
                long nSquared = (long) n * n;
                double timeMs = timeNs / 1_000_000.0; // 纳秒转毫秒
                double nsPerNSquared = (double) timeNs / nSquared; // 常数 C 验证

                // 写入数据到对应的列 (使用 Number 确保是数字格式)
                sheet.addCell(new Number(0, row, n));
                sheet.addCell(new Number(1, row, nSquared));
                sheet.addCell(new Number(2, row, timeMs));
                sheet.addCell(new Number(3, row, nsPerNSquared));

                row++;
            }

            workbook.write();
            workbook.close();
            System.out.println("Excel 生成成功！请打开查看。");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // 实现 O(N^2) 复杂度的方法
    public static long QuadraticTime(int n) {
        // 1. Generate Data (如果需要数组可以在这里生成，但纯循环耗时测试可省略)
        int[][]boyLoved=new int[n][n];
        int[][]girlLoved = new int[n][n];
        for(int i=0;i<n;i++){
            generateList(n,boyLoved[i]);
            generateList(n,girlLoved[i]);
        }
        // 2. Start Time (使用纳秒保证精度)
        long startTime = System.nanoTime();

        // 3. Algorithm
        runGaleShapley(n,boyLoved,girlLoved);
        // 4. End Time
        long endTime = System.nanoTime();

        return (endTime - startTime);
    }
    public static void runGaleShapley(int n, int[][] boyLove, int[][] girLove) {
        /* 1. 创建男女喜爱度排名表 */
        int[][] boyRank = new int[n][n]; // 男生在女生心中排名，i为男生，j为女生，记录排名
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                int boy = girLove[i][j];
                boyRank[boy][i] = j;
            }
        }

        /* 2. 初始化进度记录和自由男生队列 */
        int[] fromWhichGir = new int[n];
        for (int i = 0; i < n; i++) {
            fromWhichGir[i] = 0; // 记录现在 i 号男生该从哪遍历
        }

        Queue<Integer> queue = new LinkedList<>(); // 自由的男生
        int[] match = new int[n]; // 女生所匹配的男生

        for (int i = 0; i < n; i++) {
            match[i] = -1;
            queue.add(i); // 将所有男生初始加入自由队列
        }

        /* 3. 核心求婚匹配逻辑 */
        while (!queue.isEmpty()) {
            int cur = queue.poll();
            for (int j = fromWhichGir[cur]; j < n; j++) {
                int gir = boyLove[cur][j];

                if (match[gir] == -1) {
                    // 女生自由的情况
                    match[gir] = cur;
                    fromWhichGir[cur] = j + 1;
                    break;
                } else if (match[gir] != -1) {
                    // 女生已有匹配，比较排名 (越小越喜欢)
                    if (boyRank[cur][gir] < boyRank[match[gir]][gir]) {
                        queue.add(match[gir]); // 前任被抛弃，重新变回自由身入队
                        match[gir] = cur;      // 现任上位
                        fromWhichGir[cur] = j + 1;
                        break;
                    }
                }
            }
        }
    }

    // ================= Helper Methods (Provided) =================
    public static void generateList(int n, int[] list) {
        for (int i = 0; i < n; i++) {
            list[i] = i;
        }
        // shuffle
        Random rnd = new Random();
        for (int i = list.length; i > 1; i--) {
            int j = rnd.nextInt(i);
            int temp = list[j];
            list[j] = list[i - 1];
            list[i - 1] = temp;
        }
    }
    public static void generateArrayList(int n, ArrayList<Long> arrayList) {
        for (long i = 0; i < n; i++) {
            arrayList.add(i);
        }
        // shuffle
        Collections.shuffle(arrayList);
    }
    public static long getMax(long n, ArrayList<Long> arrayList) {
        long max = arrayList.get(0);
        for (int i = 1; i < n; i++) {
            if (arrayList.get(i) > max) {
                max = arrayList.get(i);
            }
        }
        return max;
    }
    public static long getMax(long n, long[] list) {
        long max = list[0];
        for (int i = 1; i < n; i++) {
            if (list[i] > max) {
                max = list[i];
            }
        }
        return max;
    }

}
