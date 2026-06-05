import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;
import java.io.File;
import java.lang.reflect.Method;
import jxl.Workbook;
import jxl.write.Label;
import jxl.write.WritableSheet;
import jxl.write.WritableWorkbook;
public class RunningTimeSurvey {
    // Task Configuration:
    //             Task Name            Method Name             Max Input Size
    static String[][] taskList = {
            //{  "LinearTimeTest",        "linearTime",             "10000000"},
            //{  "LinearTimeTest",        "linearTimeCollections",  "10000000"},
            //{ "NlognTimeTest",       "NlognTime",              "1000000"},
            { "QuadraticTimeTest",   "QuadraticTime",          "100000"},
            //{ "CubicTimeTest",       "CubicTime",              "1000"},
            //{ "ExponentialTimeTest", "ExponentialTime",        "25"},
            //{ "FactorialTimeTest",   "FactorialTime",          "10"}

    };
    public static void main(String[] args) {
        String osName = System.getProperty("os.name");
        System.out.println(osName);
        try {
            // Framework Logic (Handles Excel Generation)
            File xlsFile = new File("RunningTimeSurvey.xls");
            // Create a workbook
            WritableWorkbook workbook = Workbook.createWorkbook(xlsFile);
            // Create a worksheet
            WritableSheet sheet = workbook.createSheet("RunningTime", 0);
            // the first row
            int max_upper=0,max_giant_upper=0;
            for(String[]taskInfo:taskList)
            {
                max_upper=Math.max(max_upper,Integer.parseInt(taskInfo[2]));
                if (taskInfo[0].equals("ExponentialTimeTest") || taskInfo[0].equals("FactorialTimeTest")) {
                    max_giant_upper=Math.max(max_giant_upper,Integer.parseInt(taskInfo[2]));
                }
            }
            for (int j = 1, n = 10; n <= max_upper; j++,n*=10) {
                sheet.addCell(new Label(j + 1, 0, "n = " + n));
            }
            int next_row=1;
            for (int i = 0; i < taskList.length; i++) {
                String[] taskInfo = taskList[i];
                if (taskInfo[0].equals("ExponentialTimeTest") || taskInfo[0].equals("FactorialTimeTest")) {
                    continue;
                }
                Class<?> me = Class.forName(Thread.currentThread().getStackTrace()[1].getClassName());
                Method method = me.getMethod(taskInfo[1], int.class);
                int upper = Integer.parseInt(taskInfo[2]);
                sheet.addCell(new Label(0, i + 1, taskInfo[0]));
                sheet.addCell(new Label(1, i + 1, taskInfo[1]));
                next_row=i+1;
                for (int j = 1, n = 1; Math.pow(10, j) <= upper; j++) {
                    n = 10 * n;
                    Long time = (Long) method.invoke(null, n);
                    // add data to sheet
                    sheet.addCell(new Label(j + 1, i + 1, time.toString()));
                }
            }
            ++next_row;
            for (int j = 1, n = 10; n <= max_giant_upper; j++,++n) {
                sheet.addCell(new Label(j + 1, next_row, "n = " + n));
            }
            ++next_row;
            for(String[]taskInfo:taskList)
            {
                if (!(taskInfo[0].equals("ExponentialTimeTest") || taskInfo[0].equals("FactorialTimeTest"))) {
                    continue;
                }
                Class<?> me = Class.forName(Thread.currentThread().getStackTrace()[1].getClassName());
                Method method = me.getMethod(taskInfo[1], int.class);
                int upper = Integer.parseInt(taskInfo[2]);
                sheet.addCell(new Label(0, next_row, taskInfo[0]));
                sheet.addCell(new Label(1, next_row, taskInfo[1]));
                for (int j = 1, n = 10; n <= upper; j++) {
                    ++n;
                    Long time = (Long) method.invoke(null, n);
                    // add data to sheet
                    sheet.addCell(new Label(j + 1, next_row, time.toString()));
                }
                ++next_row;
            }
            workbook.write();
            workbook.close();
        } catch (Exception e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
    }
    // ================= Student Implementation Area =================
    // Example: linearTime using ArrayList
    public static long linearTimeCollections(int n) {
        // Generate Data
        ArrayList<Long> arrayList = new ArrayList<Long>(n);
        generateArrayList(n, arrayList);
        // Start Time
        long timeStart = System.currentTimeMillis();
        // Algorithm: get max value in a array
        getMax(n, arrayList);
        // End Time
        long timeEnd = System.currentTimeMillis();
        long timeCost = timeEnd - timeStart;
        return timeCost;// return timeCost
    }

    // Example: linearTime using array
    public static long linearTime(int n) {
        long[] list = new long[n];
        generateList(n, list);
        long timeStart = System.currentTimeMillis();
        getMax(n, list);
        long timeEnd = System.currentTimeMillis();
        long timeCost = timeEnd - timeStart;
        return timeCost;
    }

    // TODO: Implement NlognTime
    public static long NlognTime(int n) {
        // 1. Generate Data
        ArrayList<Long> arrayList = new ArrayList<Long>(n);
        generateArrayList(n, arrayList);
        long[] array = new long[n];
        for (int i = 0; i < n; i++) {
            array[i] = arrayList.get(i);
        }
        // 2. Start Time
        long timeStart = System.currentTimeMillis();
        // 3. Algorithm (e.g., Heap Sort)
        mergeSort(array,n);
        // 4. End Time
        long timeEnd = System.currentTimeMillis();
        return timeEnd-timeStart; // return timeCost
    }
    public static void mergeSort(long[] arr,int n) {
        int p;
        if (n > 1) {
            p = n/2;
            long[] arr1 = new long[p];
            long[] arr2 = new long[n-p];
            for (int i = 0; i < p; i++) {
                arr1[i] = arr[i];
            }
            for (int i = 0; i < n-p; i++) {
                arr2[i] = arr[i+p];
            }
            mergeSort(arr1,p);
            mergeSort(arr2,n-p);
            long[]merged=merge(arr1,p,arr2,n-p);
            for (int i = 0; i < n; i++) {
                arr[i]=merged[i];
            }
        }
    }
    public static long[] merge(long[] arr1,int p,long[]arr2,int q){
        long[] arr = new long[p+q];
        int x = 0;
        int y = 0;
        for (int j = 0; j < p+q; j++) {
            if (x < p && (y >= q || arr1[x] <= arr2[y])) {
                arr[j] = arr1[x];
                x++;
            } else {
                arr[j] = arr2[y];
                y++;
            }
        }
        return arr;
    }

    // TODO: Implement QuadraticTime
    public static long QuadraticTime(int n) {
        // 1. Generate Data
        ArrayList<Long> arrayList1 = new ArrayList<Long>(n);
        ArrayList<Long> arrayList2 = new ArrayList<Long>(n);
        generateArrayList(n, arrayList1);
        generateArrayList(n, arrayList2);
        long[][] array1 = new long[n][2];

        for (int i = 0; i < n; i++) {
            array1[i][0] = arrayList1.get(i);
            array1[i][1] = arrayList2.get(i);
        }
        // 2. Start Time
        long timeStart = System.currentTimeMillis();
        // 3. Algorithm
        getMinDis(array1,n);
        // 4. End Time
        long timeEnd = System.currentTimeMillis();
        return timeEnd-timeStart; // return timeCost
    }
    public static long getMinDis(long[][] array1,int n) {
        long min=Long.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            for (int j = i; j < n; j++) {
                long dis=Math.abs(array1[i][0]-array1[j][0])+Math.abs(array1[i][1]-array1[j][1]);
                if (dis < min) {
                    min=dis;
                }
            }
        }
        return min;
    }

