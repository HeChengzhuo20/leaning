import java.util.ArrayList;

public class e3 {
    public static void main(String[] args) {
        String str="abc";
        ArrayList<String> list=listAllCase(str);
        for(String s:list){
            System.out.println(s);
        }
    }
    public static ArrayList<String> listAllCase(String str){
        ArrayList<String> list1 = new ArrayList<>();//要返回的
        if (str.length() == 0) {
            list1.add("");
            return list1;
        }//结束条件
        for(int i=0;i<str.length();i++){
            char ch=str.charAt(i);
            StringBuilder sb = new StringBuilder(str);
            sb.deleteCharAt(i);
            String remain= sb.toString();
            ArrayList<String> list=listAllCase(remain);
            for(String s:list){
                list1.add(s+ch);
            }
        }
        return list1;
    }
}
