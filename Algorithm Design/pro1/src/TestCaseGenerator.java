import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class TestCaseGenerator {

    public static void main(String[] args) {
        int n = 200;
        String fileName = "D:/code/java课程学习/test/Algorithm Design/pro1/src/test_category6_random.txt";

        generateRandomCase(n, fileName, true); // false 为完全随机，true 为“大众情人”分布
        System.out.println("测试用例已生成: " + fileName);
    }

    /**
     * @param n 规模
     * @param filePath 输出路径
     * @param skewed 是否开启倾斜分布（模拟大众情人，增加算法压力）
     */
    public static void generateRandomCase(int n, String filePath, boolean skewed) {
        try (PrintWriter out = new PrintWriter(new FileWriter(filePath))) {
            Random random = new Random();

            // 1. 打印 N
            out.println(n);

            // 2. 生成男生和女生的名字
            List<String> boys = new ArrayList<>();
            List<String> girls = new ArrayList<>();
            for (int i = 1; i <= n; i++) {
                boys.add("B" + i);
                girls.add("G" + i);
            }
            Collections.shuffle(boys);
            Collections.shuffle(girls);
            out.println(String.join(" ", boys));
            out.println(String.join(" ", girls));

            // 3. 生成男生偏好 (针对 Category 6 的不同分布逻辑)
            for (int i = 0; i < n; i++) {
                List<String> pref = new ArrayList<>(girls);
                if (skewed && random.nextDouble() > 0.5) {
                    // 模拟倾斜分布：让一部分男生极度偏好前几个女生
                    // 这种分布会造成 Gale-Shapley 算法产生大量的“踢人/替换”操作
                    Collections.sort(pref.subList(0, Math.min(n, 5)));
                } else {
                    Collections.shuffle(pref);
                }
                out.println(String.join(" ", pref));
            }

            // 4. 生成女生偏好
            for (int i = 0; i < n; i++) {
                List<String> pref = new ArrayList<>(boys);
                Collections.shuffle(pref);
                out.println(String.join(" ", pref));
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
