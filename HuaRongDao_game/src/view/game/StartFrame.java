package view.game;

import model.MapModel;
import view.FrameUtil;
import view.login.User;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Array;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;


public class StartFrame extends JFrame {
    private Model mod;

    private int width;
    private int height;
    private JLabel button;
  //  private GameFrame gameFrame;
    ArrayList<int[][]> i=new ArrayList<>();
    private JButton game1;
    private JButton game2;
    private JButton game3;
    private WinFrame winFrame;
    private MapModel mapModel;
    private User loggedInUser;
    private JButton load;
    public void setLoggedInuser(User user) {
        this.loggedInUser = user;
        load.setVisible(user != null);
    }
    private int props;
    public StartFrame(int width, int height) {
        try {
            BufferedImage image0= ImageIO.read(getClass().getResource("/image/title.jpg"));
            this.setIconImage(image0);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        this.setTitle("Klotski Puzzle");
        this.width = width;
        this.height = height;
        this.mapModel = mapModel;
        this.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        this.setSize(width, height);
        this.setLocationRelativeTo(null);
        this.setVisible(false);
        this.setLayout(null);
        i.add(new int[][]{
                        {1, 2, 2, 1},
                        {1, 3, 2, 2},
                        {1, 3, 4, 4},
                        {0, 0, 4, 4}});
        i.add(new int[][]{{3,4,4,3},
                          {3,4,4,3},
                          {3,2,2,3},
                          {3,0,0,3},
                          {1,0,0,1}});

        button=new JLabel("Select Level");
        button.setLocation(88,50);
        button.setFont(new Font("Arial",Font.BOLD,20));
        button.setForeground(Color.black);
        button.setSize(150, 30);
        this.add(button);
        ImageIcon buttonIcon1 = new ImageIcon("D:/JAVA/src (6)/src/image/bb2.jpg");
        ImageIcon buttonIcon2 = new ImageIcon("D:/JAVA/src (6)/src/image/bb1.jpg");
        ImageIcon buttonIcon3 = new ImageIcon("D:/JAVA/src (6)/src/image/props.jpg");
        game3 = new JButton(buttonIcon3);
        game3.setBounds(100, 300, 100, 30);
        game3.setFont(new Font("serif", Font.PLAIN, 20));
        this.add(game3);

        game1 = new JButton( buttonIcon1);
        game2= new JButton( buttonIcon2);
        load=new JButton(buttonIcon1);
        game2.setBounds(100, 400, 100, 30);
        game1.setBounds(100, 500, 100, 30);
        load .setBounds(100,200,100,30);
        game2.setFont(new Font("serif", Font.PLAIN, 20));
        game1.setFont(new Font("serif", Font.PLAIN, 20));
        load.setFont(new Font("serif", Font.PLAIN, 20));
        game2.setBackground(Color.white);
        load.setBackground(Color.white);
        game1.setBackground(Color.white);
        game1.setForeground(Color.red);
        game2.setForeground(Color.red);
        load.setForeground(Color.red);
        this.add(game2);
        this.add(game1);
        this.add(load);

        game2.addActionListener(e -> {
            setProps(0);
       mapModel=new MapModel(new int[][]{
               {1, 2, 2, 1},
               {1, 3, 2, 2},
               {1, 3, 4, 4},
               {0, 0, 4, 4}});
           //mapModel.setMatrix(i.get(1));
            GameFrame gameFrame = new GameFrame(600, 450, mapModel,winFrame,loggedInUser);

            //gameFrame.setVisible(true);
            gameFrame.setVisible(false);
            this.setVisible(false);
            winFrame.setGameFrame(gameFrame);
            mod=new Model(300, 300 ,gameFrame);
            mod.setVisible(true);



           // this.setSize(gameFrame.getGamePanel().getModel().getWidth() * gameFrame.getGamePanel().getGRID_SIZE()+ 4, gameFrame.getGamePanel().getModel().getHeight() *  gameFrame.getGamePanel().getGRID_SIZE() + 4);



            //gameFrame.setGamePanel(new GamePanel(gameFrame.getGamePanel().getModel()));
           // gameFrame.getController().restartGame();
          //  gameFrame.getGamePanel().initialGame();
          //  gameFrame.getGamePanel().requestFocus();
          //  ImageIcon icon = new ImageIcon("image/back0.jpg");
          //  JLabel label = new JLabel(icon);
          //  label.setBounds(6, 70, 250, 300);
           // gameFrame.add(label);
//


        });


        game3.addActionListener(e -> {
            setProps(1);
            mapModel=new MapModel(new int[][]{{3,3,1,3},
                    {3,3,1,3},
                    {4,4,0,3},
                    {4,4,0,3},
                    {2,2,5,5}});
            GameFrame gameFrame = new GameFrame(600, 450, mapModel,winFrame,loggedInUser);

            //gameFrame.setVisible(true);
            gameFrame.setVisible(false);
            this.setVisible(false);
            winFrame.setGameFrame(gameFrame);
            mod=new Model(300, 300 ,gameFrame);
            mod.setVisible(true);


        });







        game1.addActionListener(e -> {
            setProps(0);
            mapModel=new MapModel(new int[][]{{3,4,4,3},
                    {3,4,4,3},
                    {3,2,2,3},
                    {3,1,1,3},
                    {1,0,0,1}});
          //mapModel.setMatrix(i.get(0));
            GameFrame gameFrame = new GameFrame(600, 450, mapModel,winFrame,loggedInUser);

            gameFrame.setVisible(false);
            this.setVisible(false);
            winFrame.setGameFrame(gameFrame);
            mod=new Model(300, 300 ,gameFrame);
            mod.setVisible(true);
            //this.setSize(gameFrame.getGamePanel().getModel().getWidth() * gameFrame.getGamePanel().getGRID_SIZE()+ 4, gameFrame.getGamePanel().getModel().getHeight() *  gameFrame.getGamePanel().getGRID_SIZE() + 4);
            //gameFrame.setGamePanel(new GamePanel(gameFrame.getGamePanel().getModel()));
            //gameFrame.getGamePanel().initialGame();
            //gameFrame.getController().restartGame();
            //gameFrame.getGamePanel().requestFocus();
           /* ImageIcon icon = new ImageIcon("image/back0.jpg");
            JLabel label = new JLabel(icon);
            label.setBounds(6, 70, 250, 300);
            gameFrame.add(label);*/
        });

        load.addActionListener(e -> {
            int props;int props1;
            int[][] data;int[][]data1;
            int type;int type1;
            int time;int time1;
            int timeRemain;int timeRemain1;
            int water;int water1;
            int steps;int steps1;
            try {
                props=readIntFromFile(Path.of(String.format("save/%s/props.txt", loggedInUser.getUsername())));
                data = readIrregularArray(Path.of(String.format("save/%s/data.txt", loggedInUser.getUsername())));
                type=readIntFromFile(Path.of(String.format("save/%s/type.txt", loggedInUser.getUsername())));
                time=readIntFromFile(Path.of(String.format("save/%s/time.txt", loggedInUser.getUsername())));
                timeRemain=readIntFromFile(Path.of(String.format("save/%s/timeRemain.txt", loggedInUser.getUsername())));
                water=readIntFromFile(Path.of(String.format("save/%s/water.txt", loggedInUser.getUsername())));
                steps=readIntFromFile(Path.of(String.format("save/%s/steps.txt", loggedInUser.getUsername())));
            } catch (IOException ex) {
                throw new RuntimeException(ex);
            }
            try {
                props1=readIntFromFile(Path.of(String.format("backup/%s/props.txt", loggedInUser.getUsername())));
                data1 = readIrregularArray(Path.of(String.format("backup/%s/data.txt", loggedInUser.getUsername())));
                type1=readIntFromFile(Path.of(String.format("backup/%s/type.txt", loggedInUser.getUsername())));
                time1=readIntFromFile(Path.of(String.format("backup/%s/time.txt", loggedInUser.getUsername())));
                timeRemain1=readIntFromFile(Path.of(String.format("backup/%s/timeRemain.txt", loggedInUser.getUsername())));
                water1=readIntFromFile(Path.of(String.format("backup/%s/water.txt", loggedInUser.getUsername())));
                steps1=readIntFromFile(Path.of(String.format("backup/%s/steps.txt", loggedInUser.getUsername())));
            } catch (IOException ex) {
                throw new RuntimeException(ex);
            }
            String path=String.format("save/%s",loggedInUser.getUsername());
            File file=new File(path);
            file.mkdirs();
            //验证文件是否被修改，检测被更改的文件并更正
            if (props!=props1) {
                System.out.println("props已被修改");
                String[]props2={String.format("%d",props1)};
                try {
                    Files.write(Path.of(String.format("save/%s/props.txt", loggedInUser.getUsername())),List.of(props2));
                    props=readIntFromFile(Path.of(String.format("save/%s/props.txt", loggedInUser.getUsername())));
                } catch (IOException ex) {
                    throw new RuntimeException(ex);
                }
            }
            if (data!=data1) {
                System.out.println("data已被修改");
                List<String>gameData=new ArrayList<>();
                StringBuilder sb=new StringBuilder();
                for(int[]line:data1){
                    for(int value:line){
                        sb.append(value).append(" ");
                    }
                    gameData.add(sb.toString());
                    sb.setLength(0);//清空string builder
                }
                try {
                    Files.write(Path.of(String.format("save/%s/data.txt", loggedInUser.getUsername())),gameData);
                    data = readIrregularArray(Path.of(String.format("save/%s/data.txt", loggedInUser.getUsername())));
                } catch (IOException ex) {
                    throw new RuntimeException(ex);
                }
            }
            if (type!=type1) {
                System.out.println("type已被修改");
                String[]type2={String.format("%d",type1)};
                try {
                    Files.write(Path.of(String.format("save/%s/type.txt", loggedInUser.getUsername())),List.of(type2));
                    type=readIntFromFile(Path.of(String.format("save/%s/type.txt", loggedInUser.getUsername())));
                } catch (IOException ex) {
                    throw new RuntimeException(ex);
                }
            }
            if (steps!=steps1) {
                System.out.println("steps已被修改");
                String[]steps2={String.format("%d",steps1)};
                try {
                    Files.write(Path.of(String.format("save/%s/steps.txt", loggedInUser.getUsername())),List.of(steps2));
                    steps=readIntFromFile(Path.of(String.format("save/%s/steps.txt", loggedInUser.getUsername())));
                } catch (IOException ex) {
                    throw new RuntimeException(ex);
                }
            }
            if (time!=time1) {
                System.out.println("time已被修改");
                String[]time2={String.format("%d",time1)};
                try {
                    Files.write(Path.of(String.format("save/%s/time.txt", loggedInUser.getUsername())),List.of(time2));
                    time=readIntFromFile(Path.of(String.format("save/%s/time.txt", loggedInUser.getUsername())));
                } catch (IOException ex) {
                    throw new RuntimeException(ex);
                }
            }
            if (timeRemain!=timeRemain1) {
                System.out.println("timeRemain已被修改");
                String[]timeRemain2={String.format("%d",timeRemain1)};
                try {
                    Files.write(Path.of(String.format("save/%s/timeRemain.txt", loggedInUser.getUsername())),List.of(timeRemain2));
                    timeRemain=readIntFromFile(Path.of(String.format("save/%s/timeRemain.txt", loggedInUser.getUsername())));
                } catch (IOException ex) {
                    throw new RuntimeException(ex);
                }
            }
            if (water!=water1) {
                System.out.println("water已被修改");
                String[]water2={String.format("%d",water1)};
                try {
                    Files.write(Path.of(String.format("save/%s/water.txt", loggedInUser.getUsername())),List.of(water2));
                    water=readIntFromFile(Path.of(String.format("save/%s/water.txt", loggedInUser.getUsername())));
                } catch (IOException ex) {
                    throw new RuntimeException(ex);
                }
            }
            setProps(props);
            mapModel = new MapModel(data);
            GameFrame gameFrame = new GameFrame(600, 450, mapModel,winFrame,loggedInUser);
            gameFrame.setVisible(true);
            this.setVisible(false);
            gameFrame.setWaters(water);
            if (type==0){gameFrame.startRcord(time);}
            if (type == 1) {gameFrame.startCountdown(timeRemain);}
            gameFrame.setI(type);
            winFrame.setGameFrame(gameFrame);
        });
        ImageIcon icon = new ImageIcon("D:/JAVA/src (6)/src/image/sb.jpg");
        JLabel label = new JLabel(icon);
        label.setBounds(0, 0, 300, 600);
        this.add(label);

    }

    public int getProps() {
        return props;
    }

    public void setProps(int props) {
        this.props = props;
    }

    public void setWinFrame(WinFrame winFrame) {
        this.winFrame = winFrame;
    }
    public static int readIntFromFile(Path filePath) throws IOException, NumberFormatException {
        String content = Files.readString(filePath, StandardCharsets.UTF_8);
        String trimmed = content.trim();
        if (trimmed.isEmpty()) {
            throw new NumberFormatException("File content is empty or only whitespace");
        }
        return Integer.parseInt(trimmed);
    }
    public static int[][] readIrregularArray(Path filePath) throws IOException {
        List<String> lines = Files.readAllLines(filePath);

        // 处理每行数据
        List<int[]> rows = new ArrayList<>();
        int lineNumber = 1;

        for (String line : lines) {
            // 跳过空行
            if (line.trim().isEmpty()) continue;

            try {
                // 分割数字并转换为整数数组
                String[] tokens = line.trim().split("\\s+");
                int[] row = new int[tokens.length];

                for (int i = 0; i < tokens.length; i++) {
                    row[i] = Integer.parseInt(tokens[i]);
                }

                rows.add(row);
            } catch (NumberFormatException e) {
                throw new IOException("第 " + lineNumber + " 行包含无效数字: " + line);
            }

            lineNumber++;
        }

        return rows.toArray(new int[0][]);
    }
}

