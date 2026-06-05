import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Scanner;

public class DatabaseManipulation implements DataManipulation {
    Scanner sc = new Scanner(System.in);
    private Connection con = null;
    private static String name;
    private static String phoneNumber;
    private static Long p_id;
    private checker checker;
    private ResultSet resultSet;

    private String host = "localhost";
    private String dbname = "cs307_pro1";
    private String user = "checker";
    private String pwd = "123456";
    private String port = "5432";



    @Override
    public void openDatasource() {
        try {
            Class.forName("org.postgresql.Driver");

        } catch (Exception e) {
            System.err.println("Cannot find the PostgreSQL driver. Check CLASSPATH.");
            System.exit(1);
        }

        try {
            String url = "jdbc:postgresql://" + host + ":" + port + "/" + dbname;
            con = DriverManager.getConnection(url, user, pwd);
            this.checker = new checker(con);
        } catch (SQLException e) {
            System.err.println("Database connection failed");
            System.err.println(e.getMessage());
            System.exit(1);
        }
    }
    @Override
    public void load(){
        while (true) {
            System.out.println("用户名：");
            name = sc.nextLine();
            if (name.equals("checker")) {
                System.out.println("密码：");
                String code = sc.nextLine();
                if (code.equals("123456")) {
                    break;
                }else {
                    System.out.println("你不是管理员");
                    name="";
                }
            } else {
                System.out.println("手机号:");
                phoneNumber = sc.nextLine();
                if (checker.checkPassenger(name, phoneNumber)) {
                    break;
                }else System.out.println("不存在此用户！");
            }
        }
    }

    @Override
    public void functionChoose(){
        while (true) {
            System.out.println("请选择功能(0退出登录):");
            System.out.println("1.生成机票(管理员)");
            System.out.println("2.查询机票");
            System.out.println("3.管理订单");
            String input = sc.nextLine();
            if (input.equals("0")) {
                return;
            }
            if (input.equals("1")) {
                if (name.equals("checker")) {
                    generate_tickets();
                }else System.out.println("你不是管理员，请重新选择");
            } else if (input.equals("2")) {
                search_ticket();
            } else if (input.equals("3")) {
                System.out.println("请选择:");
                System.out.println("1.购票");
                System.out.println("2.查询订单");
                System.out.println("3.删除订单");
                System.out.println("4.添加联系人");
                String in=sc.nextLine();
                int choose=-1;
                while (true) {
                    try {
                        choose = Integer.parseInt(in);
                        break;
                    } catch (Exception e) {
                        System.out.println("输入不是1,2,3,4!");
                    }
                }
                if (choose == 1) {
                    choose_bought();
                }else if (choose == 2) {
                    search_order();
                }else if (choose == 3) {
                    delete_order();
                }else if (choose == 4) {
                    add_contact();
                }else System.out.println("输入不是1,2,3,4!");
            } else System.out.println("输入非法字符，请重新选择");
        }
    }

