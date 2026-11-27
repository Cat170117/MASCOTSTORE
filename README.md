# Mascot Store: ứng dụng quản lý cho thuê và bán Mascot

Ứng dụng desktop viết bằng **Java Swing** và **MySQL**, dùng để quản lý cửa hàng cho thuê và bán trang phục mascot. Ứng dụng có hai vai trò: **Quản lý** (admin) và **Khách hàng**, giao diện khách hàng theo phong cách một trang web bán hàng tông màu cam.

## Tính năng

### Khách hàng
- Đăng ký (có chọn câu hỏi bảo mật), đăng nhập, đổi mật khẩu, quên mật khẩu, đăng xuất.
- Xem sản phẩm dạng lưới thẻ có ảnh, tên, giá và số lượng còn.
- Hai tab **Sản phẩm mới** (thêm gần nhất) và **Sản phẩm bán chạy** (bán ra nhiều nhất, chỉ tính các dòng mua).
- Lọc theo loại bằng thanh menu (Mascot hơi, Mascot bông, Robot) và tìm kiếm theo tên.
- Bấm vào thẻ để xem chi tiết, rồi **Thêm vào giỏ (thuê)** hoặc **Thêm vào giỏ (mua)**.
- **Giỏ hàng nhiều mascot:** một đơn có thể chứa nhiều mascot, mỗi dòng thuê hoặc mua tùy ý. Trong giỏ có thể xóa dòng, xem tổng tiền, rồi nhập **số điện thoại** và **địa chỉ** để đặt hàng một lần.
- Tab **Đơn của tôi** xem lịch sử đơn hàng (mỗi mascot trong đơn là một dòng).

### Quản lý
- **Sản phẩm:** thêm, sửa, xóa mascot; thêm ảnh cho từng mascot (có xem trước); tìm kiếm và lọc theo loại.
- **Đơn hàng:** xem mọi đơn (kèm số điện thoại và địa chỉ giao); chọn một dòng thuê rồi **xác nhận đã trả** để cộng lại kho.
- **Thống kê:** tổng doanh thu, số đơn và doanh thu thuê/mua, dòng thuê chưa trả, số loại mascot, tổng tồn kho.
- **Tài khoản:** xem danh sách khách và **đặt lại mật khẩu** (cấp mật khẩu tạm) khi khách quên mà chưa đặt câu hỏi bảo mật.
- Đổi mật khẩu của chính mình.

### Điểm kỹ thuật
- Mật khẩu và câu trả lời bảo mật được băm bằng **PBKDF2** (có salt), không lưu dạng chữ thường.
- Đặt hàng và trả hàng chạy trong **giao dịch** (`commit`/`rollback`): trừ kho chỉ khi còn đủ hàng nên không bị đặt trùng. Nếu một mascot trong giỏ hết hàng thì **cả đơn bị hủy**, không có kho nào bị trừ dở.
- Giá luôn được lấy lại từ cơ sở dữ liệu tại lúc đặt, không dùng giá cũ trong giỏ.
- Mọi truy vấn dùng `PreparedStatement`.
- Ứng dụng **tự tạo database và các bảng** khi mở, và tự nâng cấp cấu trúc cũ (xem mục "Nâng cấp từ phiên bản cũ").
- Ảnh mascot được lưu trong thư mục `images/` cạnh chương trình, cơ sở dữ liệu chỉ lưu đường dẫn.

## Yêu cầu

| Thành phần | Phiên bản |
|---|---|
| JDK | 8 trở lên (đã biên dịch thử với JDK 21) |
| MySQL Server | 5.7 hoặc 8.x |
| MySQL Connector/J | file `mysql-connector-j-x.x.x.jar` |

## Cài đặt và chạy

### 1. Cấu hình kết nối
Mở `DatabaseHelper.java` và sửa mật khẩu MySQL cho đúng máy của bạn (chỉ cần dòng này nếu MySQL chạy ở `localhost:3306` với tài khoản `root`):

```java
private static final String PASSWORD = "123456"; // đổi thành mật khẩu MySQL của bạn
```

Không cần chạy `schema.sql`: lần đầu mở ứng dụng sẽ tự tạo database `mascot_db` và các bảng. File `schema.sql` chỉ để xem cấu trúc hoặc tạo sẵn bằng tay.

