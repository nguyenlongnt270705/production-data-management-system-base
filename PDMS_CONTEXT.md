# PDMS – Production Data Management System: Context cho Cursor

> Đây là tài liệu bối cảnh. Chưa yêu cầu code gì cho tới khi có prompt cụ thể (BE hoặc FE) đi kèm.
> Nếu thấy thiếu thông tin hoặc mâu thuẫn với code hiện có, **hỏi lại, không tự giả định**.

## 1. Bài toán

Nhà máy điện tử hiện ghi sản lượng bằng **phiếu giấy viết tay** ("Bảng chấm công" – phần "B. Theo dõi sản lượng, lỗi, downtime & hành động khắc phục"). Công nhân chụp ảnh phiếu, gửi qua Zalo. Nhân viên nhập liệu (Data Entry) nhập lại vào Excel (file tiến độ, file "Mùi" có chart).

PDMS số hoá luồng này:

`Tạo session + nhập kế hoạch → upload ảnh phiếu → OCR gợi ý → Data Entry sửa (maker) → kiểm tra (checker) → preview → approve → dashboard + export Excel`

- Sau go-live, **file "Mùi" không còn tồn tại**: dashboard của PDMS thay thế các chart trong file Mùi.
- **File tiến độ** vẫn được export từ hệ thống (dùng file xlsx gốc làm template).
- Dữ liệu 100% lấy từ ảnh phiếu + phần nhập tay. Không có API nhân viên bên ngoài.

## 2. Hiện trạng code (không giả định ngoài những gì liệt kê)

- Java 21, Spring Boot 4.1.1 (Spring Framework 7, Spring Security 7), Maven, package gốc `com.example.demo`.
- MySQL + **Flyway** (không sửa migration đã apply; migration mới đánh số **V5 trở đi**), `spring.jpa.hibernate.ddl-auto=validate`.
- JWT HS512 (access 30 phút, refresh 7 ngày), một phiên đăng nhập / tài khoản (`auth:session:{userId}` trong Redis).
- Redis qua Redisson (`StringCodec`), MinIO, Angular 21 (FE), PaddleOCR chạy Python trong Docker (CPU, chấp nhận chậm).
- Flow "company" cũ đã bỏ. Chỉ còn **base security + phân quyền động** (user/role/permission).
- Thứ tự quyết định quyền cho mỗi request: `ApiRuleRegistry` (rule trong DB) → `@ApiAccess` trên controller/method (`AccessType.AUTHENTICATED` hoặc `PERMISSION` + mã quyền) → mặc định **deny** (kể cả System Admin). Annotation ở method ghi đè hoàn toàn annotation ở class.
- Cache quyền trong Redis: `auth:user-roles:{userId}`, `auth:role-permissions:{roleId}`; evict sau commit bằng `TransactionUtils.runAfterCommit`.
- **Mọi API mới phải khai báo `@ApiAccess`** và mã quyền mới phải được seed bằng migration Flyway.

## 3. Vai trò

| Vai trò | Quyền chính |
|---|---|
| Data Entry | Tạo session, upload ảnh, sửa dữ liệu, chọn nhân sự, **approve** (nút xác nhận), tạo yêu cầu sửa sau approve, export session đã approved, đọc danh sách nhân sự (chỉ id, tên, mã NV, chức vụ, ảnh) |
| Admin / Manager | CRUD nhân sự (MinIO + DB), duyệt/từ chối yêu cầu sửa sau approve, quản lý user/role/permission |

Maker và checker **có thể là cùng một người** (đều là Data Entry). Quyền gán bằng hệ thống phân quyền động, tách permission riêng cho từng nhóm API (ví dụ đọc danh sách nhân sự và đọc ảnh nhân sự là hai quyền khác nhau).

## 4. Phiếu giấy

