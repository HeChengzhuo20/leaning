public class e2 {
    public static void main(String[] args) {

    }
    public static int rectangle(int n){
        if(n==1){
            return 1;
        }
        if(n==2){
            return 1;
        }
        return rectangle(n-1)+rectangle(n-2);
    }
}
