package view.login;

import javax.swing.ImageIcon; // 关键导入
import javax.swing.*;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Random;

public class CaptchaGenerator {
    // 验证码字符集（排除易混淆字符）
    private static final String CHAR_SET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int WIDTH = 100;   // 图片宽度
    private static final int HEIGHT = 40;   // 图片高度
    private static final int LENGTH = 4;    // 验证码长度

    // 生成验证码图片和对应值
    public static CaptchaResult generateCaptcha() {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();

        // 设置背景色
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, WIDTH, HEIGHT);

        // 生成随机验证码
        StringBuilder captcha = new StringBuilder();
        Random random = new Random();
        for (int i = 0; i < LENGTH; i++) {
            char c = CHAR_SET.charAt(random.nextInt(CHAR_SET.length()));
            captcha.append(c);

            // 绘制字符（随机颜色和位置）
            g.setColor(new Color(random.nextInt(150), random.nextInt(150), random.nextInt(150)));
            g.setFont(new Font("Arial", Font.BOLD, 24 + random.nextInt(6)));
            g.drawString(String.valueOf(c), 20 * i + 10, 28 + random.nextInt(8));
        }

        // 添加干扰线
        for (int i = 0; i < 5; i++) {
            g.setColor(new Color(random.nextInt(220), random.nextInt(220), random.nextInt(220)));
            g.drawLine(random.nextInt(WIDTH), random.nextInt(HEIGHT),
                    random.nextInt(WIDTH), random.nextInt(HEIGHT));
        }

        g.dispose();

        // 转换为ImageIcon
        try (ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            ImageIO.write(image, "JPEG", bos);
            return new CaptchaResult(captcha.toString(), new ImageIcon(bos.toByteArray()));
        } catch (IOException e) {
            throw new RuntimeException("生成验证码失败", e);
        }
    }

    // 验证码结果封装类
    public static class CaptchaResult {
        private final String code;
        private final ImageIcon image;

        public CaptchaResult(String code, ImageIcon image) {
            this.code = code;
            this.image = image;
        }

        public String getCode() { return code; }
        public ImageIcon getImage() { return image; }
    }
}