- Loại sản xuất: **SMT / PCBA / ASM**. Line: SMT1–6, PCBA1–2, ASM1–10. Công đoạn thay đổi theo sản phẩm (BOT, TOP, DIP, PCBA, ASM, Test, PKG, LR, Bóc, Hand/Main...).
- Bảng có **12 hàng khung giờ cố định**; mỗi hàng ghi cả nhãn ca ngày và ca đêm (ví dụ `07:30-08:30 / 19:30-20:30`). Ca là enum `DAY` / `NIGHT` do người dùng chọn. Mỗi hàng giờ có kèm hàng "Lũy kế" (hệ thống tự tính, không lưu).
- Cột của phiếu: **Giờ + 4 cột dữ liệu + 5 cột chữ**.
  - 4 cột dữ liệu: **mẫu cố định** (3 cột SL + 1 cột Lỗi in sẵn) hoặc **mẫu cột rỗng** (do người viết tự ghi tiêu đề; có phiếu lên tới 6 cột).
  - 5 cột chữ: Vấn đề phát sinh, Downtime, Nguyên nhân, Hành động khắc phục/phòng ngừa, Kết quả. Số dòng tuỳ ý, **không gắn khung giờ**.
- Phân biệt loại mẫu: title có ô **Ngày** → mẫu cột rỗng; không có Ngày → mẫu cố định. **Người dùng chọn loại mẫu khi tạo session**, không dựa vào OCR tự đoán.
- Một ảnh phiếu có thể chứa nhiều line (ví dụ cột L1 BOT, L1 TOP, L2 TOP). Mỗi session chỉ lấy các cột khớp với line/công đoạn của session; cột không khớp bị bỏ qua. Cùng một ảnh có thể upload lại ở session khác.
- Tiêu đề cột có thể là chữ viết tay (ví dụ "800 gói" là tiêu đề cột do người viết tự ghi). Chữ ký xác nhận **chỉ lưu theo ảnh gốc**, không tách dữ liệu.
- Lệnh sản xuất: trên phiếu là mã **rút gọn** (ví dụ `48M`); trong file tiến độ là mã **đầy đủ** (ví dụ `W2648M`: `W` + 2 số năm + 2 số tuần + 1 chữ cái). Người dùng nhập cả hai (gõ tay hoặc auto fill từ OCR nếu ảnh có). Kiểm tra định dạng mã đầy đủ chỉ **cảnh báo, không chặn**. Không có danh mục lệnh, không gợi ý lệnh.

## 5. Khái niệm Session

- **1 session = 1 lần nhập dữ liệu cho một tab DATA của file Mùi = 1 line, nhiều công đoạn, 1 ca của 1 ngày, 1 lệnh sản xuất, 1 bản ghi.**
- Đổi lệnh giữa ca → tạo **2 session**.
- Không cộng dồn dữ liệu giữa các session khác nhau.
- Thông tin nhập lúc tạo session: ngày, ca, loại SX, line, sản phẩm, lệnh rút gọn, lệnh đầy đủ, ngày bắt đầu lệnh, kế hoạch tổng lệnh, loại mẫu, danh sách công đoạn, **kế hoạch ngày**, **thời gian kế hoạch (h)** và **kế hoạch giờ nhập đủ 12 số** cho từng công đoạn.
- Số liệu thực tế (SL/h, lỗi theo giờ) lấy từ ảnh phiếu. Lũy kế, tổng, tỷ lệ lỗi, % hoàn thành đều **tính ra**, không lưu.

## 6. OCR