### 2. Thêm thư viện MySQL Connector/J
Tải file jar từ trang MySQL Connector/J (chọn **Platform Independent**, giải nén) và chép file `mysql-connector-j-x.x.x.jar` **trực tiếp vào thư mục dự án**, cùng chỗ với các file `.java`.

### 3. Biên dịch và chạy

**Windows:** bấm đúp `run.bat`. File này tự tìm file jar, biên dịch tất cả rồi chạy `MainApp`.

**Dòng lệnh (Windows PowerShell):** thay `x.x.x` bằng số phiên bản thật của file jar.
```powershell
javac -encoding UTF-8 -cp ".;mysql-connector-j-x.x.x.jar" *.java
java -cp ".;mysql-connector-j-x.x.x.jar" MainApp
```

**Linux hoặc macOS:** dùng dấu `:` thay cho `;`.
```bash
javac -encoding UTF-8 -cp ".:mysql-connector-j-x.x.x.jar" *.java
java -cp ".:mysql-connector-j-x.x.x.jar" MainApp
```

> Hãy chạy qua `run.bat` hoặc các lệnh trên. Nút Run của một số IDE không nạp file jar nằm lẻ trong thư mục nên sẽ báo lỗi `No suitable driver`.

## Tài khoản

- **Quản lý:** lần chạy đầu tiên, nếu chưa có quản lý nào, app tự tạo tài khoản `admin` / `admin123` và hiện thông báo. Hãy đăng nhập rồi bấm **Đổi mật khẩu** ngay.
- **Khách hàng:** bấm **Đăng ký** ở màn hình đăng nhập. Tài khoản tối thiểu 3 ký tự, không có khoảng trắng; mật khẩu tối thiểu 6 ký tự; phải chọn một câu hỏi bảo mật và trả lời.
- **Tạo thêm quản lý:** đăng ký như khách hàng, rồi nâng quyền trong MySQL:
  ```sql
  USE mascot_db;
  UPDATE Users SET role = 'MANAGER' WHERE username = 'ten_tai_khoan';
  ```

### Đổi mật khẩu và quên mật khẩu

| Tình huống | Cách xử lý |
|---|---|
| Nhớ mật khẩu, muốn đổi | Bấm **Đổi mật khẩu** (khách: bấm "Xin chào, ..." ở góc trên; quản lý: nút ở thanh cam). Ở đó cũng có thể đặt hoặc đổi câu hỏi bảo mật. |
| Khách quên mật khẩu, đã đặt câu hỏi bảo mật | Ở màn hình đăng nhập bấm **Quên mật khẩu?**, nhập tên tài khoản, trả lời câu hỏi (tối đa 3 lần) rồi đặt mật khẩu mới. Câu trả lời không phân biệt hoa thường. |
| Khách quên mật khẩu, chưa có câu hỏi bảo mật | Nhờ quản lý: tab **Tài khoản**, chọn khách, bấm **Đặt lại mật khẩu**, rồi báo mật khẩu tạm cho khách đổi ngay. |
| Quên mật khẩu admin | Dùng công cụ dòng lệnh bên dưới. |

Đặt lại mật khẩu bằng dòng lệnh (không cần đăng nhập, chạy trên máy có MySQL):
```powershell
java -cp ".;mysql-connector-j-x.x.x.jar" ResetPassword admin matkhaumoi123
```

> Lưu ý bảo mật: ứng dụng desktop không có email nên chức năng quên mật khẩu dựa trên câu hỏi bảo mật. Câu trả lời dễ đoán sẽ làm yếu tài khoản, hãy chọn câu trả lời khó đoán.

## Kiểm thử tự động

Không cần cài JUnit. Bộ kiểm thử nằm trong `AppTests.java` và tự chạy bằng Java thuần.

**Cách chạy nhanh (Windows):** bấm đúp `run_tests.bat`.

**Dòng lệnh:**
```powershell
# Chỉ kiểm thử đơn vị (không cần MySQL)
java -cp ".;mysql-connector-j-x.x.x.jar" AppTests

# Thêm kiểm thử tích hợp với MySQL (dùng database riêng mascot_test)
java -Dmascot.db=mascot_test -cp ".;mysql-connector-j-x.x.x.jar" AppTests
```

