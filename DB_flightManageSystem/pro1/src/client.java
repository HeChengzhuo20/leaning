
public class client {
    public static void main(String[] args) {
        DataManipulation dm = new DatabaseManipulation();

        try {
            dm.openDatasource();
            dm.load();
            dm.functionChoose();
        } catch (Exception e) {
            System.err.println("程序运行出错: " + e.getMessage());
        } finally {
            dm.closeDatasource();
        }
    }
}