- PaddleOCR trong Docker, chạy bất đồng bộ (CPU, tốc độ không phải ưu tiên).
- Hướng làm: **vùng chọn bounding box linh hoạt + gõ tay**; hybrid OCR theo lưới cho phép gợi ý và Data Entry chấp nhận hoặc sửa. OCR chữ số viết tay và tiếng Việt sẽ yếu, nên **mọi kết quả OCR đều phải được Data Entry kiểm tra lại**.
- Đọc tiêu đề đầu mỗi cột, đối chiếu với line/công đoạn của session; khớp thì đọc tiếp các ô bên dưới. Không khớp được thì Data Entry gán thủ công.
- Sau OCR **chỉ hiển thị** cột (trong 4 cột dữ liệu) có ít nhất 1 thông tin (tiêu đề hoặc data, in hoặc viết tay). Cột hoàn toàn trống bị bỏ. Ở bước sửa, Data Entry được **thêm cột kèm data** và **xoá cột** thừa (OCR có thể nhận nhầm vết kẻ/bóng thành chữ).
- Mỗi cột được Data Entry gán công đoạn tương ứng. **Chỉ cột đã gán công đoạn mới đi vào chart dashboard và file tiến độ**; cột chưa gán vẫn hiển thị ở trang chi tiết.
- Lỗi theo giờ lấy từ cột Lỗi. Phần chữ trong "Vấn đề phát sinh" (ví dụ liệt kê loại lỗi) chỉ lưu dạng chuỗi, **không thống kê**. Dashboard **không có** Top 5 nhóm lỗi.
- Upload ảnh nhiều lần cho một session (nhiều ảnh, upload lại theo từng session).

## 7. Trạng thái session

```mermaid
stateDiagram-v2
    [*] --> DRAFT: tạo session + nhập kế hoạch
    DRAFT --> OCR_PROCESSING: upload ảnh
    OCR_PROCESSING --> MAKING: OCR xong
    MAKING --> OCR_PROCESSING: upload ảnh lại
    MAKING --> CHECKING: gửi kiểm tra
    CHECKING --> MAKING: trả về sửa
    CHECKING --> PREVIEW: xác nhận + chọn nhân sự
    PREVIEW --> MAKING: quay lại sửa
    PREVIEW --> APPROVED: bấm approve (Data Entry)
    APPROVED --> APPROVED: yêu cầu sửa PENDING → Admin/Manager duyệt hoặc từ chối
```

- Ở bước CHECKING/PREVIEW, Data Entry chọn nhân sự (tự do chọn từ danh sách nhân sự do Admin quản lý).
- Approve chính là nút xác nhận (submit) của Data Entry, không có người duyệt khác ở lần approve đầu.
- **Dashboard và export chỉ lấy session `APPROVED`.**
- Khi approve, server đẩy sự kiện qua **WebSocket** để trang dashboard cập nhật ngay.

## 8. Sửa sau approve

- Data Entry gửi **yêu cầu sửa** kèm snapshot dữ liệu gốc và dữ liệu đề xuất (JSON). Bản ghi vẫn `APPROVED` trong lúc chờ.
- Admin/Manager xem trang so sánh (diff) và approve hoặc reject.
  - Approve: **ghi đè dữ liệu** vào DB.
  - Reject: yêu cầu → `REJECTED`, bản ghi giữ nguyên.
- Mọi yêu cầu đều được lưu lại, không xoá dù approve hay reject.
- Mỗi bản ghi chỉ có **1 yêu cầu `PENDING`** tại một thời điểm. Nếu dữ liệu gốc đổi trong lúc chờ duyệt thì trang duyệt phải cảnh báo.
- Dùng cột `version` (khoá lạc quan) trên `production_session`. **Khoá phân tán Redis để tránh hai Data Entry sửa cùng session sẽ làm sau**.

## 9. Data model chốt

| Bảng | Nội dung |
|---|---|
| `production_session` | loại SX, line, ngày, ca (`DAY`/`NIGHT`), sản phẩm, lệnh rút gọn, lệnh đầy đủ, ngày bắt đầu lệnh, kế hoạch tổng lệnh, loại mẫu (`FIXED`/`FREE`), trạng thái, `version`, người tạo, người approve, thời điểm approve |
| `session_image` | session, khoá object MinIO, người upload, thời điểm, trạng thái OCR, hạn xoá (≤ 1 tháng) |
| `session_process_plan` | session, công đoạn, kế hoạch ngày, thời gian kế hoạch (h) |
| `session_hour_plan` | session, công đoạn, khung giờ 1–12, kế hoạch giờ |
| `session_column` | session, vị trí, tiêu đề (chuỗi), loại (sản lượng/lỗi), công đoạn (có thể rỗng), nguồn (OCR/tay) |
| `session_cell` | cột, khung giờ 1–12, giá trị, chữ thô OCR |
| `session_incident` | vấn đề phát sinh (chuỗi), downtime (chuỗi), nguyên nhân, hành động, kết quả; số dòng tuỳ ý |
| `session_staff` | session, nhân sự do Checker chọn |
| `staff` | id, tên, tuổi/ngày sinh, SĐT, mã NV, chức vụ, khoá ảnh (MinIO) |
| `edit_request` | session, trạng thái (`PENDING`/`APPROVED`/`REJECTED`), snapshot gốc, snapshot đề xuất, người yêu cầu, người duyệt, thời điểm |

