import java.util.*;

public class D_top {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        int m = sc.nextInt();
        ArrayList<ArrayList<Integer>> graph=new ArrayList<>(n);
        ArrayList<ArrayList<Integer>> graph_reverse=new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            graph.add(new ArrayList<>());
            graph_reverse.add(new ArrayList<>());
        }
        for (int i = 0; i < m; i++) {
            int u = sc.nextInt();
            int v = sc.nextInt();
            graph.get(u).add(v);
            graph_reverse.get(v).add(u);
        }
        int a=sc.nextInt();
        int b=sc.nextInt();
        int[] top_sort = new int[n];
        int[] new_sort = new int[n];
        int[] top_rank = new int[n];
        for (int i = 0; i < n; i++) {
            top_sort[i] = sc.nextInt();
        }
        for (int i = 0; i < n; i++) {
            new_sort[i] = top_sort[i];
            top_rank[top_sort[i]] = i;
        }
        ArrayList<Integer> rev_backward=new ArrayList<>();
        ArrayList<Integer> forward=new ArrayList<>();
        ArrayList<Integer> independent=new ArrayList<>();
        boolean[] visited=new boolean[n];
        boolean circle=false;
        boolean start=false;
        boolean end=false;
        if (top_rank[a] > top_rank[b]) {
           Queue<Integer> q=new LinkedList<>();
           q.offer(a);
           while (!q.isEmpty()) {
               int u=q.poll();
               visited[u]=true;
               rev_backward.add(u);
               for (int v:graph_reverse.get(u)) {
                   if (top_rank[v] >= top_rank[b] && top_rank[v] <= top_rank[a] ) {
                       q.offer(v);
                   }
               }
           }
           q.offer(b);
           while (!q.isEmpty()) {
               int u=q.poll();
               if (visited[u]) {circle=true;}
               visited[u]=true;
               forward.add(u);
               for (Integer v:graph.get(u)) {
                   if (top_rank[v] >= top_rank[b] && top_rank[v] <= top_rank[a] ) {
                       q.offer(v);
                   }
               }
           }
            for (int i = 0; i < top_sort.length; i++) {
                if (top_sort[i] == b) {
                    start=true;
                }
                if (top_sort[i] == a) {
                    end=true;
                }
                if (!visited[top_sort[i]]&&start&&!end) {
                    independent.add(top_sort[i]);
                    new_sort[i]=top_sort[i];
                }
            }
            int cur=0;
            if (!circle) {
                for (int i = 0; i <top_sort.length; i++) {
                    if (top_sort[i] == b) {
                        cur=i;
                        for (int j = 0; j < rev_backward.size(); j++) {
                            new_sort[cur+j]=rev_backward.get(rev_backward.size()-j-1);
                        }
                    }
                }
                cur=cur+rev_backward.size()+independent.size();
                for (int j = 0; j <forward.size(); j++) {
                    new_sort[cur+j]=forward.get(j);
                }
            }
        }
        System.out.print("B:");
        for (int i = 0; i < rev_backward.size(); i++) {
            System.out.print(rev_backward.get(rev_backward.size()-1-i)+" ");
        }
        System.out.println();
        System.out.print("F:");
        for (int i = 0; i < forward.size(); i++) {
            System.out.print(forward.get(i)+" ");
        }
        System.out.println();
        System.out.print("I:");
        for (int i = 0; i < independent.size(); i++) {
            System.out.print(independent.get(i)+" ");
        }
        System.out.println();
        if (top_rank[a] > top_rank[b]) {
            if (circle) {
                System.out.print("CYCLE");
            } else {System.out.print("UPDATED: ");
            for (int i = 0; i < new_sort.length; i++) {
                System.out.print(new_sort[i] + " ");
            }
            }
        }else {
            System.out.print("UPDATED: ");
            for (int i = 0; i < top_sort.length; i++) {
                System.out.print(top_sort[i] + " ");
            }
        }
    }
}













