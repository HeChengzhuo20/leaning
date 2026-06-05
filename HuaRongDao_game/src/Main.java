
import controller.NetworkManager;
import model.MapModel;
import view.game.GameFrame;
import view.game.LoseFrame;
import view.game.StartFrame;
import view.game.WinFrame;
import view.login.LoginFrame;

import javax.swing.*;
import java.io.IOException;

public class Main {
    public static void main(String[] args) {
        new Thread(() -> {
            try {
                NetworkManager.startServer(8888); // 使用8888端口
            } catch (IOException e) { e.printStackTrace(); }
        }).start();
        SwingUtilities.invokeLater(() -> {
            LoginFrame loginFrame = new LoginFrame(490, 280);
            loginFrame.setVisible(true);
          /*  MapModel mapModel = new MapModel(new int[][]{
                    {1, 2, 2, 1},
                    {1, 3, 2, 2},
                    {1, 3, 4, 4},
                    {0, 0, 4, 4}
            });*/
            WinFrame win = new WinFrame(300, 600);
            win.setVisible(false);
            win.setLoginFrame(loginFrame);
            // GameFrame gameFrame = new GameFrame(600, 450, mapModel,win);
            // gameFrame.setVisible(false);
            StartFrame startFrame = new StartFrame(300, 600);
            startFrame.setVisible(false);
            startFrame.setWinFrame(win);
            //startFrame.setGameFrame(gameFrame);
            LoseFrame loseFrame = new LoseFrame(300, 600);
            loseFrame.setVisible(false);
            loseFrame.setLoginFrame(loginFrame);
            win.setLoseFrame(loseFrame);    
            loseFrame.setLoginFrame(loginFrame);
            loseFrame.setWinFrame(win);
            // win.setGameFrame(gameFrame);
            //loginFrame.setGameFrame(gameFrame);
            loginFrame.setStartFrame(startFrame);

        });
    }
}


