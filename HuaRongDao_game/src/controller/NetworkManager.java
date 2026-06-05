package controller;

import java.io.*;
import java.net.*;
import java.util.ArrayList;
import java.util.List;

public class NetworkManager {
    private static ServerSocket serverSocket;
    private static List<Socket> clients = new ArrayList<>();

    // 服务器模式初始化
    public static void startServer(int port) throws IOException {
        serverSocket = new ServerSocket(port);
        new Thread(() -> {
            while (true) {
                try {
                    Socket client = serverSocket.accept();
                    clients.add(client);
                } catch (IOException e) { e.printStackTrace(); }
            }
        }).start();
    }

    // 客户端模式连接
    public static Socket connectToServer(String ip, int port) throws IOException {
        return new Socket(ip, port);
    }

    // 广播游戏状态
    public static void broadcastState(int[][] matrix) {
        new Thread(() -> {
            try {
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                ObjectOutputStream oos = new ObjectOutputStream(baos);
                oos.writeObject(matrix);
                byte[] data = baos.toByteArray();

                for (Socket client : clients) {
                    if (!client.isClosed()) {
                        client.getOutputStream().write(data);
                        client.getOutputStream().flush();
                    }
                }
            } catch (IOException e) { e.printStackTrace(); }
        }).start();
    }

    // 接收状态更新
    public static int[][] receiveState(Socket socket) {
        try {
            ObjectInputStream ois = new ObjectInputStream(socket.getInputStream());
            return (int[][]) ois.readObject();
        } catch (Exception e) { return null; }
    }
}