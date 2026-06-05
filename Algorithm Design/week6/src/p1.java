import java.util.Arrays;
import java.util.Scanner;

public class p1 {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        int[][] jobs = new int[n][2];
        for (int i = 0; i < n; i++) {
            jobs[i][0] = sc.nextInt(); // start
            jobs[i][1] = sc.nextInt(); // end
        }
        Arrays.sort(jobs, (a, b) -> Integer.compare(a[1], b[1]));
        int num = 1;
        int curTime = jobs[0][1];
        for (int i = 1; i < n; i++) {
            if (jobs[i][0] >= curTime) {
                num++;
                curTime = jobs[i][1];
            }
        }
        System.out.println(num);
    }
}
