import java.util.ArrayList;
import java.util.Scanner;
import java.util.Stack;

public class Bipartite_tree {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        int m = sc.nextInt();
        ArrayList<ArrayList<Integer>>  adj = new ArrayList<>(n);
        for (int k = 0; k < n; k++) {
            adj.add(new ArrayList<>());
        }
        for (int j = 0; j < m; j++) {
            int u = sc.nextInt();
            int v = sc.nextInt();
            adj.get(u).add(v);
            adj.get(v).add(u);
        }
        int[] colors = new int[n];
        for (int i = 0; i < n; i++) {
            colors[i] = 0;//表示未染色
        }
        Stack<Integer> stack = new Stack<>();
        stack.push(0);
        colors[0] = 1;//染色为1
        boolean[] visited = new boolean[n];
        while(!stack.isEmpty()){
            int x = stack.pop();
            visited[x] = true;
            for(int i=0;i<adj.get(x).size();i++){
                if(colors[adj.get(x).get(i)]==0){
                    colors[adj.get(x).get(i)] = colors[x]%2+1;
                }
                if (colors[adj.get(x).get(i)]==colors[x]){
                    System.out.println("No");
                    return;
                }
                if (!visited[adj.get(x).get(i)]){
                    stack.push(adj.get(x).get(i));
                }
            }
        }
        System.out.println("Yes");
    }
}
