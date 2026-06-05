package view.game;

import controller.GameController;
import controller.NetworkManager;
import model.Direction;
import model.MapModel;
import view.FrameUtil;
import view.login.User;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.Socket;
import java.util.List;

public class GameFrame extends JFrame {
    private  User user;
    private  JButton disconnectBtn;
    private Timer timer;

    private  int remainingSeconds;
    private int seconds=0;
    private JLabel timeLabel;
    //用来判断是否是限时来决定时间的显示
    private int i;

    private GameController controller;
    private JButton restartBtn;
    private JButton loadBtn;

    private JLabel stepLabel;
    private GamePanel gamePanel;
    private WinFrame winFrame;
    private JButton up;
    private JButton down;
    private JButton left;
    private JButton right;
    private JButton solveBtn;
    private JButton pauseBtn;
    private JButton saveBtn;
    private int ais=0;
    private int pause=0;
    private int waters=2;

    //联机
    private JButton watchBtn;
    private boolean isSpectatorMode = false;
    private Socket spectatorSocket;



    public GameFrame(int width, int height, MapModel mapModel , WinFrame winFrame, User user) {
        this.user=user;
        this.winFrame = winFrame;
        this.setTitle("Klotski Puzzle");
        try {
            BufferedImage image0= ImageIO.read(getClass().getResource("/image/title.jpg"));
            this.setIconImage(image0);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        this.setLayout(null);
        this.setSize(width, height);
        gamePanel = new GamePanel(mapModel);

        gamePanel.setLocation(30, height / 2 - gamePanel.getHeight() / 2);

        gamePanel.setLocation(30, height / 2 - gamePanel.getHeight() / 2);
        this.add(gamePanel);

        this.controller = new GameController(gamePanel, mapModel,winFrame);
        winFrame.setGameController(controller);

        this.restartBtn = FrameUtil.createButton(this, "Restart", new Point(gamePanel.getWidth() + 80, 120), 80, 50);
        this.loadBtn = FrameUtil.createButton(this, "Load", new Point(gamePanel.getWidth() + 80, 210), 80, 50);
        this.saveBtn = FrameUtil.createButton(this, "Save", new Point(gamePanel.getWidth() + 80, 300), 80, 50);
        this.stepLabel = FrameUtil.createJLabel(this, "Start", new Font("serif", Font.ITALIC, 22), new Point(gamePanel.getWidth() + 80, 70), 180, 50);
        gamePanel.setStepLabel(stepLabel);
        this.timeLabel=FrameUtil.createJLabel(this, "Time", new Font("serif", Font.ITALIC, 22), new Point(gamePanel.getWidth() + 80, 50), 180, 50);
        timeLabel.setForeground(Color.red);
        if (user==null) {
            saveBtn.setVisible(false);
        }else saveBtn.setVisible(true);

        //gamePanel.setTimeLabel(timeLabel);



        this.loadBtn.addActionListener(e -> {
            String string = JOptionPane.showInputDialog(this, "Input path:");
            System.out.println(string);
            gamePanel.requestFocusInWindow();//enable key listener

            });
        this.saveBtn.addActionListener(e -> {
            controller.savegame(user);
            gamePanel.requestFocusInWindow();//enable key listener
        });
        Timer timer = new Timer(60000, evt -> {
            controller.savegame(user);
            gamePanel.requestFocusInWindow();
        });
        timer.setRepeats(true);
        timer.start();

        //AI
        this.pauseBtn=FrameUtil.createButton(this, "Pause", new Point(gamePanel.getWidth() + 80, 270), 80, 50);
        this.pauseBtn.addActionListener(e -> {
            pause=0;solveBtn.setVisible(true);pauseBtn.setVisible(false);
            ais=0;
            gamePanel.requestFocusInWindow();
        });pauseBtn.setVisible(false);

        this.solveBtn = FrameUtil.createButton(this, "AISolve", new Point(gamePanel.getWidth() + 80, 270), 80, 50); //
        this.solveBtn.addActionListener(e -> {
        if (winFrame.getGameController().getView().getSelectedBox()!=null) {  winFrame.getGameController().getView().getSelectedBox().setSelected(false);}

            pause=1;
                if(ais==0){ais=1;controller.autoSolve();}
               /* solveBtn.setVisible(false);
                pauseBtn.setVisible(true);*/
            gamePanel.requestFocusInWindow();

           /* List<int[][]> solution = controller.autoSolve();
            if (solution != null) {
                new Thread(() -> {
                    for (int[][] state : solution) {
                        SwingUtilities.invokeLater(() -> {
                            mapModel.setMatrix(state);
                            gamePanel.removeAll();
                            gamePanel.getBoxes().clear();
                            gamePanel.setSelectedBox(null);
                            gamePanel.initialGame();
                            gamePanel.repaint();
                        });
                        try {
                            Thread.sleep(500); // 每一步暂停500ms
                        } catch (InterruptedException ex) {
                            ex.printStackTrace();
                        }
                    }
                }).start();
            } else {
                JOptionPane.showMessageDialog(this, "No solution found!");
            }*/
        });


        this.restartBtn.addActionListener(e -> {
           if(pause==1){
               JOptionPane.showMessageDialog(null, "Please pause AI solve first!");
           }else {
            controller.restartGame();

            gamePanel.requestFocusInWindow();}}
            //enable key listener
        );

        // initialGame(gamePanel, mapModel);


        this.up=FrameUtil.createButton(this,"UP", new Point(gamePanel.getWidth() + 250, 100), 80, 50);
        this.down=FrameUtil.createButton(this,"DOWN", new Point(gamePanel.getWidth() + 250, 200), 80, 50);
        this.left=FrameUtil.createButton(this,"LEFT", new Point(gamePanel.getWidth() + 200, 150), 80, 50);
        this.right=FrameUtil.createButton(this,"RIGHT", new Point(gamePanel.getWidth() + 300, 150), 80, 50);
        this.up.addActionListener(e -> {
           gamePanel.doMoveUp();
            gamePanel.requestFocusInWindow();
        });
        this.down.addActionListener(e -> {
            gamePanel.doMoveDown();
            gamePanel.requestFocusInWindow();
        });
        this.left.addActionListener(e -> {
            gamePanel.doMoveLeft();
            gamePanel.requestFocusInWindow();
        });
        this.right.addActionListener(e -> {
            gamePanel.doMoveRight();
            gamePanel.requestFocusInWindow();
        });
        //菜单栏
        JMenuBar menuBar = new JMenuBar();
        this.setJMenuBar(menuBar);
        JMenu set=new JMenu("Set");
        menuBar.add(set);
        JMenu help=new JMenu("Help");
        menuBar.add(help);
        JMenuItem revoke=new JMenuItem("Revoke");
        help.add(revoke);
        JMenu props=new JMenu("Props");
        menuBar.add(props);
        JMenuItem water=new JMenuItem("Water");
        props.add(water);



        water.addActionListener(e -> {
            if(winFrame.getLoginFrame().getStartFrame().getProps()==0){
                JOptionPane.showMessageDialog(null, "Only for props and obstacles model!");
            }else{
if (gamePanel.getSelectedBox()!=null) {
                int b=gamePanel.getSelectedBox().getCol();
               int a=gamePanel.getSelectedBox().getRow();
               if (mapModel.getId(a,b)==5){if(waters>0){
                   mapModel.getMatrix()[a][b]=0;
                   waters--;
                   gamePanel.removeAll();
                   gamePanel.getBoxes().clear();
                   gamePanel.setSelectedBox(null);
                   gamePanel.initialGame();
                   gamePanel.repaint();
                   JOptionPane.showMessageDialog(null, String.format("only %d bucket of water left!",waters));
               }
               else { JOptionPane.showMessageDialog(null, "no water left!"); }}else{JOptionPane.showMessageDialog(null, "Water can only be used on fire !");}
            }else{JOptionPane.showMessageDialog(null, "Water can only be used on fire !");}
            }
        });
        revoke.addActionListener(e -> {
            int a=gamePanel.getSteps();
            if (a>0){
            int [][]b=controller.revoke(a);
            for(int i=0;i<b.length;i++){
                for(int j=0;j<b[i].length;j++){
                    mapModel.getMatrix()[i][j]=b[i][j];
                }}

          //  mapModel.setMatrix(controller.revoke(a));
            gamePanel.removeAll();
            gamePanel.getBoxes().clear();
            gamePanel.setSelectedBox(null);
            gamePanel.initialGame();
            gamePanel.repaint();
            gamePanel.setSteps(a-1);
            gamePanel.getStepLabel().setText(String.format("Step: %d", a-1));}else{
                JOptionPane.showMessageDialog(null, "No previous step available!");
            }

        });
        JMenuItem Music=new JMenuItem("Music");
        set.add(Music);
        JMenuItem reLogin=new JMenuItem("Relogin");
        reLogin.addActionListener(e -> {
            this.setVisible(false);
            winFrame.getLoginFrame().setVisible(true);
        });
        set.add(reLogin);

        JMenuItem choice=new JMenuItem("SelectLevel");
        choice.addActionListener(e -> {
            this.setVisible(false);
            winFrame.getLoginFrame().getStartFrame().setVisible(true);
        });
        set.add(choice);
        JMenuItem exit=new JMenuItem("Exit");
        exit.addActionListener(e -> {
            System.exit(0);
        });
        set.add(exit);




        //联机功能
        this.watchBtn = FrameUtil.createButton(this, "观战", new Point(400, 350), 80, 50);
        watchBtn.addActionListener(e -> enterSpectatorMode());
        this.add(watchBtn);


        // 禁用观战模式下的操作控件
        disableControlsIfSpectator();

        this.disconnectBtn = FrameUtil.createButton(this, "断开观战", new Point(400, 300), 100, 50);
        disconnectBtn.addActionListener(e -> {
            if (spectatorSocket != null) {
                try {
                    spectatorSocket.close();
                    isSpectatorMode = false;
                    disableControlsIfSpectator();
                    disconnectBtn.setVisible(false);
                    JOptionPane.showMessageDialog(this, "已断开观战！");// 恢复控件
                } catch (IOException ex) { ex.printStackTrace(); }
            }
        });
        disconnectBtn.setVisible(false); // 初始隐藏


// 添加观战按钮


        //背景图片
        /*ImageIcon icon = new ImageIcon("image/back0.jpg");
        JLabel label = new JLabel(icon);
        label.setBounds(6, 70, 250, 300);
        this.add(label);*/
        ImageIcon icon0 = new ImageIcon("D:/JAVA/src (6)/src/image/login.jpg");
        JLabel label0 = new JLabel(icon0);
        label0.setBounds(0, 0, 600, 450);
        this.add(label0);













            //todo: add other button here
        this.setLocationRelativeTo(null);
        this.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
    }



    //联机功能
    private void enterSpectatorMode() {
        String ip = JOptionPane.showInputDialog(
                this,
                "输入主机IP地址（例如 192.168.1.100）:",
                "127.0.0.1" // 默认本地IP
        );
        if (ip == null || ip.trim().isEmpty()) return;
        new Thread(() -> {
            try {
                // 连接主机IP（示例用本地IP，实际需替换为主机IP）
                spectatorSocket = NetworkManager.connectToServer(ip, 8888);
                isSpectatorMode = true;
                disableControlsIfSpectator();
                disconnectBtn.setVisible(true);
                // 持续接收状态
                while (isSpectatorMode && !spectatorSocket.isClosed()) {
                    int[][] newState = NetworkManager.receiveState(spectatorSocket);
                    if (newState != null) {
                        SwingUtilities.invokeLater(() -> {
                            gamePanel.getModel().setMatrix(newState);
                            controller.getView().removeAll();
                            controller.getView().getBoxes().clear();
                            controller.getView().setSelectedBox(null);
                            controller.getView().initialGame();
                            controller.getView().repaint(); // 重绘界面
                        });
                    }
                    Thread.sleep(50); // 控制刷新频率
                }
            } catch (Exception ex) {  JOptionPane.showMessageDialog(this, "连接失败，请检查IP和网络！"); }
        }).start();
    }

    private void disableControlsIfSpectator() {
        boolean enable = !isSpectatorMode;
        up.setEnabled(enable);
        down.setEnabled(enable);
        left.setEnabled(enable);
        right.setEnabled(enable);
        restartBtn.setEnabled(enable);
        solveBtn.setEnabled(enable);
    }







//加载图片
  /*  public void initialGame(GamePanel gamePanel, MapModel mapModel) {
        gamePanel.setSteps(0);
        //copy a map
        int[][] map = new int[mapModel.getHeight()][mapModel.getWidth()];
        for (int i = 0; i < map.length; i++) {
            for (int j = 0; j < map[0].length; j++) {
                map[i][j] =mapModel.getId(i, j);
            }
        } for (int i = 0; i < map.length; i++) {
            for (int j = 0; j < map[0].length; j++) {
                if (map[i][j] == 0) {
                    ImageIcon icon = new ImageIcon("image/0.jpg");
                    JLabel label = new JLabel(icon);
                    label.setBounds(j * 50 + 30, i * 50 + 100, 50, 50);
                    this.add(label);
                }
                //  BoxComponent box = null;
                if (map[i][j] == 1) {
                    ImageIcon icon = new ImageIcon("image/bing.jpg");

                    JLabel label = new JLabel(icon);
                    label.setBounds(50*j+25, i*50+100, 50, 50);
                    this.add(label);
                    map[i][j] = -1;
                } else if (map[i][j] == 2) {
                    ImageIcon icon = new ImageIcon("image/guan.jpg");
                    JLabel label = new JLabel(icon);
                    label.setBounds((j)*50+25, (i)*50+100, 100, 50);
                    this.add(label);
                    map[i][j] = -1;
                    map[i][j + 1] = -1;
                } else if (map[i][j] == 3) {
                    ImageIcon icon = new ImageIcon("image/zhao.jpg");
                    JLabel label = new JLabel(icon);
                    label.setBounds(j*50+25, i*50+100, 50, 100);
                    this.add(label);
                    map[i][j] = -1;
                    map[i + 1][j] = -1;
                } else if (map[i][j] == 4) {
                    ImageIcon icon = new ImageIcon("image/cao.jpg");
                JLabel label = new JLabel(icon);
                label.setBounds(j*50+25, i*50+100, 100, 100);
                this.add(label);
                map[i][j] = -1;map[i][j+1]=-1;
                map[i + 1][j] = -1;map[i + 1][j+1]=-1;}


               /*if (box != null) {
                    box.setLocation(j * GRID_SIZE + 2, i * GRID_SIZE + 2);
                    boxes.add(box);
                    this.add(box);
                }*/
          /*  }
        }
        this.repaint();}*/

    public GameController getController() {
        return controller;
    }


    public GamePanel getGamePanel() {
        return gamePanel;
    }

    public WinFrame getWinFrame() {
        return winFrame;
    }

    public void setController(GameController controller) {
        this.controller = controller;
    }

    public void setGamePanel(GamePanel gamePanel) {
        this.gamePanel = gamePanel;
    }

    public JButton getRestartBtn() {
        return restartBtn;
    }

    public JButton getLoadBtn() {
        return loadBtn;
    }

    public JLabel getStepLabel() {
        return stepLabel;
    }
    public void startCountdown(int timeRemain){
        remainingSeconds = timeRemain;
        timer=new Timer(1000,new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                remainingSeconds--;
                timeLabel.setText(formatTime(remainingSeconds));
                if (remainingSeconds == 0) {
                    timer.stop();winFrame.getLoseFrame().setVisible(true);
                   winFrame.getLoseFrame().getStepLabel().setText(String.format("Step: %d",getController().getView().getSteps()));
                    winFrame.getGameFrame().setVisible(false);
                }
            }
        });
        timer.start();
    }

    public void startRcord(int startTime){
        seconds=startTime;
        timer=new Timer(1000,new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                seconds++;
                timeLabel.setText(formatTime(seconds));
                if (seconds == 0) {
                    timer.stop();
                }
            }
        });
        timer.start();
    }









    private String formatTime(int seconds) {
        int minutes = seconds / 60;
        int sec=seconds % 60;
        return String.format("%02d:%02d", minutes, sec);

    }

    public int getRemainingSeconds() {
        return remainingSeconds;
    }

    public JLabel getTimeLabel() {
        return timeLabel;
    }

    public void setI(int i) {
        this.i = i;
    }

    public int getI() {
        return i;
    }

    public int getSeconds() {
        return seconds;
    }

    public void setRemainingSeconds(int remainingSeconds) {
        this.remainingSeconds = remainingSeconds;
    }

    public void setSeconds(int seconds) {
        this.seconds = seconds;
    }

    /*  public void setTimeLabel() {
        this.timeLabel = new JLabel();
        this.timeLabel.setFont(new Font("Times New Roman", Font.PLAIN, 20));
        this.timeLabel.setHorizontalAlignment(SwingConstants.CENTER);
        this.add(timeLabel);
    }*/

    public Timer getTimer() {
        return timer;
    }

    public int getAis() {
        return ais;
    }

    public void setAis(int ais) {
        this.ais = ais;
    }

    public int getPause() {
        return pause;
    }

    public void setPause(int pause) {
        this.pause = pause;
    }

    public JButton getPauseBtn() {
        return pauseBtn;
    }

    public JButton getSolveBtn() {
        return solveBtn;
    }

    public void setWaters(int waters) {
        this.waters = waters;
    }

    public int getWaters() {
        return waters;
    }
}
