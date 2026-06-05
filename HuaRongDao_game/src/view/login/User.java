package view.login;

public class User {
    private String username;
    private String password;

    // 必须有无参构造方法（Jackson 需要）
    public User() {}


    public User(String username, String password) {
        this.username = username;
        this.password = password;
    }

    // Getter 和 Setter（Jackson 依赖它们读写数据）
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
