package view.game;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;

public class Model extends JFrame {
    private int width;
    private int height;
    private JButton normal;
    private JButton limit;
    private GameFrame gameFrame;
    private JLabel model;


    public Model(int width, int height,GameFrame gameFrame) {
        try {
            BufferedImage image0= ImageIO.read(getClass().getResource("/image/title.jpg"));
            this.setIconImage(image0);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        this.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        model=new JLabel("ModelSelect");
        model.setLocation(88,30);
        model.setFont(new Font("Arial",Font.BOLD,20));
        model.setForeground(Color.black);
        model.setSize(150, 30);
        this.add(model);
        this.setTitle("Klotski Puzzle");
        this.width = width;
        this.height = height;
        this.setSize(width, height);
        this.setLocationRelativeTo(null);
        this.setVisible(false);
        this.setLayout(null);
        this.gameFrame=gameFrame;
        normal = new JButton("Normal");
        limit = new JButton("TimeLimit");
        normal.setBounds(70, 120,150, 30);
        limit.setBounds(70, 200, 150, 30);
        normal.setFont(new Font("serif", Font.PLAIN, 20));
        limit.setFont(new Font("serif", Font.PLAIN, 20));
        this.add(normal);
        this.add(limit);
        normal.addActionListener(e -> {
            gameFrame.setVisible(true);
            this.setVisible(false);
            gameFrame.startRcord(0);
            gameFrame.setI(0);

        });
        limit.addActionListener(e -> {
            this.setVisible(false);
           // gameFrame.getGamePanel().setTimeLabel();
            gameFrame.startCountdown(150);
            gameFrame.setVisible(true);
            gameFrame.setI(1);
        });


        ImageIcon icon = new ImageIcon("D:/JAVA/src (6)/src/image/model.jpg");
        JLabel label = new JLabel(icon);
        label.setBounds(0, 0, 300, 300);
        this.add(label);
    }


}