Lý do dùng `session_column` + `session_cell`: mẫu cột rỗng có thể có 6 cột hoặc hơn và người dùng được thêm cột tuỳ ý, nên không cố định cột SL1–SL3 trong schema.

## 10. Nhân sự (staff)

- Danh sách do **Admin quản lý** (CRUD), ảnh lưu MinIO.
- Data Entry **chỉ đọc**, chỉ thấy: id, tên, mã NV, chức vụ, ảnh. Tuổi/ngày sinh và SĐT không lộ ra cho Data Entry.
- Gắn qua permission trong hệ thống phân quyền động (API đọc danh sách và API đọc ảnh là hai permission riêng).

## 11. Dashboard

- Chỉ hiển thị session `APPROVED`. Thay thế các chart trong file Mùi, cho mỗi line và công đoạn: sản lượng thực tế theo giờ so với kế hoạch giờ, tổng sản lượng so với kế hoạch ngày, **số lỗi theo giờ** (từ cột Lỗi).
- Không có Top 5 nhóm lỗi.
- Realtime qua WebSocket khi có session mới được approve.
- Ảnh phiếu lưu trong MinIO, thời gian lưu ≤ 1 tháng.

## 12. Export Excel

- **Chỉ xuất file tiến độ** (không có file Mùi sau go-live), dùng file xlsx gốc làm template.
- Giữ nguyên các sheet phụ (Sheet1–6) cả nội dung lẫn định dạng, không chỉnh.
- Danh sách bản ghi có **checkbox để chọn session cần export**; chỉ session `APPROVED`.
- Tick nhiều session thì **mỗi session export ra một file riêng**, không gộp, không cộng dồn.
- Lưu ý khi làm: tên sheet trong file tiến độ không đáng tin làm khóa; khóa nhận diện lệnh là ô D4 (mã lệnh đầy đủ). Chi tiết ánh xạ session → sheet/ô sẽ được thống nhất ở phần export, **hỏi lại trước khi code phần này**.
- Hiện có chỗ không nhất quán trong công thức tổng của template (`SUM(D:M)` và `SUM(E:N)`). **Gác lại, không xử lý** ở giai đoạn này.

## 13. Để sau / ngoài phạm vi

- Khoá phân tán Redis, đăng nhập một thiết bị (xử lý sau).
- Mã biểu mẫu (Mã BM / Lần BH): chưa dùng.
- Không gợi ý lệnh sản xuất, không có danh mục lệnh.
- Không đồng bộ tự động với Zalo; ảnh do người dùng upload.

## 14. Quy tắc làm việc với Long

- **Làm từng phần một**, chỉ code khi có prompt yêu cầu cụ thể. Không mở rộng sang phần khác.
- Không giả định. Thiếu thông tin thì liệt kê câu hỏi cụ thể rồi dừng.
- Không sửa migration Flyway đã apply; thêm migration mới từ V5.
- Mọi endpoint mới có `@ApiAccess` và mã quyền được seed bằng migration.
- Không dùng thuật ngữ lớn (microservices, distributed system, scalable...) trừ khi kiến trúc thực sự như vậy.
- Giữ nguyên cấu trúc package và quy ước đặt tên hiện có của project; đọc code hiện tại trước khi thêm.