- **Kiểm thử đơn vị:** băm và kiểm tra mật khẩu, chuẩn hóa câu trả lời bảo mật, kiểm tra số điện thoại, địa chỉ, tài khoản, mật khẩu, tính tiền giỏ hàng (thuê, mua, nhiều mascot), `OutOfStockException`.
- **Kiểm thử tích hợp:** tạo database, đăng ký và đăng nhập, đổi mật khẩu, quên mật khẩu, quản lý đặt lại mật khẩu, thêm/sửa/xóa mascot, đơn nhiều mascot (thuê cộng mua), hủy cả đơn khi một dòng hết hàng, trả hàng hai lần, bán chạy, thống kê, 6 khách cùng mua con cuối cùng, và nâng cấp từ bảng `Orders` cũ.
- **An toàn dữ liệu:** kiểm thử tích hợp **chỉ chạy trên database có tên kết thúc bằng `_test`** (tự tạo, và tự xóa dữ liệu bên trong). Nó không bao giờ đụng tới `mascot_db` thật.
- Chương trình in `[DAT]` hoặc `[KHONG DAT]` cho từng ca, và trả mã thoát 0 khi mọi ca đạt (dùng được trong CI).

## Nâng cấp từ phiên bản cũ

Khi mở ứng dụng, `Schema.java` tự động:
- thêm cột câu hỏi bảo mật vào bảng `Users` (tài khoản cũ chưa có câu hỏi, dùng tab **Tài khoản** của quản lý để cấp mật khẩu tạm khi cần);
- chuyển bảng `Orders` cũ (mỗi đơn một mascot) sang cấu trúc mới `Orders` + `OrderItems`. Mỗi đơn cũ thành một đơn có một dòng. Bảng cũ được **giữ lại dưới tên `Orders_old`** làm bản sao lưu; kiểm tra dữ liệu xong thì có thể xóa tay bằng `DROP TABLE Orders_old;`.

Nên sao lưu database (mysqldump) trước lần mở đầu tiên với phiên bản mới.

## Cấu trúc dự án

| File | Vai trò |
|---|---|
| `MainApp.java` | Điểm vào: đăng nhập, đăng ký, quên mật khẩu, mở màn hình theo vai trò |
| `ManagerFrame.java` | Màn hình quản lý: tab Sản phẩm, Đơn hàng, Thống kê, Tài khoản |
| `CustomerFrame.java` | Màn hình khách hàng: cửa hàng dạng lưới thẻ, chi tiết, thêm vào giỏ, đơn của tôi |
| `CartDialog.java` | Giỏ hàng: xóa dòng, nhập SĐT và địa chỉ, đặt đơn nhiều mascot |
| `AccountDialog.java` | Hộp thoại đổi mật khẩu và quên mật khẩu |
| `MascotTableModel.java` | Mô hình bảng sản phẩm (có cột ảnh thu nhỏ) |
| `MascotDAO.java` | Bảng `Mascots`: tìm kiếm, sắp xếp mới/bán chạy, thêm, sửa, xóa |
| `UserDAO.java` | Bảng `Users`: đăng nhập, đăng ký, đổi/đặt lại mật khẩu, câu hỏi bảo mật |
| `OrderDAO.java` | Bảng `Orders` và `OrderItems`: đặt đơn nhiều mascot, xác nhận trả, danh sách đơn, thống kê |
| `Schema.java` | Tự tạo database, bảng và nâng cấp cấu trúc cũ |
| `Mascot.java`, `User.java`, `CartItem.java` | Các lớp dữ liệu (`CartItem` là một dòng trong giỏ) |
| `OutOfStockException.java` | Ngoại lệ nghiệp vụ khi hết hàng |
| `Validator.java` | Kiểm tra số điện thoại, địa chỉ, tài khoản, mật khẩu |
| `DatabaseHelper.java` | Kết nối MySQL, nạp driver |
| `PasswordUtil.java` | Băm và kiểm tra mật khẩu (PBKDF2), mật khẩu ngẫu nhiên, chuẩn hóa câu trả lời |
| `ImageUtil.java` | Lưu ảnh vào `images/`, tạo ảnh thu nhỏ, bộ nhớ đệm |
| `Theme.java` | Màu sắc, kiểu nút, bảng, thông tin cửa hàng |
| `Ui.java` | Hộp thoại thông báo, định dạng tiền |
| `ResetPassword.java` | Công cụ dòng lệnh đặt lại mật khẩu |
| `AppTests.java` | Kiểm thử tự động |
| `schema.sql` | Cấu trúc cơ sở dữ liệu (không bắt buộc) |
| `run.bat`, `run_tests.bat` | Biên dịch và chạy ứng dụng / kiểm thử trên Windows |
| `images/` | Ảnh mascot (tự tạo khi thêm ảnh đầu tiên) |

