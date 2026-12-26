# Khôi phục mã nguồn

Các repo được đọc từ branch main qua GitHub ngày 26/12/2026. Tất cả 106 blob được khôi phục và kiểm tra SHA-1 Git (kể cả ảnh nhị phân). SHA bên dưới là **tree SHA**, không phải commit SHA.

| Repo HuuThien-it | Git tree SHA | Số tệp |
|---|---|---:|
| hello-spring-boot | `161d9bba935a39d65672f8318f19cfc706dd096f` | 21 |
| BTH3-Product-Service | `2135aef667afea0b98f42dd2502e271cb7d7080e` | 20 |
| BTH4-Order-Service | `6f3e68dd2c0f8abda27508001c6024b33b03e4b1` | 25 |
| BTH5-Report-Service | `119dd37c088f14d59b8f362c89841353e0723b8d` | 40 |

Thay đổi trên bản sao ZIP (không push, không sửa trên GitHub):
- TH2: application.properties dùng JWT_SECRET từ môi trường thay cho secret có sẵn, bind localhost; thêm test resource chứa khóa demo chỉ dành test; Maven wrapper pin 3.9.9.
- TH3: thêm bind localhost. TH4: thêm email nullable vào entity/schema/DTO, thêm POST /order_items và hỗ trợ snake_case, PUT status; giữ API cũ, sửa JSON sai cú pháp trong test và thêm test tương thích. TH5: thêm hai POST/GET chi tiết theo đề, xác minh số liệu client trước khi lưu, xử lý draft trống chưa hoàn thành; sửa JSON test cũ và thêm test. TH3–TH5 bind localhost; README TH4/TH5 trỏ về hướng dẫn chung.
- Tất cả modules có Mockito subclass và Surefire javaagent để tránh phụ thuộc JVM attach; TH2 dùng JDK 21 thống nhất.
- TH6: thêm module mới Spring Boot, database, web, Postman, PowerShell, docs và pom aggregator; root Maven wrapper riêng.
- Không chứa database dump, lịch sử Git, build output hay mật khẩu MySQL của người dùng.
