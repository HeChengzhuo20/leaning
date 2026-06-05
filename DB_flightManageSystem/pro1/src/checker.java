import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

public class checker {
    // 内部持有一个数据库连接，由 DatabaseManipulation 传进来
    private Connection con;

    // 构造函数
    public checker(Connection con) {
        this.con = con;
    }

    // 1. 检查城市是否存在
    public boolean check_c(String city) {
        String sql = "SELECT 1 FROM city WHERE city_name ILIKE ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, "%" + city + "%");
            ResultSet rs = ps.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    // 2. 检查航空公司是否存在
    public boolean check_airline(String airline) {
        String sql = "SELECT 1 FROM airline WHERE airline_name ILIKE ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, "%" + airline + "%");
            ResultSet rs = ps.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    // 3. 检查机票是否存在
    public boolean check_ticket(String idStr) {
        long t_id;
        try {
            t_id = Long.parseLong(idStr);
        } catch (NumberFormatException e) {
            return false; // 输入字母等非法字符，直接返回 false
        }

        String sql = "SELECT 1 FROM ticket_inventory WHERE ticket_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, t_id);
            ResultSet rs = ps.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    // 4. 解析并校验日期
    public LocalDate parseAndValidate(Scanner sc) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy.MM.dd");
        LocalDate date = null;
        while (true) {
            System.out.println("date:(format)yyyy.MM.dd:");
            String inputDate = sc.nextLine();
            try {
                date = LocalDate.parse(inputDate, formatter);
                LocalDate minDate = LocalDate.parse("2025.01.01", formatter);
                LocalDate maxDate = LocalDate.parse("2027.01.01", formatter);
                if (date.isBefore(minDate) || date.isAfter(maxDate)) {
                    System.err.println("❌ 日期超出范围！");
                    continue;
                }
                break;
            } catch (DateTimeParseException e) {
                System.err.println("❌ 日期格式错误！请严格使用 yyyy.MM.dd 格式");
            }
        }
        return date;
    }

    // 5. 解析并校验时间
    public LocalTime checkTime(Scanner sc, String promptName) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm:ss");
        LocalTime time = null;
        while (true) {
            System.out.println(promptName + "(可选，不选输入n):(format)HH:mm:ss");
            String inputTime = sc.nextLine();
            if (inputTime.equals("n")) {
                break;
            }
            try {
                time = LocalTime.parse(inputTime, formatter);
                break;
            } catch (DateTimeParseException e) {
                System.err.println("❌ 时间格式错误！请严格使用 HH:mm:ss 格式");
            }
        }
        return time;
    }

    //检查是否有此用户
    public boolean checkPassenger(String name, String phone) {
        // 使用 SELECT 1 进行存在性检测，精确匹配姓名和手机号
        String sql = "SELECT 1 FROM passenger WHERE passenger_name = ? AND mobile_number = ?";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            // 将传入的名字和电话安全地填入 SQL 语句
            ps.setString(1, name);
            ps.setString(2, phone);

            ResultSet rs = ps.executeQuery();

            // 如果 rs.next() 为 true，说明数据库里至少有一条匹配的记录
            return rs.next();

        } catch (SQLException e) {
            System.err.println("无此用户！");
            e.printStackTrace();
        }

        return false;
    }
}