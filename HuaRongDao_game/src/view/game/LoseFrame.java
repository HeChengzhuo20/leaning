package view.game;

import controller.GameController;
import view.FrameUtil;
import view.login.LoginFrame;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;


public class LoseFrame extends JFrame {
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
    private WinFrame winFrame;
    private JLabel timeout;

    public LoseFrame(int width, int height) {
        try {
            BufferedImage image0= ImageIO.read(getClass().getResource("/image/title.jpg"));
            this.setIconImage(image0);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        timeout=new JLabel();
        timeout=new JLabel("Time's up");
        timeout.setLocation(88,200);
        timeout.setFont(new Font("Arial",Font.BOLD,30));
        timeout.setForeground(Color.black);
        timeout.setSize(150, 30);
        this.add(timeout);




        this.setTitle("Klotski Puzzle");
        this.width = width;
        this.height = height;
        this.setSize(width, height);
        this.setLocationRelativeTo(null);
        this.setVisible(false);
        this.setLayout(null);
        this.stepLabel = FrameUtil.createJLabel(this, "Start", new Font("serif", Font.ITALIC, 35), new Point(100, 300), 180, 50);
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
            winFrame.getGameController().restartGame();
            // gamePanel.requestFocusInWindow();//enable key listener
        });

        this.ret.addActionListener(e -> {
            this.setVisible(false);
            this.loginFrame.setVisible(true);
          winFrame.getGameController().restartGame();

            // gamePanel.requestFocusInWindow();//enable key listener
        });


        this.exit.addActionListener(e -> {
            System.exit(0);
        });
        this.select.addActionListener(e -> {
            this.setVisible(false);
            this.loginFrame.getStartFrame().setVisible(true);
        });

        ImageIcon icon = new ImageIcon("D:/JAVA/src (6)/src/image/lose.jpg");
        JLabel label = new JLabel(icon);
        label.setBounds(0, 0, 300, 600);
        this.add(label);

    }



    public void setGameFrame(GameFrame gameFrame) {
        this.gameFrame = gameFrame;
    }

    public GameFrame getGameFrame() {
        return gameFrame;
    }

    public void setGameController(GameController gameController) {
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

    public WinFrame getWinFrame() {
        return winFrame;
    }

    public void setWinFrame(WinFrame winFrame) {
        this.winFrame = winFrame;
    }
}