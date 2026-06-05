import java.io.*;
import java.util.*;

public class test1 {
    public static void main(String[] args) throws IOException {
        int n = 1000;
        String fileName = "test1_case.txt";
        PrintWriter out = new PrintWriter(new BufferedWriter(new FileWriter(fileName)));

        // 1. 写入 n
        out.println(n);

        // 2. 生成男生名字: Boy0, Boy1 ...
        for (int i = 0; i < n; i++) {
            out.print("Boy" + i + (i == n - 1 ? "" : " "));
        }
        out.println();

        // 3. 生成女生名字: Girl0, Girl1 ...
        for (int i = 0; i < n; i++) {
            out.print("Girl" + i + (i == n - 1 ? "" : " "));
        }
        out.println();

        // 准备用于随机打乱的列表
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < n; i++) indices.add(i);

        // 4. 生成每个男生的偏好列表 (随机打乱女生名)
        for (int i = 0; i < n; i++) {
            Collections.shuffle(indices);
            for (int j = 0; j < n; j++) {
                out.print("Girl" + indices.get(j) + (j == n - 1 ? "" : " "));
            }
            out.println();
        }

        // 5. 生成每个女生的偏好列表 (随机打乱男生名)
        for (int i = 0; i < n; i++) {
            Collections.shuffle(indices);
            for (int j = 0; j < n; j++) {
                out.print("Boy" + indices.get(j) + (j == n - 1 ? "" : " "));
            }
            out.println();
        }

        out.close();
        File file = new File(fileName);
        System.out.println("文件绝对路径是: " + file.getAbsolutePath());
    }
}
