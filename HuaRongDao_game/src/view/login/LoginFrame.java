package view.login;

import view.FrameUtil;
import view.game.GameFrame;
import view.game.StartFrame;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Objects;


public class LoginFrame extends JFrame {
    private JTextField username;
    private JTextField password;
    private JTextField captchaField;
    private JButton submitBtn;
    private JButton resetBtn;
    private JButton visitor;
    private GameFrame gameFrame;
    private JLabel captchaLabel;
    //开始游戏界面
    private StartFrame startFrame;
    private String currentCaptcha;


    public LoginFrame(int width, int height) {
        try {
            BufferedImage image0 = ImageIO.read(getClass().getResource("/image/title.jpg"));
            this.setIconImage(image0);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        // this.setTitle("Login Frame");
        this.setTitle("Klotski Puzzle");
        this.setLayout(null);
        this.setSize(width, height);
        JLabel userLabel = FrameUtil.createJLabel(this, new Point(100, 30), 70, 40, "USERNAME:");
        userLabel.setFont(new Font("Arial", Font.BOLD, 11));
        userLabel.setForeground(Color.black);
        JLabel passLabel = FrameUtil.createJLabel(this, new Point(100, 80), 70, 40, "PASSWORD:");
        passLabel.setFont(new Font("Arial", Font.BOLD, 11));
        passLabel.setForeground(Color.black);
        JLabel judgeLabel = FrameUtil.createJLabel(this, new Point(100, 130), 70, 40, "CAPTCHA:");
        judgeLabel.setFont(new Font("Arial", Font.BOLD, 11));
        judgeLabel.setForeground(Color.black);
        // 验证码图片区域
        JPanel captchaPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        captchaLabel = new JLabel();
        updateCaptcha();
        gbc.gridx = 0;
        gbc.gridy = 5;
        gbc.insets = new Insets(5, 5, 5, 5);

        // 设置验证码标签尺寸
        captchaLabel.setPreferredSize(new Dimension(100, 40)); // 匹配验证码图片尺寸

        //设置验证码面板位置和尺寸
        captchaPanel.setBounds(290, 80, 200, 90);
        captchaPanel.setOpaque(false); // 透明背景，避免遮挡背景图

        JButton refreshButton = new JButton("change");
        refreshButton.setPreferredSize(new Dimension(100, 25)); // 按钮尺寸优化
        refreshButton.addActionListener(e -> updateCaptcha());
        captchaPanel.add(refreshButton);
        captchaPanel.add(captchaLabel, gbc);

        // 将验证码面板添加到窗体
        add(captchaPanel);
        username = FrameUtil.createJTextField(this, new Point(170, 30), 120, 40);
        password = FrameUtil.createJTextField(this, new Point(170, 80), 120, 40);
        captchaField = FrameUtil.createJTextField(this, new Point(170, 130), 120, 40);

        submitBtn = FrameUtil.createButton(this, "Confirm", new Point(20, 190), 100, 40);
        resetBtn = FrameUtil.createButton(this, "Reset", new Point(180, 190), 100, 40);
        visitor = FrameUtil.createButton(this, "Visitor", new Point(340, 190), 100, 40);

        ImageIcon icon = new ImageIcon("image/login0.jpg");
        JLabel label = new JLabel(icon);
        label.setBounds(0, 0, 490, 280);
        this.add(label);

        JLabel loginFalse = FrameUtil.createJLabel(this, new Point(170, 170), 160, 15, "用户名或密码错误");
        JLabel loginTrue = FrameUtil.createJLabel(this, new Point(170, 170), 80, 15, "登录成功");
        JLabel registerFalse = FrameUtil.createJLabel(this, new Point(170, 170), 130, 15, "用户名已存在");
        JLabel registerTrue = FrameUtil.createJLabel(this, new Point(170, 170), 80, 15, "注册成功");
        JLabel captchaFalse = FrameUtil.createJLabel(this, new Point(170, 170), 100, 15, "验证码错误");
        loginFalse.setForeground(Color.red);
        loginTrue.setForeground(Color.red);
        registerFalse.setForeground(Color.red);
        registerTrue.setForeground(Color.red);
        captchaFalse.setForeground(Color.red);
        loginFalse.setVisible(false);
        loginTrue.setVisible(false);
        registerFalse.setVisible(false);
        registerTrue.setVisible(false);
        captchaFalse.setVisible(false);

        submitBtn.addActionListener(e -> {
            System.out.println("Username = " + username.getText());
            System.out.println("Password = " + password.getText());
            String inputCaptcha = captchaField.getText().toUpperCase();

            if (JsonDemo.checkLogin(username.getText(), password.getText()) && inputCaptcha.equals(currentCaptcha)) {
                User loggedInUser = new User(username.getText(), password.getText());
                loginFalse.setVisible(false);
                loginTrue.setVisible(true);
                if (this.startFrame != null) {
                    startFrame.setLoggedInuser(loggedInUser);
                    Timer timer = new Timer(1000, evt -> {
                        this.startFrame.setVisible(true);
                        this.setVisible(false);
                    });
                    timer.setRepeats(false);
                    timer.start();
                }
            } else if (JsonDemo.checkLogin(username.getText(), password.getText()) && !inputCaptcha.equals(currentCaptcha)) {
                loginFalse.setVisible(false);
                loginTrue.setVisible(false);
                captchaFalse.setVisible(true);
                updateCaptcha();
                Timer timer = new Timer(1000, evt -> {
                    captchaFalse.setVisible(false);
                });
                timer.setRepeats(false);
                timer.start();
            } else {
                loginFalse.setVisible(true);
                loginTrue.setVisible(false);
                updateCaptcha();
                Timer timer = new Timer(1000, evt -> {
                    loginFalse.setVisible(false);
                });
                timer.setRepeats(false);
                timer.start();
            }

           /*if (this.gameFrame != null) {
                this.gameFrame.setVisible(true);
                this.setVisible(false);
            }*/
        });

        //todo: check login info

        resetBtn.addActionListener(e -> {
            if (!JsonDemo.checkUsername(username.getText(), password.getText())) {
                registerFalse.setVisible(true);
                Timer timer = new Timer(1000, evt -> {
                    registerFalse.setVisible(false);
                });
                timer.setRepeats(false);
                timer.start();
            } else {
                registerTrue.setVisible(true);
                Timer timer = new Timer(1000, evt -> {
                    registerTrue.setVisible(false);
                });
                timer.setRepeats(false);
                timer.start();
                JsonDemo.registerUser(username.getText(), password.getText());
            }
        });

        visitor.addActionListener(e -> {
            startFrame.setLoggedInuser(null);
            this.startFrame.setVisible(true);
            this.setVisible(false);
        });

        this.setLocationRelativeTo(null);
        this.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
    }

    public void setGameFrame(GameFrame gameFrame) {
        this.gameFrame = gameFrame;
    }

    public void setStartFrame(StartFrame startFrame) {
        this.startFrame = startFrame;
    }

    public StartFrame getStartFrame() {
        return startFrame;
    }

    // 更新验证码
    private void updateCaptcha() {
        CaptchaGenerator.CaptchaResult result = CaptchaGenerator.generateCaptcha();
        currentCaptcha = result.getCode().toUpperCase();  // 统一转大写
        captchaLabel.setIcon(result.getImage());
    }
}
