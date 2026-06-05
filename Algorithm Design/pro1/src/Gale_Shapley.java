import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.util.*;

public class Gale_Shapley {
    private static Map<Integer, String> idToNameBoy = new HashMap<>();
    private static Map<String, Integer> nameToIdBoy = new HashMap<>();
    private static Map<Integer, String> idToNameGir = new HashMap<>();
    private static Map<String, Integer> nameToIdGir = new HashMap<>();
    public static void main(String[] args) {
        boolean readFile = true;
        if(readFile){
            String filePath = "D:/code/java课程学习/test/Algorithm Design/pro1/src/test1_case.txt";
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

        int[][] boyLove = new int[n][n];
        int[][] girLove = new int[n][n];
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
        int[][] boyRank = new int[n][n];//男生在女生心中排名，i为男生，j为女生，记录排名
        for(int i=0;i<n;i++){
            for(int j=0;j<n;j++){
                int boy=girLove[i][j];
                boyRank[boy][i]=j;
            }
        }
        /*排名喜爱度*/
        int[]fromWhichGir=new int[n];
        for(int i=0;i<n;i++){
            fromWhichGir[i]=0;
        }//记录现在i号男生该从哪遍历

        Queue <Integer> queue = new LinkedList<>();//自由的男生
        int [] match=new int[n]; //女生所匹配的男生
        for(int i=0;i<n;i++){
            match[i]=-1;
        }

        for(int i=0;i<n;i++){
            queue.add(i);
        }
        while(!queue.isEmpty()){
            int cur = queue.poll();
            for(int j=fromWhichGir[cur];j<n;j++){
                int gir=boyLove[cur][j];
                if(match[gir]==-1){
                    match[gir]=cur;
                    fromWhichGir[cur]=j+1;
                    break;
                }//女生自由的情况
                else if(match[gir]!=-1){
                    if (boyRank[cur][gir]<boyRank[match[gir]][gir]){
                        queue.add(match[gir]);
                        match[gir]=cur;
                        fromWhichGir[cur]=j+1;
                        break;
                    }
                }
            }
        }
        /*主要逻辑*/
        int[] matchBoy=new int[n];
        for(int i=0;i<n;i++){
           matchBoy[match[i]]=i;
        }//为了以给出男生的顺序打印

        List<String> sortedBoys = new ArrayList<>(idToNameBoy.values());
        Collections.sort(sortedBoys); // 字典序

        for(String boyName : sortedBoys){
            int boyId = nameToIdBoy.get(boyName);
            out.print(boyName + " ");
            out.println(idToNameGir.get(matchBoy[boyId]));
        }
        out.close();
    }
}
