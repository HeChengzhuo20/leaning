package view.login;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class JsonDemo {
    private static final String FILE_NAME = "users.json";

    public static void main(String[] args) {
        // 注册用户示例
        registerUser("admin", "admin123");

        // 检查登录示例
        boolean isValid = checkLogin("admin", "admin123");
        System.out.println("登录结果: " + isValid);
    }

    // 注册用户（追加到 JSON 文件）
    public static void registerUser(String username, String password) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            mapper.enable(SerializationFeature.INDENT_OUTPUT);
            List<User> users;

            // 如果文件存在，先读取现有用户
            File file = new File(FILE_NAME);
            if (file.exists()) {
                users = new ArrayList<>(Arrays.asList(mapper.readValue(file, User[].class)));
            } else {
                users = new ArrayList<>();
            }

            // 添加新用户并写回文件
           users.add(new User(username, password));
            mapper.writeValue(file, users);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    public static boolean checkUsername(String username, String password) {
        boolean a=true;
        try {
            ObjectMapper mapper = new ObjectMapper();
            List<User> users;

            // 如果文件存在，先读取现有用户
            File file = new File(FILE_NAME);
            if (file.exists()) {
                users = new ArrayList<>(Arrays.asList(mapper.readValue(file, User[].class)));
            } else {
                users = new ArrayList<>();
            }

            //判断是否用户已存在
            for (int i = 0; i < users.size(); i++) {
                if (users.get(i).getUsername().equals(username)) {
                    a=false;
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
        return a;
    }

    // 检查登录
    public static boolean checkLogin(String username, String password) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            File file = new File(FILE_NAME);

            if (!file.exists()) return false;

            // 读取所有用户
            List<User> users = Arrays.asList(mapper.readValue(file, User[].class));

            // 遍历检查
            for (User user : users) {
                if (user.getUsername().equals(username) && user.getPassword().equals(password)) {
                    return true;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

}
