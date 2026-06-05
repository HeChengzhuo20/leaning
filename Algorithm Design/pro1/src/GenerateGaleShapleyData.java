import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class GenerateGaleShapleyData {

    public static void main(String[] args) {
        Random random = new Random();

        // 随机生成 n 的大小，这里设定为 3 到 10 之间，你可以根据需要修改范围
        int n = random.nextInt(5) + 3;
        System.out.println(n);

        List<String> boys = new ArrayList<>();
        List<String> girls = new ArrayList<>();

        // 生成男生和女生的名字 (例如: B0, B1... 和 G0, G1...)
        for (int i = 0; i < n; i++) {
            boys.add("B" + i);
            girls.add("G" + i);
        }

        // 打印所有男生名字，空格隔开
        for (int i = 0; i < n; i++) {
            System.out.print(boys.get(i) + (i == n - 1 ? "" : " "));
        }
        System.out.println();

        // 打印所有女生名字，空格隔开
        for (int i = 0; i < n; i++) {
            System.out.print(girls.get(i) + (i == n - 1 ? "" : " "));
        }
        System.out.println();

        // 生成男生的喜爱度排名 (每行是一个男生心中女生的随机排序)
        for (int i = 0; i < n; i++) {
            List<String> boyPreference = new ArrayList<>(girls);
            // 打乱女生列表，模拟随机喜爱度
            Collections.shuffle(boyPreference, random);
            for (int j = 0; j < n; j++) {
                System.out.print(boyPreference.get(j) + (j == n - 1 ? "" : " "));
            }
            System.out.println();
        }

        // 生成女生的喜爱度排名 (每行是一个女生心中男生的随机排序)
        for (int i = 0; i < n; i++) {
            List<String> girlPreference = new ArrayList<>(boys);
            // 打乱男生列表，模拟随机喜爱度
            Collections.shuffle(girlPreference, random);
            for (int j = 0; j < n; j++) {
                System.out.print(girlPreference.get(j) + (j == n - 1 ? "" : " "));
            }
            System.out.println();
        }
    }
}