    @Override
    public void search_ticket() {
        System.out.println("请输入:");
        boolean x = true;
        String dc = "";
        while (x) {
            System.out.println("departure city(0返回菜单):");
            dc = sc.nextLine();
            if (dc.equals("0")) {
                return;
            }
            if (!checker.check_c(dc)) {
                System.out.println("城市不存在");
            } else x = false;
        }
        x = true;
        String ac = "";
        while (x) {
            System.out.println("arrive city:");
            ac = sc.nextLine();
            if (!checker.check_c(ac)) {
                System.out.println("城市不存在");
            } else x = false;
        }
        LocalDate validDate = checker.parseAndValidate(sc);
        x = true;
        String al = "";
        while (x) {
            System.out.println("airline(可选，不选输入n):");
            al = sc.nextLine();
            if (al.equals("n")) {
                break;
            }
            if (!checker.check_airline(al)) {
                System.out.println("airline不存在");
            } else x = false;
        }
        LocalTime dTime = checker.checkTime(sc, "departure_time");
        LocalTime aTime = checker.checkTime(sc, "arrival_time");

        //正式开始查询
        //1.sql语句
        StringBuilder sql = new StringBuilder(
                "SELECT ti.ticket_id, al.airline_name, " +
                        "sc.city_name AS dep_city, ac.city_name AS arr_city, " +
                        "f.departure_time, f.arrival_time, " +
                        "ti.economy_price, ti.economy_remain, ti.business_price, ti.business_remain " +
                        "FROM ticket_inventory ti " +
                        "JOIN flight f ON ti.flight_id = f.flight_id " +
                        "JOIN airline al ON f.airline_id = al.airline_id " +
                        "JOIN airport sap ON f.source_airport_id = sap.airport_id " +
                        "JOIN city sc ON sap.city_id = sc.city_id " +
                        "JOIN airport aap ON f.destination_airport_id = aap.airport_id " +
                        "JOIN city ac ON aap.city_id = ac.city_id " +
                        "WHERE sc.city_name ILIKE ? " +
                        "AND ac.city_name ILIKE ? " +
                        "AND ti.flight_date = ? "
        );

        // 2. 用一个 List 收集动态参数，保证顺序不会乱
        java.util.List<Object> params = new java.util.ArrayList<>();
        params.add("%" + dc + "%"); // 参数 1: 出发城市
        params.add("%" + ac + "%"); // 参数 2: 到达城市
        params.add(validDate);      // 参数 3: 航班日期

        // 3. 根据用户的选填项，动态增加 SQL 条件和参数
        if (!al.equals("n")) {
            sql.append("AND al.airline_name ILIKE ? ");
            params.add("%" + al + "%");
        }
        if (dTime != null) {
            // 机票搜索通常是查找 "在某时间之后" 起飞的航班
            sql.append("AND f.departure_time >= ? ");
            params.add(dTime);
        }
        if (aTime != null) {
            // 机票搜索通常是查找 "在某时间之前" 降落的航班
            sql.append("AND f.arrival_time <= ? ");
            params.add(aTime);
        }

        // 可以加个排序，比如按经济舱价格升序排列 (符合项目文档 Task 3.2 要求)
        sql.append("ORDER BY ti.economy_price ASC");

        // 4. 执行查询
        try {
            PreparedStatement ps = con.prepareStatement(sql.toString());

            // 循环将 List 中的参数按顺序填入 ? 中
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
                // setObject 非常强大，它可以自动识别 String, LocalDate, LocalTime 并传给数据库
            }

            System.out.println("Executing Query...");
            ResultSet rs = ps.executeQuery();

            // 5. 打印表头
            System.out.println("------------------------------------------------------------------------------------------------------------------------------------");
            System.out.printf("%-9s | %-20s | %-15s -> %-15s | %-8s -> %-8s | %-9s %-8s | %-9s %-8s\n",
                    "Ticket ID", "Airline", "Dep. City", "Arr. City", "Dep.Time", "Arr.Time", "Eco Price", "(Remain)", "Bus Price", "(Remain)");
            System.out.println("------------------------------------------------------------------------------------------------------------------------------------");

            // 6. 遍历结果集打印数据
            boolean found = false;
            while (rs.next()) {
                found = true;

                // 把剩余票数拼成一个完整的字符串，例如 "(75)" 或 "(6)"
                String ecoRemainStr = "(" + rs.getInt("economy_remain") + ")";
                String busRemainStr = "(" + rs.getInt("business_remain") + ")";

                System.out.printf("%-9d | %-20s | %-15s -> %-15s | %-8s -> %-8s | %-9.2f %-8s | %-9.2f %-8s\n",
                        rs.getInt("ticket_id"),
                        rs.getString("airline_name"),
                        rs.getString("dep_city"),
                        rs.getString("arr_city"),
                        rs.getString("departure_time"),
                        rs.getString("arrival_time"),
                        rs.getDouble("economy_price"),
                        ecoRemainStr, // 这里统一按字符串输出，占8位 (-8s)
                        rs.getDouble("business_price"),
                        busRemainStr  // 统一按字符串输出，占8位 (-8s)
                );
            }

            if (!found) {
                System.out.println("⚠️ 抱歉，没有找到符合条件的航班。");
            }
            System.out.println("------------------------------------------------------------------------------------------------------------------------------------");

        } catch (SQLException e) {
            System.err.println("数据库查询出错！");
            e.printStackTrace();
        }
    }

    @Override
    public void order_ticket(String pName,String pPhoneNumber) {
            try {
                    boolean x=true;
                    String id="";
                    while (x) {
                        System.out.println("选择你需要的机票id(0返回):");
                         id = sc.nextLine();
                        if (id.equals("0")) {
                            return;
                        }
                        if (!checker.check_ticket(id)) {
                            System.out.println("机票不存在");
                        } else x = false;
                    }
                    String type="";
                    while (true) {
                        System.out.println("请选择机票类型(economy or business):");
                        type = sc.nextLine();
                        if (type.equals("economy")||type.equals("business")) {
                            break;
                        }else System.out.println("输入不符！");
                    }
                    type=type.toUpperCase();
                    long t_id=Long.parseLong(id);
                    LocalDate date=getFlightDateByTicketId(t_id);
                    String sql1 = "insert into ticket_order (passenger_id, ticket_id, cabin_class,order_status,order_created_at, travel_date) " +
                            "values (?,?,?,?,?,?);";
                    p_id=getPassengerId(pName, pPhoneNumber);
                    try (PreparedStatement ps = con.prepareStatement(sql1)) {
                        ps.setObject(1, p_id);
                        ps.setObject(2, t_id);
                        ps.setObject(3, type);
                        ps.setObject(4, "BOOKED");
                        LocalDateTime now = LocalDateTime.now().withNano(0);
                        ps.setObject(5, now);
                        ps.setObject(6, date);
                        ps.executeUpdate();
                    } catch (SQLException e) {
                        e.printStackTrace();
                    }
                    String sql2="";
                    if (type.equals("ECONOMY")) {
                        sql2="update ticket_inventory set economy_remain=economy_remain-1 " +
                                "where ticket_id=?;";
                    }else sql2="update ticket_inventory set business_remain=business_remain-1 " +
                            "where ticket_id=?;";
                    try (PreparedStatement ps = con.prepareStatement(sql2)) {
                        ps.setObject(1, t_id);
                        ps.executeUpdate();
                    } catch (SQLException e) {
                        e.printStackTrace();
                    }
                System.out.println("订票成功!");
            } catch (NumberFormatException e) {
                System.out.println("输入非法字符，请输入数字！");
            }
    }

    @Override
    public void choose_bought() {
        System.out.println("请选择:1.为自己购票2.为联系人购票");
        String choose=sc.nextLine();
        if (choose.equals("1")){
            order_ticket(name,phoneNumber);
        }else if (choose.equals("2")){
            String sql="select p.passenger_name,p.mobile_number " +
                    "from passenger_contact pc inner join  passenger p on pc.contact_id=p.passenger_id " +
                    "where pc.user_id=?";
            try (PreparedStatement ps=con.prepareStatement(sql)){
                long id=getPassengerId(name,phoneNumber);
                ps.setObject(1, id);
                ResultSet rs=ps.executeQuery();
                System.out.println("--------------------------------------------------");
                System.out.printf("%-15s | %-15s\n", "Contact Name", "Phone Number");
                System.out.println("--------------------------------------------------");
                boolean hasContact = false;
                while (rs.next()) {
                    hasContact = true;
                    System.out.printf("%-15s | %-15s\n",
                            rs.getString("passenger_name"),
                            rs.getString("mobile_number"));
                }
                System.out.println("--------------------------------------------------");
                if (!hasContact) {
                    System.out.println("⚠️ 您当前还没有添加任何联系人，请先去菜单添加！");
                    return;
                }
                System.out.println("请输入您要为其购票的【联系人姓名】 (输入 0 返回):");
                String cName = sc.nextLine().trim();
                if (cName.equals("0")) return;

                System.out.println("请输入该联系人的【手机号】:");
                String cPhone = sc.nextLine().trim();
                long targetId = getPassengerId(cName, cPhone);
                if (targetId != -1) {
                    System.out.println("正在为联系人 [" + cName + "] 购票...");
                    order_ticket(cName, cPhone);
                } else {
                    System.out.println("❌ 输入的联系人信息有误，请核对后再试！");
                }
            }catch (SQLException e){
                e.printStackTrace();
            }
        }else System.out.println("请输入1或2!");
    }

    @Override
    public void search_order() {
        String sql1 = "select * from ticket_order where passenger_id=?;";
        p_id=getPassengerId(name,phoneNumber);
        try (PreparedStatement ps = con.prepareStatement(sql1)) {
            ps.setObject(1, p_id);
            ResultSet rs = ps.executeQuery();
            System.out.println("--------------------------------------------------------------------------------------------------");
            System.out.printf("%-10s | %-10s | %-12s | %-12s | %-20s | %-15s\n",
                    "Order ID", "Ticket ID", "Cabin Class", "Status", "Order Time", "Travel Date");
            System.out.println("--------------------------------------------------------------------------------------------------");

            boolean found = false;

            // 遍历结果集并打印每一行
            while (rs.next()) {
                found = true;
                // 数据库里的 timestamp 默认会带 .000000，我们把它拿出来变成 LocalDateTime 去掉纳秒
                java.sql.Timestamp ts = rs.getTimestamp("order_created_at");
                String cleanOrderTime = "";
                if (ts != null) {
                    // withNano(0) 去掉小数，replace("T", " ") 把日期和时间中间的字母 T 换成空格
                    cleanOrderTime = ts.toLocalDateTime().withNano(0).toString().replace("T", " ");
                }

                // 使用 printf 填坑对齐
                System.out.printf("%-10d | %-10d | %-12s | %-12s | %-20s | %-15s\n",
                        rs.getLong("order_id"),
                        rs.getLong("ticket_id"),
                        rs.getString("cabin_class"),
                        rs.getString("order_status"),
                        cleanOrderTime,          // 使用我们清洗过的干净时间
                        rs.getString("travel_date")
                );
            }

            // 如果查了一圈发现 found 还是 false，说明没有订单
            if (!found) {
                System.out.println(" 您当前还没有任何订单记录。");
            }
            System.out.println("--------------------------------------------------------------------------------------------------");

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void generate_tickets() {
        System.out.println("====== 生成特定航班机票 (管理员) ======");

        System.out.println("请设置起始日期：");
        LocalDate startDate = checker.parseAndValidate(sc);

        System.out.println("请设置结束日期：");
        LocalDate endDate = checker.parseAndValidate(sc);

        if (startDate.isAfter(endDate)) {
            System.out.println("❌ 起始日期不能晚于结束日期！操作取消。");
            return;
        }

        // ================= 新增：手动输入并校验航班 ID =================
        long targetFlightId = -1;
        while (true) {
            System.out.println("请输入需要生成机票的【航班 ID】(输入 0 返回菜单):");
            String fIdInput = sc.nextLine().trim();
            if (fIdInput.equals("0")) {
                System.out.println("返回菜单...");
                return;
            }
            try {
                targetFlightId = Long.parseLong(fIdInput);

                // 去数据库校验该航班是否存在
                String checkFlightSql = "SELECT 1 FROM flight WHERE flight_id = ?";
                try (PreparedStatement checkPs = con.prepareStatement(checkFlightSql)) {
                    checkPs.setLong(1, targetFlightId);
                    ResultSet rs = checkPs.executeQuery();
                    if (!rs.next()) {
                        System.out.println("❌ 该航班 ID 不存在，请核对后重新输入！");
                        continue; // 没查到，让用户重新输
                    } else {
                        break; // 查到了，跳出输入航班的循环
                    }
                }
            } catch (NumberFormatException e) {
                System.out.println("❌ 无效的航班 ID，请输入纯数字！");
            } catch (SQLException e) {
                System.err.println("❌ 查询航班信息时发生数据库错误！");
                e.printStackTrace();
                return;
            }
        }

        // ================= 获取价格和余量 =================
        double ecoPrice = 0.0;
        int ecoRemain = 0;
        double busPrice = 0.0;
        int busRemain = 0;

        while (true) {
            try {
                System.out.println("请输入【经济舱】价格:");
                ecoPrice = Double.parseDouble(sc.nextLine().trim());
                System.out.println("请输入【经济舱】初始余量 (座位数):");
                ecoRemain = Integer.parseInt(sc.nextLine().trim());

                System.out.println("请输入【商务舱】价格:");
                busPrice = Double.parseDouble(sc.nextLine().trim());
                System.out.println("请输入【商务舱】初始余量 (座位数):");
                busRemain = Integer.parseInt(sc.nextLine().trim());
                break;
            } catch (NumberFormatException e) {
                System.out.println("❌ 输入格式错误！价格请填数字（可带小数），余量请填整数。请重新输入！");
            }
        }

        // ================= 修改：加入航班 ID 的精准定位 =================
        // 注意看 WHERE 条件，多了一个 f.flight_id = ?，确保只为刚刚输入的那个航班加票
        // 修改后的代码：
        String insertSql =
                "INSERT INTO ticket_inventory (flight_id, flight_date, economy_price, economy_remain, business_price, business_remain) " +
                        "SELECT f.flight_id, ?, ?, ?, ?, ? " +
                        "FROM flight f " +
                        "WHERE f.flight_id = ? " +
                        "AND NOT EXISTS (" +
                        "    SELECT 1 FROM ticket_inventory ti " +
                        "    WHERE ti.flight_id = f.flight_id AND ti.flight_date = ?" +
                        ")";

        try {
            con.setAutoCommit(false);

            try (PreparedStatement ps = con.prepareStatement(insertSql)) {
                int totalGenerated = 0;

                for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
                    ps.setObject(1, date);             // 第1个 ?: 生成日期
                    ps.setObject(2, ecoPrice);         // 第2个 ?: 经济舱价格
                    ps.setObject(3, ecoRemain);        // 第3个 ?: 经济舱余量
                    ps.setObject(4, busPrice);         // 第4个 ?: 商务舱价格
                    ps.setObject(5, busRemain);        // 第5个 ?: 商务舱余量
                    ps.setObject(6, targetFlightId);   // 第6个 ?: targetFlightId 限定目标航班
                    ps.setObject(7, date);             // 第7个 ?: 用于防重复检查的日期

                    int rows = ps.executeUpdate();
                    totalGenerated += rows;
                }

                con.commit();
                System.out.println("✅ 机票生成完毕！");
                if (totalGenerated == 0) {
                    System.out.println("⚠️ 未生成任何机票（可能是该时间段的机票都已经生成过了）。");
                } else {
                    System.out.println("为航班 [" + targetFlightId + "] 在 " + startDate + " 到 " + endDate + " 期间，共成功生成了 " + totalGenerated + " 张机票。");
                }

            } catch (SQLException e) {
                con.rollback();
                System.err.println("❌ 生成机票失败，数据库已安全回滚！");
                e.printStackTrace();
            } finally {
                con.setAutoCommit(true);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void delete_order() {
        while (true) {
            System.out.println("请输入你想取消的订单号 (输入 0 返回):");
            String inputLine = sc.nextLine().trim();
            if (inputLine.isEmpty()) continue;
            // 输入 0 退出循环，返回上一级
            if (inputLine.equals("0")) {
                System.out.println("返回菜单...");
                break;
            }
            long orderId;
            try {
                orderId = Long.parseLong(inputLine);
            } catch (NumberFormatException e) {
                System.out.println("无效的订单号，请输入纯数字！");
                continue; // 输错了不退出，让他重新输
            }

            // 定义变量，准备接收查出来的机票信息
            long ticketId = -1;
            String cabinClass = "";

            String querySql = "SELECT ticket_id, cabin_class FROM ticket_order WHERE order_id = ? AND order_status != 'CANCELLED'";
            try (PreparedStatement ps = con.prepareStatement(querySql)) {
                ps.setLong(1, orderId);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    // 如果查到了，把机票 ID 和舱位记下来
                    ticketId = rs.getLong("ticket_id");
                    cabinClass = rs.getString("cabin_class");
                }
            } catch (SQLException e) {
                System.err.println("查询订单信息时出错！");
                e.printStackTrace();
                continue;
            }

            if (ticketId == -1) {
                System.out.println("⚠️ 找不到对应的订单，或者该订单已被取消。");
                continue;
            }

            try {
                String cancelSql = "UPDATE ticket_order SET order_status = 'CANCELLED' WHERE order_id = ?";
                try (PreparedStatement ps2 = con.prepareStatement(cancelSql)) {
                    ps2.setLong(1, orderId);
                    ps2.executeUpdate();
                }
                String updateInvSql;
                if ("ECONOMY".equalsIgnoreCase(cabinClass)) {
                    updateInvSql = "UPDATE ticket_inventory SET economy_remain = economy_remain + 1 WHERE ticket_id = ?";
                } else {
                    updateInvSql = "UPDATE ticket_inventory SET business_remain = business_remain + 1 WHERE ticket_id = ?";
                }

                try (PreparedStatement ps3 = con.prepareStatement(updateInvSql)) {
                    ps3.setLong(1, ticketId);
                    ps3.executeUpdate();
                }
                System.out.println("订单 " + orderId + " 取消成功！");

            } catch (SQLException e) {
                System.err.println("取消订单时发生数据库错误！");
                e.printStackTrace();
            }
        }
    }

    @Override
    public void add_contact() {
        String c_name = "";
        String c_phoneNumber = "";
        long c_id = -1;
        while (true) {
            System.out.println("联系人姓名(0返回):");
            c_name = sc.nextLine();
            if (c_name.equals("0")) return;
            System.out.println("联系人电话:");
            c_phoneNumber = sc.nextLine();
            c_id = getPassengerId(c_name, c_phoneNumber);
            if (c_id == -1) {
                System.out.println("无法查询到此人");
                continue;
            }
            String sql1 = "insert into passenger_contact(user_id,contact_id) " +
                    "values (?,?);";
            p_id=getPassengerId(name,phoneNumber);
            try (PreparedStatement ps = con.prepareStatement(sql1)) {
                ps.setObject(1,p_id);
                ps.setObject(2,c_id);
                ps.executeUpdate();
                System.out.println("添加成功！");
                break;
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public void closeDatasource() {
        if (con != null) {
            try {
                con.close();
                con = null;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public long getPassengerId(String name, String phone) {
        // SQL 语句：精确匹配姓名和手机号，只查出 passenger_id
        String sql = "SELECT passenger_id FROM passenger WHERE passenger_name = ? AND mobile_number = ?";

        // 这里的 con 是你的数据库连接对象
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            // 将传入的名字和电话安全地填入 SQL 语句的问号中
            ps.setString(1, name);
            ps.setString(2, phone);

            ResultSet rs = ps.executeQuery();

            // 如果能查到结果，拿出第一行的 passenger_id
            if (rs.next()) {
                return rs.getLong("passenger_id");
            }
        } catch (SQLException e) {
            System.err.println("查询乘客信息时发生数据库错误！");
            e.printStackTrace();
        }

        // 如果 try 里面没有 return，说明没查到，返回 -1 作为失败标识
        return -1;
    }

    public LocalDate getFlightDateByTicketId(long ticketId) {
        // SQL 语句：根据 ticket_id 查询 flight_date
        String sql = "SELECT flight_date FROM ticket_inventory WHERE ticket_id = ?";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, ticketId);
            ResultSet rs = ps.executeQuery();

            // 如果查到了数据
            if (rs.next()) {
                // 将数据库中的 DATE 转换为 Java 的 LocalDate
                // getObject(columnName, Class<T> type) 是 JDBC 4.2+ 的推荐做法，能直接转成 LocalDate
                return rs.getObject("flight_date", LocalDate.class);
            }
        } catch (SQLException e) {
            System.err.println("查询机票日期时发生数据库错误！");
            e.printStackTrace();
        }

        // 如果没查到，返回 null
        return null;
    }
}


