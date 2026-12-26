# Kết quả kiểm thử đã thực hiện — 26/12/2026

| Module | Tests | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|
| TH2 Auth | 1 | 0 | 0 | 0 |
| TH3 Product | 4 | 0 | 0 | 0 |
| TH4 Order | 6 | 0 | 0 | 0 |
| TH5 Report | 8 | 0 | 0 | 0 |
| TH6 Workflow | 8 | 0 | 0 | 0 |
| **Tổng cộng** | **27** | **0** | **0** | **0** |

Maven báo BUILD SUCCESS ở cả 5 module. JUnit kiểm thử Java, Spring Boot và H2; TH6 dùng mock HTTP upstream cho các tình huống lỗi. Môi trường xây dựng có Java Runtime 21 nhưng không có javac, nên các bài kiểm thử được biên dịch bằng Eclipse Java Compiler qua Maven 3.9.9 với POM tạm; POM phát hành giữ compiler chuẩn và yêu cầu JDK 21 đầy đủ. Các POM tạm không nằm trong ZIP.

Chưa chạy trực tiếp trên Windows IntelliJ / MySQL Server của người dùng. SQL, cấu hình MySQL, Postman và PowerShell được cung cấp để tái kiểm thử. Chạy `mvnw.cmd test` và `scripts/Test-EndToEnd.ps1` theo README.md.

## Kiểm thử HTTP tích hợp 5 JVM thực

Khởi động 5 tiến trình Java Spring Boot với các port 8080/8081/8082/8083/8086, JWT bật, 4 H2 database độc lập (MySQL compatibility mode). Không mock HTTP ở lần chạy này.

| Kiểm tra | Kết quả |
|---|---|
| Đăng nhập TH2 qua TH6, lấy JWT | PASS |
| Checkout TH6 thành công | PASS |
| Tạo draft TH4, thêm order_items, lưu email và COMPLETED | PASS |
| Tồn kho TH3 từ 10 xuống 8 | PASS |
| Báo cáo đơn: doanh thu 37 triệu, giá vốn 28 triệu, lợi nhuận 9 triệu | PASS |
| Báo cáo sản phẩm: tồn 8, bán 2 | PASS |
| POST /reports/orders theo đề | PASS |
| POST /reports/products theo đề | PASS |
| Gửi lại checkout cùng key, không trừ kho lần hai | PASS |
| GET báo cáo chi tiết qua TH6 | PASS |

**10/10 kiểm tra HTTP đạt.** Đây là kết quả chạy giữa 5 JVM thực với H2, không phải bằng chứng đã chạy trên MySQL. Không đóng gói class đã build, database H2 hay log chứa dữ liệu runtime; dùng script PowerShell và Postman để tái hiện trên Windows/MySQL.
