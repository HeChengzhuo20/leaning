import java.io.*;
import java.util.*;

public class BruteForce {
    public static void main(String[] args) throws IOException {
        List<double[]> points;
        if (args.length >= 1) {
            points = readPoints(new BufferedReader(new FileReader(args[0])));
        } else {
            System.out.println("Reading from console. Enter number of points followed by coordinates:");
            points = readPoints(new BufferedReader(new InputStreamReader(System.in)));
        }
        double minDist = Double.POSITIVE_INFINITY;

        for (int i = 0; i < points.size(); i++) {
            for (int j = i + 1; j < points.size(); j++) {
                double d = distance(points.get(i), points.get(j));
                if (d < minDist) {
                    minDist = d;
                }
            }
        }

        System.out.printf("%.15f%n", minDist);
    }

    static List<double[]> readPoints(BufferedReader br) throws IOException {
        List<double[]> points = new ArrayList<>();
        String line = br.readLine().trim();
        int n = Integer.parseInt(line);
        for (int i = 0; i < n; i++) {
            line = br.readLine().trim();
            String[] parts = line.split("\\s+");
            double x = Double.parseDouble(parts[0]);
            double y = Double.parseDouble(parts[1]);
            points.add(new double[]{x, y});
        }
        return points;
    }

    static double distance(double[] p1, double[] p2) {
        double dx = p1[0] - p2[0];
        double dy = p1[1] - p2[1];
        return Math.sqrt(dx * dx + dy * dy);
    }
}
