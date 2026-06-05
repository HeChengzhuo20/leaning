import java.util.Scanner;
import java.util.Stack;

public class Flood_Fill_Simulation {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        int m = sc.nextInt();
        int[][] matrix = new int[n+2][m+2];
        for (int i = 0; i < n+2; i++) {
            for (int j = 0; j < m+2; j++) {
                matrix[i][j] = -1;
            }
        }
        for (int i = 1; i < n+1; i++) {
            for (int j = 1; j < m+1; j++) {
                matrix[i][j] = sc.nextInt();
            }
        }
        int startI = sc.nextInt()+1;
        int startJ = sc.nextInt()+1;
        int color = sc.nextInt();
        node start=new node(startI,startJ);
        Stack<node>stack=new Stack<>();
        stack.push(start);
        boolean [][] bfs=new boolean[n+2][m+2];
        for(int i=0;i<n+2;i++){
            for(int j=0;j<m+2;j++){
                bfs[i][j]=true;
            }
        }
        while(!stack.isEmpty()){
            node current=stack.pop();
            int x=current.x;
            int y=current.y;
            if(matrix[x+1][y]==matrix[x][y]&&bfs[x+1][y]){
                stack.push(new node(x+1,y));
            }
            if(matrix[x-1][y]==matrix[x][y]&&bfs[x-1][y]){
                stack.push(new node(x-1,y));
            }
            if(matrix[x][y+1]==matrix[x][y]&&bfs[x][y+1]){
                stack.push(new node(x,y+1));
            }
            if(matrix[x][y-1]==matrix[x][y]&&bfs[x][y-1]){
                stack.push(new node(x,y-1));
            }
            matrix[x][y]=color;
            bfs[x][y]=false;
        }
        System.out.println();
        for(int i=1;i<n+1;i++){
            for(int j=1;j<m+1;j++){
                System.out.print(matrix[i][j]+" ");
            }
            System.out.println();
        }
    }
}
class node{
    int x;
    int y;
    public node(int x, int y){
        this.x = x;
        this.y = y;
    }
}
