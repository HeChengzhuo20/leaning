
import java.util.Scanner;
public class e4 {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        String input = scanner.nextLine();
        findCombinations("", 0, input);
    }
    public static void findCombinations(String current, int index, String original) {
        for (int i = index; i < original.length(); i++) {
            String nextCombination = current + original.charAt(i);
            System.out.print(nextCombination + " ");
            findCombinations(nextCombination, i + 1, original);
        }
    }
}