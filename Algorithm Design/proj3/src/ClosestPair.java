import java.io.*;
import java.util.*;

public class ClosestPair {

    static class Point {
        double x, y;
        int id;

        Point(double x, double y, int id) {
            this.x = x;
            this.y = y;
            this.id = id;
        }
    }

    public static void main(String[] args) throws IOException {
        List<Point> pts;
        if (args.length >= 1) {
            pts = readPoints(new BufferedReader(new FileReader(args[0])));
        } else {
            System.out.println("Reading from console. Enter number of points followed by coordinates:");
            pts = readPoints(new BufferedReader(new InputStreamReader(System.in)));
        }
        int n = pts.size();

        Point[] px = pts.toArray(new Point[0]);
        Arrays.sort(px, Comparator.comparingDouble((Point p) -> p.x).thenComparingInt(p -> p.id));

        Point[] py = pts.toArray(new Point[0]);
        Arrays.sort(py, Comparator.comparingDouble((Point p) -> p.y).thenComparingInt(p -> p.id));

        double minDist = closest(px, py, 0, n - 1);
        System.out.printf("%.15f%n", minDist);
    }

    static List<Point> readPoints(BufferedReader br) throws IOException {
        List<Point> points = new ArrayList<>();
        String line = br.readLine().trim();
        int n = Integer.parseInt(line);
        for (int i = 0; i < n; i++) {
            line = br.readLine().trim();
            String[] parts = line.split("\\s+");
            double x = Double.parseDouble(parts[0]);
            double y = Double.parseDouble(parts[1]);
            points.add(new Point(x, y, i));
        }
        return points;
    }

    static double closest(Point[] px, Point[] py, int left, int right) {
        int n = right - left + 1;
        if (n <= 3) {
            return bruteForce(px, left, right);
        }

        int mid = (left + right) / 2;
        double midX = px[mid].x;

        Set<Integer> leftIds = new HashSet<>();
        for (int i = left; i <= mid; i++) {
            leftIds.add(px[i].id);
        }

        Point[] leftPy = new Point[mid - left + 1];
        Point[] rightPy = new Point[right - mid];
        int li = 0, ri = 0;
        for (Point p : py) {
            if (leftIds.contains(p.id)) {
                leftPy[li++] = p;
            } else {
                rightPy[ri++] = p;
            }
        }

        double dLeft = closest(px, leftPy, left, mid);
        double dRight = closest(px, rightPy, mid + 1, right);
        double d = Math.min(dLeft, dRight);

        List<Point> strip = new ArrayList<>();
        for (Point p : py) {
            if (Math.abs(p.x - midX) < d) {
                strip.add(p);
            }
        }

        for (int i = 0; i < strip.size(); i++) {
            for (int j = i + 1; j < strip.size() && (strip.get(j).y - strip.get(i).y) < d; j++) {
                double dist = distance(strip.get(i), strip.get(j));
                if (dist < d) {
                    d = dist;
                }
            }
        }

        return d;
    }

    static double bruteForce(Point[] points, int left, int right) {
        double min = Double.POSITIVE_INFINITY;
        for (int i = left; i <= right; i++) {
            for (int j = i + 1; j <= right; j++) {
                double d = distance(points[i], points[j]);
                if (d < min) {
                    min = d;
                }
            }
        }
        return min;
    }

    static double distance(Point p1, Point p2) {
        double dx = p1.x - p2.x;
        double dy = p1.y - p2.y;
        return Math.sqrt(dx * dx + dy * dy);
    }
}