Kiến trúc chia tầng: **giao diện** (`*Frame`, `*Dialog`) gọi **DAO** (`*DAO`), DAO truy cập MySQL qua `DatabaseHelper`.

## Cơ sở dữ liệu

| Bảng | Cột chính |
|---|---|
| `Users` | `id`, `username` (duy nhất), `password` (đã băm), `full_name`, `role` (`MANAGER` hoặc `CUSTOMER`), `security_question`, `security_answer` (đã băm) |
| `Mascots` | `id`, `name`, `type`, `rent_price` (giá thuê một ngày), `sell_price`, `quantity`, `image_path` |
| `Orders` | `id`, `user_id`, `address`, `phone`, `order_date`, `total_price` |
| `OrderItems` | `id`, `order_id`, `mascot_id`, `mascot_name`, `item_type` (`RENT` hoặc `BUY`), `quantity`, `rent_days`, `unit_price`, `line_total`, `due_date`, `status` (`ACTIVE`, `RETURNED`, `COMPLETED`) |

Quan hệ: một người dùng có nhiều đơn (xóa người dùng thì xóa đơn); một đơn có nhiều dòng `OrderItems` (xóa đơn thì xóa dòng); một mascot xuất hiện trong nhiều dòng (xóa mascot thì `mascot_id` của dòng được đặt về `NULL`, tên mascot vẫn còn trong `mascot_name` nên lịch sử không mất).

Quy tắc tính tiền: dòng **mua** = giá bán × số lượng; dòng **thuê** = giá thuê × số lượng × số ngày; tổng đơn là tổng các dòng.

## Xử lý sự cố

| Thông báo | Nguyên nhân và cách xử lý |
|---|---|
| `No suitable driver found` hoặc "Không nạp được driver MySQL" | Chưa nạp file jar. Chạy bằng `run.bat` hoặc lệnh có `-cp`; kiểm tra file jar nằm trực tiếp trong thư mục dự án. |
| `Access denied for user 'root'` | Sai mật khẩu MySQL trong `DatabaseHelper.java`. |
| `Communications link failure` | MySQL chưa chạy hoặc sai cổng. Kiểm tra dịch vụ MySQL. |
| Không đăng nhập được bằng `admin` | Có thể bảng `Users` cũ lưu mật khẩu chưa băm, hoặc bạn đã đổi mật khẩu. Dùng công cụ `ResetPassword`. |
| "không còn đủ số lượng" khi đặt hàng | Có người khác vừa mua hết. Giảm số lượng hoặc xóa dòng đó khỏi giỏ; không có đơn nào bị tạo dở. |
| Chữ tiếng Việt bị lỗi font | Biên dịch thiếu tùy chọn `-encoding UTF-8`. |
| Còn bảng `Orders_old` | Là bản sao lưu sau khi nâng cấp. Xóa bằng `DROP TABLE Orders_old;` khi đã kiểm tra dữ liệu. |

## Hạn chế hiện tại

- Quên mật khẩu dựa trên câu hỏi bảo mật, chưa có gửi email hay mã OTP.
- Kiểm thử tích hợp cần MySQL đang chạy; chưa dùng JUnit hay cơ sở dữ liệu giả.
- Các DAO là lớp chỉ có phương thức `static`, chưa có interface nên khó thay cơ sở dữ liệu hoặc kiểm thử bằng dữ liệu giả.
- Chưa giới hạn số lần thử quên mật khẩu ở phía máy chủ (hiện chỉ giới hạn 3 lần mỗi lần mở hộp thoại).
- `OrderDAO.markReturned` vẫn trả về chuỗi báo lỗi thay vì ném ngoại lệ nghiệp vụ.
- Cơ sở dữ liệu hiện dùng MySQL; một vài câu lệnh (`FOR UPDATE`, `RENAME TABLE`, `information_schema`) cần viết lại nếu chuyển sang hệ quản trị khác như SQL Server.
