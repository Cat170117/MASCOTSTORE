import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class AppTests {
    interface Body { void run() throws Exception; }

    private static int passed = 0, failed = 0;
    private static final List<String> failures = new ArrayList<>();

    static void test(String name, Body body) {
        try {
            body.run();
            passed++;
            System.out.println("  [DAT]      " + name);
        } catch (Throwable t) {
            failed++;
            failures.add(name + " -> " + t);
            System.out.println("  [KHONG DAT] " + name + "\n             " + t);
        }
    }

    static void check(boolean cond, String msg) { if (!cond) throw new AssertionError(msg); }

    static void eq(Object expected, Object actual, String msg) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(msg + ": mong doi <" + expected + "> nhung nhan duoc <" + actual + ">");
        }
    }

    static void near(double expected, double actual, String msg) {
        if (Math.abs(expected - actual) > 0.001) {
            throw new AssertionError(msg + ": mong doi " + expected + " nhung nhan duoc " + actual);
        }
    }

    static <T extends Throwable> T throwsA(Class<T> type, Body body) {
        try {
            body.run();
        } catch (Throwable t) {
            if (type.isInstance(t)) return type.cast(t);
            throw new AssertionError("Mong doi " + type.getSimpleName() + " nhung nhan duoc " + t);
        }
        throw new AssertionError("Mong doi " + type.getSimpleName() + " nhung khong co ngoai le nao");
    }

    public static void main(String[] args) {
        System.out.println("=== KIEM THU DON VI (khong can MySQL) ===");
        unitTests();

        String db = System.getProperty("mascot.db", "");
        if (db.endsWith("_test")) {
            System.out.println("\n=== KIEM THU TICH HOP tren database '" + db + "' ===");
            if (databaseReachable()) {
                integrationTests();
            } else {
                System.out.println("  [BO QUA]   Khong ket noi duoc MySQL (kiem tra dich vu MySQL, mat khau trong DatabaseHelper, file jar).");
            }
        } else {
            System.out.println("\n[BO QUA] Kiem thu tich hop: chay lai voi -Dmascot.db=mascot_test de kiem thu voi MySQL.");
        }

        System.out.println("\n=== KET QUA: " + passed + " dat, " + failed + " khong dat ===");
        for (String f : failures) System.out.println("  - " + f);
        System.exit(failed == 0 ? 0 : 1);
    }

    private static boolean databaseReachable() {
        try (Connection c = DatabaseHelper.getServerConnection()) {
            return c != null;
        } catch (SQLException e) {
            System.out.println("  Loi ket noi: " + e.getMessage());
            return false;
        }
    }

    private static Mascot mascot(int id, String name, double rent, double sell, int qty) {
        Mascot m = new Mascot();
        m.id = id; m.name = name; m.type = "Mascot hơi";
        m.rentPrice = rent; m.sellPrice = sell; m.quantity = qty;
        return m;
    }

    static void unitTests() {
        test("PasswordUtil: băm rồi kiểm tra đúng mật khẩu", () -> {
            String h = PasswordUtil.hash("matkhau123");
            check(PasswordUtil.verify("matkhau123", h), "mật khẩu đúng phải được chấp nhận");
        });
        test("PasswordUtil: sai mật khẩu bị từ chối", () -> {
            check(!PasswordUtil.verify("sai", PasswordUtil.hash("matkhau123")), "mật khẩu sai phải bị từ chối");
        });
        test("PasswordUtil: cùng mật khẩu băm hai lần cho kết quả khác nhau (salt)", () -> {
            check(!PasswordUtil.hash("abc123").equals(PasswordUtil.hash("abc123")), "hai lần băm phải khác nhau");
        });
        test("PasswordUtil: chuỗi lưu hỏng không gây lỗi, chỉ trả false", () -> {
            check(!PasswordUtil.verify("x", null), "null");
            check(!PasswordUtil.verify("x", "khong-co-dau-hai-cham"), "thiếu dấu :");
            check(!PasswordUtil.verify("x", "a:b:c"), "quá nhiều phần");
            check(!PasswordUtil.verify("x", "!!!:!!!"), "Base64 hỏng");
        });
        test("PasswordUtil: chuẩn hóa câu trả lời bảo mật (khoảng trắng, hoa thường)", () -> {
            eq("mèo mun", PasswordUtil.normalizeAnswer("  Mèo   MUN "), "chuẩn hóa");
            eq("", PasswordUtil.normalizeAnswer(null), "null");
        });
        test("PasswordUtil: mật khẩu ngẫu nhiên đúng độ dài, ký tự hợp lệ, không trùng nhau", () -> {
            String a = PasswordUtil.randomPassword(10), b = PasswordUtil.randomPassword(10);
            check(a.matches("[A-Za-z0-9]{10}"), "định dạng: " + a);
            check(!a.equals(b), "hai mật khẩu ngẫu nhiên không được trùng");
        });

        test("Validator: số điện thoại hợp lệ (nhiều cách viết)", () -> {
            for (String p : new String[]{"0901234567", "090 123 4567", "090.123.4567", "090-123-4567", "+84901234567", "09012345678"})
                check(Validator.phoneError(p) == null, "phải hợp lệ: " + p);
        });
        test("Validator: số điện thoại không hợp lệ", () -> {
            for (String p : new String[]{"12345", "0901234", "abc", "", null, "1901234567", "090123456789012"})
                check(Validator.phoneError(p) != null, "phải bị từ chối: " + p);
        });
        test("Validator: địa chỉ", () -> {
            check(Validator.addressError("12 Lê Lợi, Q1") == null, "địa chỉ bình thường");
            check(Validator.addressError("abc") != null, "quá ngắn");
            check(Validator.addressError("     ") != null, "chỉ có khoảng trắng");
            check(Validator.addressError(null) != null, "null");
            check(Validator.addressError(new String(new char[256]).replace('\0', 'a')) != null, "quá dài (256)");
            check(Validator.addressError(new String(new char[255]).replace('\0', 'a')) == null, "đúng 255 ký tự");
        });
        test("Validator: tên tài khoản và mật khẩu", () -> {
            check(Validator.usernameError("abc") == null, "3 ký tự hợp lệ");
            check(Validator.usernameError("ab") != null, "2 ký tự");
            check(Validator.usernameError("a b c") != null, "có khoảng trắng");
            check(Validator.usernameError(null) != null, "null");
            check(Validator.passwordError("123456") == null, "6 ký tự hợp lệ");
            check(Validator.passwordError("12345") != null, "5 ký tự");
            check(Validator.passwordError(null) != null, "null");
            check(Validator.securityAnswerError("mèo") == null, "câu trả lời hợp lệ");
            check(Validator.securityAnswerError(" a ") != null, "câu trả lời quá ngắn");
        });

        test("CartItem: mua = giá bán x số lượng", () -> {
            near(300000, new CartItem(mascot(1, "A", 50000, 150000, 9), false, 2, 0).lineTotal(), "mua 2 con");
        });
        test("CartItem: thuê = giá thuê x số lượng x số ngày", () -> {
            near(300000, new CartItem(mascot(1, "A", 50000, 150000, 9), true, 2, 3).lineTotal(), "thuê 2 con 3 ngày");
        });
        test("CartItem: tổng giỏ gồm cả dòng thuê và dòng mua của nhiều mascot", () -> {
            List<CartItem> cart = new ArrayList<>();
            cart.add(new CartItem(mascot(1, "A", 50000, 150000, 9), true, 2, 3));
            cart.add(new CartItem(mascot(2, "B", 80000, 200000, 9), false, 1, 0));
            near(500000, CartItem.total(cart), "tổng giỏ");
            near(0, CartItem.total(new ArrayList<CartItem>()), "giỏ trống");
        });
        test("CartItem: dữ liệu sai bị từ chối", () -> {
            Mascot m = mascot(1, "A", 1, 1, 1);
            throwsA(IllegalArgumentException.class, () -> new CartItem(m, false, 0, 0));
            throwsA(IllegalArgumentException.class, () -> new CartItem(m, true, 1, 0));
            throwsA(IllegalArgumentException.class, () -> new CartItem(null, false, 1, 0));
        });

        test("OutOfStockException: mang mã mascot, số lượng yêu cầu và thông báo", () -> {
            OutOfStockException e = new OutOfStockException(7, 3);
            eq(7, e.getMascotId(), "mã mascot");
            eq(3, e.getRequestedQuantity(), "số lượng");
            check(e.getMessage().contains("7") && e.getMessage().contains("3"), "thông báo chứa mã và số lượng");
        });
        test("Ui.money: định dạng tiền có đơn vị", () -> {
            String s = Ui.money(1500000);
            check(s.endsWith(" đ") && s.contains("500"), "định dạng: " + s);
        });
    }

    private static void exec(String sql) throws SQLException {
        try (Connection c = DatabaseHelper.getConnection(); Statement st = c.createStatement()) {
            st.executeUpdate(sql);
        }
    }

    private static int count(String sql) throws SQLException {
        try (Connection c = DatabaseHelper.getConnection(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private static void resetData() throws SQLException {
        check(DatabaseHelper.dbName().endsWith("_test"), "chỉ được xóa dữ liệu trên database *_test");
        exec("DELETE FROM OrderItems");
        exec("DELETE FROM Orders");
        exec("DELETE FROM Mascots");
        exec("DELETE FROM Users");
    }

    private static Mascot addMascot(String name, double rent, double sell, int qty) throws SQLException {
        Mascot m = mascot(0, name, rent, sell, qty);
        MascotDAO.insert(m);
        for (Mascot x : MascotDAO.search(name, null)) if (x.name.equals(name)) return x;
        throw new AssertionError("không tìm thấy mascot vừa thêm: " + name);
    }

    private static int stock(int mascotId) throws SQLException {
        return count("SELECT quantity FROM Mascots WHERE id = " + mascotId);
    }

    private static User newCustomer(String username) throws SQLException {
        check(UserDAO.register(username, "matkhau1", "Khách " + username, "Tên con vật nuôi đầu tiên của bạn?", "Mèo Mun"), "đăng ký");
        return UserDAO.login(username, "matkhau1");
    }

    static void integrationTests() {
        try {
            Schema.ensure();
            resetData();
        } catch (Exception e) {
            failed++;
            failures.add("Chuẩn bị database kiểm thử -> " + e);
            System.out.println("  [KHONG DAT] Chuan bi database kiem thu: " + e);
            return;
        }

        test("Schema: tạo đủ các bảng Users, Mascots, Orders, OrderItems", () -> {
            for (String t : new String[]{"Users", "Mascots", "Orders", "OrderItems"}) count("SELECT COUNT(*) FROM " + t);
        });
        test("Tài khoản: tự tạo admin mặc định và đăng nhập được", () -> {
            check(UserDAO.ensureDefaultManager(), "lần đầu phải tạo admin");
            check(!UserDAO.ensureDefaultManager(), "lần hai không tạo lại");
            User u = UserDAO.login("admin", "admin123");
            check(u != null && u.isManager(), "admin đăng nhập được với quyền quản lý");
            check(UserDAO.login("admin", "saimatkhau") == null, "sai mật khẩu bị từ chối");
            check(UserDAO.login("khong_co", "x") == null, "tài khoản không tồn tại");
        });
        test("Tài khoản: đăng ký trùng tên bị từ chối", () -> {
            check(UserDAO.register("trung_ten", "matkhau1", "A"), "lần đầu");
            check(!UserDAO.register("trung_ten", "matkhau2", "B"), "lần hai phải trả về false");
        });

        test("Đổi mật khẩu: sai mật khẩu cũ bị từ chối, đúng thì đổi được", () -> {
            User u = newCustomer("doi_mk");
            check(!UserDAO.changePassword(u.id, "saimatkhau", "moi123456"), "sai mật khẩu cũ");
            check(UserDAO.login("doi_mk", "matkhau1") != null, "mật khẩu cũ vẫn dùng được sau lần đổi hỏng");
            check(UserDAO.changePassword(u.id, "matkhau1", "moi123456"), "đổi đúng");
            check(UserDAO.login("doi_mk", "moi123456") != null, "đăng nhập bằng mật khẩu mới");
            check(UserDAO.login("doi_mk", "matkhau1") == null, "mật khẩu cũ không còn dùng được");
        });

        test("Quên mật khẩu: lấy được câu hỏi; tài khoản lạ hoặc chưa có câu hỏi thì null", () -> {
            newCustomer("quen_mk");
            eq("Tên con vật nuôi đầu tiên của bạn?", UserDAO.getSecurityQuestion("quen_mk"), "câu hỏi");
            check(UserDAO.getSecurityQuestion("khong_ton_tai") == null, "tài khoản không tồn tại");
            check(UserDAO.getSecurityQuestion("admin") == null, "admin chưa đặt câu hỏi");
        });
        test("Quên mật khẩu: sai câu trả lời bị từ chối, đúng (không phân biệt hoa thường) thì đặt lại được", () -> {
            check(!UserDAO.resetPasswordWithAnswer("quen_mk", "chó", "moi123456"), "sai câu trả lời");
            check(UserDAO.login("quen_mk", "matkhau1") != null, "mật khẩu không đổi khi trả lời sai");
            check(UserDAO.resetPasswordWithAnswer("quen_mk", "  mÈo   mun ", "moi123456"), "đúng câu trả lời");
            check(UserDAO.login("quen_mk", "moi123456") != null, "đăng nhập bằng mật khẩu mới");
        });
        test("Quên mật khẩu: tài khoản chưa có câu hỏi không thể đặt lại bằng câu trả lời", () -> {
            check(!UserDAO.resetPasswordWithAnswer("admin", "bất kỳ", "moi123456"), "admin chưa có câu hỏi");
        });
        test("Quản lý đặt lại mật khẩu cho khách; công cụ ResetPassword theo tên tài khoản", () -> {
            User u = newCustomer("khach_ql");
            check(UserDAO.resetPassword(u.id, "tam1234567"), "quản lý đặt lại");
            check(UserDAO.login("khach_ql", "tam1234567") != null, "đăng nhập bằng mật khẩu tạm");
            check(UserDAO.resetPasswordByUsername("khach_ql", "tam7654321"), "theo tên tài khoản");
            check(!UserDAO.resetPasswordByUsername("khong_ton_tai", "tam7654321"), "tài khoản không tồn tại");
        });
        test("Quản lý: danh sách tài khoản khách có cột câu hỏi bảo mật", () -> {
            boolean found = false;
            for (Object[] r : UserDAO.listCustomerAccounts()) {
                if ("quen_mk".equals(r[1])) { found = true; eq("Có", r[3], "đã có câu hỏi"); }
                if ("trung_ten".equals(r[1])) eq("Chưa", r[3], "chưa có câu hỏi");
            }
            check(found, "phải thấy tài khoản quen_mk");
        });

        test("Mascot: thêm, tìm, sửa, xóa", () -> {
            Mascot m = addMascot("Gấu thử nghiệm", 10000, 50000, 5);
            check(MascotDAO.search("thử nghiệm", "Mascot hơi").size() == 1, "tìm theo tên và loại");
            check(MascotDAO.search("thử nghiệm", "Robot").isEmpty(), "lọc loại khác");
            m.quantity = 8;
            MascotDAO.update(m);
            eq(8, stock(m.id), "số lượng sau khi sửa");
            MascotDAO.delete(m.id);
            check(MascotDAO.search("thử nghiệm", null).isEmpty(), "đã xóa");
        });

        User buyer = null;
        try { buyer = newCustomer("nguoi_mua"); } catch (Exception e) { throw new RuntimeException(e); }
        final User customer = buyer;

        test("Đơn nhiều mascot: thuê + mua trong một đơn, trừ kho đúng, tổng tiền đúng", () -> {
            Mascot a = addMascot("Đơn_A", 50000, 150000, 10);
            Mascot b = addMascot("Đơn_B", 80000, 200000, 5);
            List<CartItem> cart = new ArrayList<>();
            cart.add(new CartItem(a, true, 2, 3));
            cart.add(new CartItem(b, false, 1, 0));
            int orderId = OrderDAO.placeOrder(customer.id, "12 Lê Lợi, Quận 1", "0901234567", cart);
            eq(8, stock(a.id), "kho A sau khi thuê 2");
            eq(4, stock(b.id), "kho B sau khi mua 1");
            eq(1, count("SELECT COUNT(*) FROM Orders WHERE id = " + orderId), "một dòng trong Orders");
            eq(2, count("SELECT COUNT(*) FROM OrderItems WHERE order_id = " + orderId), "hai dòng trong OrderItems");
            near(500000, count("SELECT total_price FROM Orders WHERE id = " + orderId), "tổng tiền đơn");
            eq(1, count("SELECT COUNT(*) FROM OrderItems WHERE order_id = " + orderId + " AND item_type='RENT' AND status='ACTIVE' AND due_date IS NOT NULL"), "dòng thuê");
            eq(1, count("SELECT COUNT(*) FROM OrderItems WHERE order_id = " + orderId + " AND item_type='BUY' AND status='COMPLETED' AND due_date IS NULL"), "dòng mua");

            List<Object[]> rows = OrderDAO.listOrders(customer.id);
            eq(2, rows.size(), "listOrders trả về mỗi mascot một dòng");
            eq(orderId, rows.get(0)[0], "hai dòng cùng mã đơn");
            eq(orderId, rows.get(1)[0], "hai dòng cùng mã đơn");
            eq(OrderDAO.COLUMNS.length, rows.get(0).length, "số cột khớp COLUMNS");
        });
        test("Đơn nhiều mascot: dòng thứ hai hết hàng thì cả đơn bị hủy, kho dòng đầu không đổi (rollback)", () -> {
            Mascot ok = addMascot("Rollback_OK", 1000, 5000, 5);
            Mascot low = addMascot("Rollback_Low", 1000, 5000, 1);
            int ordersBefore = count("SELECT COUNT(*) FROM Orders");
            List<CartItem> cart = new ArrayList<>();
            cart.add(new CartItem(ok, false, 2, 0));
            cart.add(new CartItem(low, false, 3, 0));
            OutOfStockException ex = throwsA(OutOfStockException.class, () -> OrderDAO.placeOrder(customer.id, "Địa chỉ đầy đủ", "0901234567", cart));
            eq(low.id, ex.getMascotId(), "mascot gây hết hàng");
            eq(5, stock(ok.id), "kho dòng đầu phải được hoàn tác");
            eq(1, stock(low.id), "kho dòng hết hàng không đổi");
            eq(ordersBefore, count("SELECT COUNT(*) FROM Orders"), "không có đơn mới");
        });
        test("Đơn nhiều mascot: hai dòng cùng một mascot cộng lại vượt kho thì bị từ chối", () -> {
            Mascot m = addMascot("Trùng_dòng", 1000, 5000, 3);
            List<CartItem> cart = new ArrayList<>();
            cart.add(new CartItem(m, false, 2, 0));
            cart.add(new CartItem(m, true, 2, 1));
            throwsA(OutOfStockException.class, () -> OrderDAO.placeOrder(customer.id, "Địa chỉ đầy đủ", "0901234567", cart));
            eq(3, stock(m.id), "kho không đổi");
        });
        test("Đơn hàng: giỏ trống bị từ chối", () -> {
            throwsA(IllegalArgumentException.class, () -> OrderDAO.placeOrder(customer.id, "Địa chỉ đầy đủ", "0901234567", new ArrayList<CartItem>()));
        });
        test("Đơn hàng: giá tính theo giá hiện tại trong CSDL, không theo giá cũ của giỏ", () -> {
            Mascot m = addMascot("Đổi_giá", 1000, 10000, 5);
            CartItem it = new CartItem(m, false, 1, 0);
            m.sellPrice = 20000;
            MascotDAO.update(m);
            int orderId = OrderDAO.placeOrder(customer.id, "Địa chỉ đầy đủ", "0901234567", java.util.Collections.singletonList(it));
            near(20000, count("SELECT total_price FROM Orders WHERE id = " + orderId), "phải lấy giá mới 20.000");
        });

        test("Trả hàng: cộng lại kho; trả lần hai và trả dòng mua đều bị từ chối", () -> {
            Mascot m = addMascot("Trả_hàng", 1000, 5000, 4);
            List<CartItem> cart = new ArrayList<>();
            cart.add(new CartItem(m, true, 3, 2));
            cart.add(new CartItem(m, false, 1, 0));
            int orderId = OrderDAO.placeOrder(customer.id, "Địa chỉ đầy đủ", "0901234567", cart);
            eq(0, stock(m.id), "kho sau khi đặt hết");
            int rentItem = count("SELECT id FROM OrderItems WHERE order_id = " + orderId + " AND item_type='RENT'");
            int buyItem = count("SELECT id FROM OrderItems WHERE order_id = " + orderId + " AND item_type='BUY'");
            check(OrderDAO.markReturned(rentItem) == null, "trả lần 1 thành công");
            eq(3, stock(m.id), "kho được cộng lại đúng 3");
            check(OrderDAO.markReturned(rentItem) != null, "trả lần 2 phải bị từ chối");
            eq(3, stock(m.id), "kho không cộng thêm lần 2");
            check(OrderDAO.markReturned(buyItem) != null, "dòng mua không có trả hàng");
            check(OrderDAO.markReturned(-1) != null, "dòng không tồn tại");
        });

        test("Xóa mascot: dòng đơn hàng vẫn còn, giữ tên mascot", () -> {
            Mascot m = addMascot("Sẽ_bị_xóa", 1000, 5000, 2);
            int orderId = OrderDAO.placeOrder(customer.id, "Địa chỉ đầy đủ", "0901234567",
                    java.util.Collections.singletonList(new CartItem(m, false, 1, 0)));
            MascotDAO.delete(m.id);
            eq(1, count("SELECT COUNT(*) FROM OrderItems WHERE order_id = " + orderId + " AND mascot_id IS NULL AND mascot_name = 'Sẽ_bị_xóa'"), "dòng đơn còn, mascot_id = NULL");
        });

        test("Bán chạy: mascot được mua nhiều hơn xếp trước; đơn thuê không được tính", () -> {
            Mascot hot = addMascot("Hot_bán_chạy", 1000, 5000, 20);
            Mascot rentedOnly = addMascot("Chỉ_cho_thuê", 1000, 5000, 20);
            OrderDAO.placeOrder(customer.id, "Địa chỉ đầy đủ", "0901234567", java.util.Collections.singletonList(new CartItem(hot, false, 5, 0)));
            OrderDAO.placeOrder(customer.id, "Địa chỉ đầy đủ", "0901234567", java.util.Collections.singletonList(new CartItem(rentedOnly, true, 15, 1)));
            List<Mascot> best = MascotDAO.search("", null, "best");
            eq(hot.id, best.get(0).id, "mascot mua nhiều nhất đứng đầu");
        });
        test("Thống kê: có doanh thu và số lượng", () -> {
            double[] s = OrderDAO.getStats();
            eq(7, s.length, "7 chỉ số");
            check(s[1] > 0 && s[3] > 0, "có doanh thu thuê và mua");
            check(s[5] > 0 && s[6] >= 0, "có mascot trong kho");
        });

        test("Đồng thời: 6 khách cùng mua con cuối cùng, chỉ 1 người thành công, kho không âm", () -> {
            Mascot last = addMascot("Con_cuối_cùng", 1000, 5000, 1);
            int threads = 6;
            ExecutorService pool = Executors.newFixedThreadPool(threads);
            CountDownLatch go = new CountDownLatch(1);
            AtomicInteger ok = new AtomicInteger(), soldOut = new AtomicInteger(), other = new AtomicInteger();
            List<Future<?>> fs = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                fs.add(pool.submit(() -> {
                    try {
                        go.await();
                        OrderDAO.placeOrder(customer.id, "Địa chỉ đầy đủ", "0901234567",
                                java.util.Collections.singletonList(new CartItem(last, false, 1, 0)));
                        ok.incrementAndGet();
                    } catch (OutOfStockException e) {
                        soldOut.incrementAndGet();
                    } catch (Exception e) {
                        other.incrementAndGet();
                    }
                }));
            }
            go.countDown();
            for (Future<?> f : fs) f.get(60, TimeUnit.SECONDS);
            pool.shutdown();
            eq(1, ok.get(), "đúng 1 đơn thành công");
            eq(threads - 1, soldOut.get(), "những người còn lại nhận hết hàng");
            eq(0, other.get(), "không có lỗi khác");
            eq(0, stock(last.id), "kho bằng 0, không âm");
        });

        test("Nâng cấp: bảng Orders cũ (mỗi đơn một mascot) được chuyển sang Orders + OrderItems, giữ bản sao Orders_old", () -> {
            User u = newCustomer("nguoi_cu");
            exec("DROP TABLE IF EXISTS OrderItems");
            exec("DROP TABLE IF EXISTS Orders");
            exec("DROP TABLE IF EXISTS Orders_old");
            exec("CREATE TABLE Orders (id INT AUTO_INCREMENT PRIMARY KEY, user_id INT NOT NULL, address VARCHAR(255) NULL, "
                    + "phone VARCHAR(20) NULL, mascot_id INT NULL, mascot_name VARCHAR(100) NOT NULL, "
                    + "order_type ENUM('RENT','BUY') NOT NULL, quantity INT NOT NULL, rent_days INT NOT NULL DEFAULT 0, "
                    + "total_price DOUBLE NOT NULL, order_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, due_date DATE NULL, "
                    + "status ENUM('ACTIVE','RETURNED','COMPLETED') NOT NULL, "
                    + "FOREIGN KEY (user_id) REFERENCES Users(id) ON DELETE CASCADE, "
                    + "FOREIGN KEY (mascot_id) REFERENCES Mascots(id) ON DELETE SET NULL)");
            exec("INSERT INTO Orders (user_id, address, phone, mascot_id, mascot_name, order_type, quantity, rent_days, total_price, due_date, status) "
                    + "VALUES (" + u.id + ", '1 Đường Cũ', '0901111222', NULL, 'Gấu cũ', 'RENT', 2, 3, 300000, CURDATE(), 'ACTIVE'), "
                    + "(" + u.id + ", '2 Đường Cũ', '0903333444', NULL, 'Robot cũ', 'BUY', 4, 0, 800000, NULL, 'COMPLETED')");

            Schema.forceRecheck();
            Schema.ensure();

            eq(2, count("SELECT COUNT(*) FROM Orders"), "2 đơn được giữ");
            eq(2, count("SELECT COUNT(*) FROM OrderItems"), "2 dòng chi tiết");
            eq(2, count("SELECT COUNT(*) FROM Orders_old"), "bản sao lưu còn nguyên");
            near(50000, count("SELECT unit_price FROM OrderItems WHERE mascot_name = 'Gấu cũ'"), "đơn giá thuê = 300000 / (2 x 3)");
            near(200000, count("SELECT unit_price FROM OrderItems WHERE mascot_name = 'Robot cũ'"), "đơn giá mua = 800000 / 4");
            eq(1, count("SELECT COUNT(*) FROM OrderItems WHERE mascot_name = 'Gấu cũ' AND item_type = 'RENT' AND status = 'ACTIVE'"), "giữ loại và trạng thái");
            eq(2, OrderDAO.listOrders(u.id).size(), "listOrders đọc được dữ liệu đã chuyển");
            exec("DROP TABLE IF EXISTS Orders_old");
        });

        try { resetData(); } catch (Exception ignored) { }
    }
}
