import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Scanner;

public class p2 {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        double[][] times = new double[n][2];
        for (int i = 0; i < n; i++) {
            times[i][0] = sc.nextDouble();
            times[i][1] = sc.nextDouble();
        }
        Arrays.sort(times, Comparator.comparingDouble(a -> a[0]));
        int num=0;
        double curTime=times[0][1];
        ArrayList<Double>  list = new ArrayList<>();
        for (int i = 1; i < n; i++) {
            if (list.size()!=0){
                curTime=list.get(0);
            }
            if (times[i][0] < curTime) {
                num++;
                buildHeap(list,times[i][1]);
            }else {
                deleteMin(list);
                buildHeap(list,times[i][1]);
            }
        }
        System.out.println(num);
    }
public static void buildHeap(ArrayList<Double> heap, double insert) {
    heap.add(insert);
    int size = heap.size() - 1;
    while (size > 0 && heap.get(size) < heap.get((size - 1) / 2)) {
        Double temp = heap.get((size - 1) / 2);
        heap.set((size - 1) / 2, heap.get(size));
        heap.set(size, temp);
        size = (size - 1) / 2;
    }
}

public static void deleteMin(ArrayList<Double> heap) {
    heap.set(0, heap.get(heap.size() - 1));
    heap.remove(heap.size() - 1);
    int x = 0;
    while (2 * x + 2 < heap.size() && heap.get(x) > (heap.get(2 * x + 1) < heap.get(2 * x + 2) ? heap.get(2 * x + 1) : heap.get(2 * x + 2))) {
        Double temp = heap.get(x);
        if (heap.get(2 * x + 2) < heap.get(2 * x + 1)) {
            heap.set(x, heap.get(2 * x + 2));
            heap.set(2 * x + 2, temp);
            x = 2 * x + 2;
        } else {
            heap.set(x, heap.get(2 * x + 1));
            heap.set(2 * x + 1, temp);
            x = 2 * x + 1;
        }
    }
    while (2 * x + 2 >= heap.size() && 2 * x + 1 < heap.size() && heap.get(x) > heap.get(2 * x + 1)) {
        Double temp = heap.get(x);
        heap.set(x, heap.get(2 * x + 1));
        heap.set(2 * x + 1, temp);
        x = 2 * x + 1;
    }
}
}
