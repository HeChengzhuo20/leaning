import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;

public class brute_force {
    private static int[] arr;
    public static void main(String[] args) {
        boolean readFile = true;
        if(readFile){
            String filePath ="D:/code/java课程学习/test/Algorithm Design/week9/1.in" ;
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
        arr = new int[n];

        for(int i = 0; i < n; i++){
            arr[i] = in.nextInt();
        }
        long startTime = System.currentTimeMillis();
        long inverse = 0L;


        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                if (arr[i] > arr[j]) {
                    inverse++;
                }
            }
        }
        long endTime = System.currentTimeMillis();
        out.println(inverse);
        out.println(endTime - startTime+"ms");
        out.close();
    }
}
