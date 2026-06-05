import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.util.HashMap;
import java.util.Map;

public class brute_force {
    private static Map<Integer, String> idToNameBoy = new HashMap<>();
    private static Map<String, Integer> nameToIdBoy = new HashMap<>();
    private static Map<Integer, String> idToNameGir = new HashMap<>();
    private static Map<String, Integer> nameToIdGir = new HashMap<>();
    private static int boyNum = 0;
    private static int[][] boyLove;
    private static int[][] girLove;
    private static int[][] boyRank;
    private static int[][] girlRank;
    private  static int[] boyPriorAsw;
    private static  int min=Integer.MAX_VALUE;
    public static void main(String[] args) {
        boolean readFile = false;
        boolean printAll =false;
        if(readFile){
            String filePath = "D:/code/java课程学习/test/Algorithm Design/pro1/src/test8_t3.txt";
            File file = new File(filePath);

            if (file.exists()) {
                try {
                    System.setIn(new FileInputStream(file));
                } catch (FileNotFoundException e) {
                    throw new RuntimeException(e);
                }
                System.out.println("成功加载测试用例文件，开始测试...");
            } else {
                System.err.println("找不到文件: " + filePath + "，请确认路径是否正确！");
                return;
            }
        }
        QReader in = new QReader();
        QWriter out = new QWriter();
        int n = in.nextInt();//总对数
        boyNum = n;
        for(int i=0;i<n;i++){
            String str = in.next();
            idToNameBoy.put(i,str);
            nameToIdBoy.put(str,i);
        }
        for(int i=0;i<n;i++){
            String str = in.next();
            idToNameGir.put(i,str);
            nameToIdGir.put(str,i);
        }
        /*用hashmap转换名字与id以便于管理*/
         boyLove = new int[n][n];
         girLove = new int[n][n];
        for(int i=0;i<n;i++){
            for(int j=0;j<n;j++){
                String str = in.next();
                try {
                    boyLove[i][j] = nameToIdGir.get(str);
                }catch (Exception e){
                    System.out.print("输入存在错误");
                    return;
                }
            }
        }
        for(int i=0;i<n;i++){
            for(int j=0;j<n;j++){
                String str = in.next();
                try {
                    girLove[i][j] = nameToIdBoy.get(str);
                }catch (Exception e){
                    System.out.print("输入存在错误");
                    return;
                }
            }
        }
        /*创建男女喜爱度排名表*/
         boyRank = new int[n][n];//男生在女生心中排名，i为男生，j为女生，记录排名
        for(int i=0;i<n;i++){
            for(int j=0;j<n;j++){
                int boy=girLove[i][j];
                boyRank[boy][i]=j;
            }
        }
         girlRank = new int[n][n];//女生在男生心中排名，i为女生，j为男生，记录排名
        for(int i=0;i<n;i++){
            for(int j=0;j<n;j++){
                int girl=boyLove[i][j];
                girlRank[girl][i]=j;
            }
        }

        //列出所有可能情况
        boolean[] usedGirls = new boolean[n];
        int[] currentMatch=new int[n];
        boyPriorAsw = new int[n];
        backtrack(0,usedGirls,currentMatch,out,printAll);
        for(int j=0;j<n;j++){
            out.println(idToNameBoy.get(j)+" "+idToNameGir.get(boyPriorAsw[j]));
        }
        out.close();
    }
    //验证稳定匹配
    public static boolean checkStable(int[]match,int[][] boyLove,int[][] girLove,int[][] girlRank,int[][] boyRank){
        int[] match_gir=new int[match.length];
        for(int i=0;i<match.length;i++){
            match_gir[match[i]]=i;
        }
        for (int boy = 0; boy < match.length; boy++) {
            int curGirl=match[boy];
            int curGirlRank=girlRank[curGirl][boy];
            for (int j = 0; j <curGirlRank ; j++) {
                curGirl=boyLove[boy][j];
                int boy2=match_gir[curGirl];
                if(boyRank[boy2][curGirl]>boyRank[boy][curGirl]){
                    return false;
                }
            }
        }
        return true;
    }
    public static void backtrack(int boyIndex, boolean[] usedGirls, int[] currentMatch,QWriter out,boolean printAll) {
        // 终止条件：所有男生都配对了
        if (boyIndex == boyNum) {
            if (checkStable(currentMatch,boyLove,girLove,girlRank,boyRank)){
                int totalSatisfied=0;
                for(int i=0;i<currentMatch.length;i++){
                    totalSatisfied+=girlRank[currentMatch[i]][i];
                }
                if(min>totalSatisfied){
                    boyPriorAsw = currentMatch.clone();
                    min=totalSatisfied;
                }
                if (printAll) {for (int i = 0; i <boyNum; i++) {
                    out.println(idToNameBoy.get(i)+" "+idToNameGir.get(currentMatch[i]));
                }
                    out.println("");}
            }
            return ;
        }

        for (int girId = 0; girId < boyNum; girId++) {
            if (!usedGirls[girId]) { // 如果这个女生还没被匹配
                usedGirls[girId] = true;   // 标记已使用
                currentMatch[boyIndex] = girId; // 记录当前匹配 (Boy_boyIndex -> Girl_girId)

                backtrack(boyIndex + 1, usedGirls, currentMatch,out,printAll); // 递归给下一个男生选

                usedGirls[girId] = false;  // 回溯：撤销选择，以便下一次循环尝试别的女生
            }
        }
    }
}