    // TODO: Implement CubicTime
    public static long CubicTime(int n) {
        int[][] sets = new int[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                sets[i][j] = j + i; // 这样构造保证数据有重叠也有差异
            }
        }
        long timeStart = System.currentTimeMillis();
        findDisJoint(sets,n);
        long timeEnd = System.currentTimeMillis();
        return timeEnd-timeStart;
    }

    public static void findDisJoint(int[][] sets, int n) {
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                // 只要这里只有一层循环，整体就是 n * n * n = n^3
                for (int k = 0; k < n; k++) {
                    if (sets[i][k] == sets[j][k]) { // 简化对比逻辑
                        break;
                    }
                }
            }
        }
    }

    // TODO: Implement ExponentialTime
    public static long ExponentialTime(int n) {
        String s=generateRandomString(n);
        long timeStart = System.currentTimeMillis();
        findCombinations("",0,s);
        long timeEnd = System.currentTimeMillis();
        return timeEnd-timeStart;
    }
    public static void findCombinations(String current, int index, String original) {
        for (int i = index; i < original.length(); i++) {
            String nextCombination = current + original.charAt(i);
            findCombinations(nextCombination, i + 1, original);
        }
    }
    public static String generateRandomString(int n) {
        // 定义字符池
        String characters = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder sb = new StringBuilder(n);
        Random random = new Random();

        for (int i = 0; i < n; i++) {
            // 随机产生一个索引
            int index = random.nextInt(characters.length());
            // 获取对应字符并追加
            sb.append(characters.charAt(index));
        }
        return sb.toString();
    }

    // TODO: Implement FactorialTime
    public static long FactorialTime(int n) {
         String str=generateRandomString(n);
         long timeStart = System.currentTimeMillis();
         listAllCase(str,"");
         long timeEnd = System.currentTimeMillis();
        return timeEnd-timeStart;
    }
    public static void listAllCase(String str, String ans) {
        if (str.length() == 0) {
            return; // 递归终点
        }
        for (int i = 0; i < str.length(); i++) {
            char ch = str.charAt(i);
            String remain = str.substring(0, i) + str.substring(i + 1);
            listAllCase(remain, ans + ch);
        }
    }

    // ================= Helper Methods (Provided) =================
    public static void generateList(int n, long[] list) {
        for (int i = 0; i < n; i++) {
            list[i] = i;
        }
        // shuffle
        Random rnd = new Random();
        for (int i = list.length; i > 1; i--) {
            int j = rnd.nextInt(i);
            long temp = list[j];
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