package view.game;

import controller.GameController;
import view.FrameUtil;
import view.login.LoginFrame;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;


public class WinFrame extends JFrame {
    private GameFrame gameFrame;
    private int width;
    private int height;
    private JButton restartBtn;
    private JButton ret;
    private JButton exit;
    private JButton select;
    private GameController gameController;
    private LoginFrame loginFrame;
    private JLabel stepLabel;
    private int step;
    private JLabel timeLabel;
    private LoseFrame loseFrame;

    public WinFrame(int width, int height) {
        try {
            BufferedImage image0= ImageIO.read(getClass().getResource("/image/title.jpg"));
            this.setIconImage(image0);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        this.setTitle("Klotski Puzzle");
        this.width = width;
        this.height = height;
        this.setSize(width, height);
        this.setLocationRelativeTo(null);
        this.setVisible(false);
        this.setLayout(null);
        this.stepLabel = FrameUtil.createJLabel(this, "Start", new Font("serif", Font.ITALIC, 35), new Point(100, 300), 180, 50);
        this.timeLabel = FrameUtil.createJLabel(this, "Time", new Font("serif", Font.ITALIC, 30), new Point(70, 250), 180, 50);
        timeLabel.setForeground(Color.yellow);
        stepLabel.setForeground(Color.yellow);
        restartBtn = new JButton("Restart");
        ret = new JButton("ReLogin");
        ret.setBounds(50, 450, 200, 30);
        restartBtn.setBounds(50, 350, 200, 30);
        ret.setFont(new Font("serif", Font.PLAIN, 20));
        restartBtn.setFont(new Font("serif", Font.PLAIN, 20));
        ret.setBackground(Color.white);
        restartBtn.setBackground(Color.white);
        restartBtn.setForeground(Color.red);
        ret.setForeground(Color.red);
        this.add(restartBtn);
        this.add(ret);

        exit = new JButton("Exit");
        select = new JButton("Select");
        exit.setBounds(50, 500, 200, 30);
        select.setBounds(50, 400, 200, 30);
        exit.setFont(new Font("serif", Font.PLAIN, 20));
       select.setFont(new Font("serif", Font.PLAIN, 20));
        exit.setBackground(Color.white);
       select.setBackground(Color.white);
        exit.setForeground(Color.red);
       select.setForeground(Color.red);
        this.add(exit);
        this.add(select);





        this.restartBtn.addActionListener(e -> {
            this.setVisible(false);
            this.gameFrame.setVisible(true);
            gameController.restartGame();
            // gamePanel.requestFocusInWindow();//enable key listener
        });

        this.ret.addActionListener(e -> {
            this.setVisible(false);
            this.loginFrame.setVisible(true);
            gameController.restartGame();

            // gamePanel.requestFocusInWindow();//enable key listener
        });


        this.exit.addActionListener(e -> {
            System.exit(0);
        });
        this.select.addActionListener(e -> {
           this.setVisible(false);
           this.loginFrame.getStartFrame().setVisible(true);
        });



      // gameFrame.getTimeLabel().setText(formatTime(a));
        this.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        ImageIcon icon = new ImageIcon("D:/JAVA/src (6)/src/image/win.jpg");
        JLabel label = new JLabel(icon);
        label.setBounds(0, 0, 300, 600);
        this.add(label);

    }



    public void setGameFrame(GameFrame gameFrame) {
        loseFrame.setGameFrame(gameFrame);
        this.gameFrame = gameFrame;
    }

    public GameFrame getGameFrame() {
        return gameFrame;
    }

    public void setGameController(GameController gameController) {
        loseFrame.setGameController(gameController);
        this.gameController = gameController;
    }

    public void setLoginFrame(LoginFrame loginFrame) {

        this.loginFrame = loginFrame;

    }

    public void setStep(int step) {
        this.step = step;
    }

    public JLabel getStepLabel() {
        return stepLabel;
    }

    public LoginFrame getLoginFrame() {
        return loginFrame;
    }


    public JLabel getTimeLabel() {
        return timeLabel;
    }

    public void setLoseFrame(LoseFrame loseFrame) {
        this.loseFrame = loseFrame;
    }

    public LoseFrame getLoseFrame() {
        return loseFrame;
    }

    public GameController getGameController() {
        return gameController;
    }
}