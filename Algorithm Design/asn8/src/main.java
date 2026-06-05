import java.util.Scanner;

public class main{


    private static final long MOD = 1000001011L;
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        while (scanner.hasNextLong()) {
            long n = scanner.nextLong();

            // 计算 2^n % MOD
            long powerOf2 = fastPower(2, n);


            long term1 = (14 * powerOf2) % MOD;
            long term2 = (9 * (n % MOD)) % MOD;

            long numerator;
            if ((n & 1) == 1) {
                // n 是奇数：14 * 2^n - 9n - 10
                numerator = (term1 - term2 - 10) % MOD;
            } else {
                // n 是偶数：14 * 2^n - 9n - 11
                numerator = (term1 - term2 - 11) % MOD;
            }

            numerator = (numerator + MOD) % MOD;

            //计算 3 的逆元
            long inv3 = fastPower(3, MOD - 2);

            // 分子 * 逆元 % MOD
            long ans = (numerator * inv3) % MOD;

            System.out.println(ans);
        }
        scanner.close();
    }


    private static long fastPower(long base, long exp) {
        long result = 1;
        base = base % MOD;
        while (exp > 0) {
            if ((exp & 1) == 1) {
                result = (result * base) % MOD;
            }
            base = (base * base) % MOD;
            exp >>= 1;
        }
        return result;
    }

}
