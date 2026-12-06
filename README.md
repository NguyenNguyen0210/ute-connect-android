# UTE Connect — Mobile Community App for HCMUTE

![Platform](https://img.shields.io/badge/Platform-Android%20(API%2026%2B)-3DDC84?logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Language-Java%2017-ED8B00?logo=openjdk&logoColor=white)
![UI](https://img.shields.io/badge/UI-Material%203%20%2B%20ViewBinding-2563EB)
![Backend](https://img.shields.io/badge/Backend-Firebase%20Auth%20%26%20Firestore-FFCA28?logo=firebase&logoColor=black)
![Storage](https://img.shields.io/badge/Media-Cloudflare%20R2-F38020?logo=cloudflare&logoColor=white)

> **Đồ án cuối kỳ môn Lập trình Di động** — Ứng dụng mạng xã hội & diễn đàn cộng đồng dành riêng cho sinh viên Trường Đại học Sư phạm Kỹ thuật TP.HCM (**HCMUTE**), xây dựng trọn vẹn **20 màn hình mobile** theo thiết kế Figma với phong cách diễn đàn hiện đại (cộng đồng `c/ute-cntt`, upvote/downvote, bình luận lồng nhau, lưu bài viết, thẻ môn học xác thực `#IT002`).

---

## 1. Tính năng chính (20 màn hình)

- **Xác thực & Khởi tạo (`01`–`06`)**: Đăng nhập, Đăng ký tài khoản sinh viên, Xác minh email (OTP 6 ô + đếm ngược 60s), Quên mật khẩu, Đặt lại mật khẩu kèm đo độ mạnh, Cá nhân hóa bảng tin theo khoa/ngành & cộng đồng.
- **Bảng tin, Bài viết & Thẻ (`07`, `08`, `11`, `12`, `13`)**: Bảng tin 3 chế độ lọc (*Dành cho bạn*, *Đang theo dõi*, *Mới nhất*), Chi tiết bài viết (upvote/downvote Transaction, bình luận & trả lời), Trang thẻ môn học xác thực (`#IT002`), Tạo/sửa bài viết (tối đa 5 thẻ + đính kèm ảnh), Tìm kiếm đa bộ lọc kèm lịch sử cục bộ.
- **Cộng đồng & Thông báo (`09`, `10`, `14`)**: Khám phá & tham gia cộng đồng theo khoa/sở thích, Chi tiết cộng đồng 3 tab (*Bài viết / Giới thiệu / Thành viên*), Trung tâm thông báo (*Tất cả / Chưa đọc / Đọc tất cả*).
- **Hồ sơ, Cài đặt & Bảo mật (`15`–`20`)**: Trang cá nhân (tab *Bài viết / Bình luận*), Chỉnh sửa hồ sơ & ảnh đại diện, Bài viết đã lưu, Cài đặt ứng dụng, Bảo mật tài khoản (đổi mật khẩu & quản lý phiên thiết bị), Nội quy cộng đồng & quyền riêng tư.

---

## 2. Công nghệ & Kiến trúc

| Hạng mục | Công nghệ sử dụng |
| :--- | :--- |
| **Ngôn ngữ & SDK** | Java 17 · Android SDK (`minSdk 26`, `targetSdk 35`, `compileSdk 37`) |
| **Giao diện (UI)** | XML · Material Components 3 · ViewBinding · Glide |
| **Kiến trúc** | **MVVM + Vertical Slice (Zero-Coupling)** · Single-Activity (`MainActivity`) + Jetpack Navigation Component (`20 Fragments`) |
| **Xác thực & Cơ sở dữ liệu** | Firebase Authentication · Cloud Firestore (`asia-southeast1`) |
| **Lưu trữ ảnh (Media)** | Cloudflare R2 (`ute-connect-media`) thông qua Cloudflare Worker Proxy (`infra/r2-worker/`) + OkHttp 4 |

### Cấu trúc thư mục (tách biệt độc lập để 2 thành viên không conflict Git)

```text
app/src/main/java/com/ute/connect/
├── UteConnectApp.java         # Khởi tạo FirebaseService, SessionManager & DemoDataSeeder
├── MainActivity.java          # Single-Activity host: NavController (20 màn), BottomNavigationView & FAB (+)
├── core/                      # [DÙNG CHUNG - BASE] Khóa sau T00
│   ├── firebase/              # FirebaseService, DemoDataSeeder (dữ liệu mẫu HCMUTE)
│   ├── storage/               # MediaStorageService (upload avatar & ảnh bài viết lên Cloudflare R2)
│   ├── session/               # SessionManager (quản lý phiên + DEV_BYPASS_AUTH cho dev độc lập)
│   ├── model/                 # User, Post, Comment, Community, Tag, NotificationItem, UserSession
│   ├── ui/                    # PostAdapter (dùng chung cho 5 màn), BasePlaceholderFragment
│   └── utils/                 # Constants, TimeUtils, ValidationUtils, PasswordStrengthUtils
├── feature/
│   ├── account/               # [THÀNH VIÊN 1] 10 màn hình: auth/, editprofile/, settings/
│   └── social/                # [THÀNH VIÊN 2] 10 màn hình: feed/, community/, notification/, profile/
```

---

## 3. Phân công thành viên (Nhóm 2 người — Cân bằng 50/50)

Dự án áp dụng mô hình **Zero-Coupling Vertical Slice**: mỗi thành viên phụ trách trọn gói **XML + Fragment + ViewModel + Firestore** cho đúng lát cắt của mình, chỉ nối nhau qua 3 tuyến điều hướng đã khai báo sẵn trong `nav_graph.xml`.

> Xem đặc tả chi tiết từng task, `Figma Node ID`, phạm vi file và checklist **Tiêu chí hoàn thành (DoD)** tại **[TASKS.md](./TASKS.md)**.

### Tổng quan sở hữu code

| Thành viên | GitHub | Vai trò & Mảng phụ trách | Thư mục code độc quyền | File Strings riêng |
| :--- | :--- | :--- | :--- | :--- |
| **Thành viên 1 (TV1)** | `@NguyenNguyen0210` | Dựng Base (`T00`), Tài khoản, Xác thực, Onboarding, Sửa hồ sơ, Cài đặt & Bảo mật (**10 màn hình**) | `feature/account/` | `res/values/strings_tv1.xml` |
| **Thành viên 2 (TV2)** | *(điền username TV2)* | Bảng tin, Bài viết, Bình luận, Cộng đồng, Thẻ, Tìm kiếm, Thông báo, Hồ sơ & Đã lưu (**10 màn hình**) | `feature/social/` | `res/values/strings_tv2.xml` |

### Bảng phân chia công việc (`T00` – `T11`)

| Task | Nội dung & Màn hình | Phụ trách | Mức độ | Nhánh Git |
| :--- | :--- | :---: | :---: | :--- |
| `T00` | Base Project, Design System, `nav_graph` 20 màn, `core/`, Firebase & Cloudflare R2 | **TV1** | Bắt buộc | `main` / `develop` |
| `T01` | `01` Đăng nhập · `02` Đăng ký · `06` Khởi tạo hồ sơ (Onboarding) | **TV1** | Bắt buộc | `feat/T01-auth-onboarding` |
| `T02` | `03` Xác minh email (OTP) · `04` Quên mật khẩu · `05` Đặt lại mật khẩu | **TV1** | Mở rộng | `feat/T02-verify-reset-pw` |
| `T03` | `16` Chỉnh sửa hồ sơ (upload avatar R2) · `18` Cài đặt | **TV1** | Bắt buộc | `feat/T03-edit-profile-settings` |
| `T10` | `19` Bảo mật tài khoản (2 BottomSheet) · `20` Nội quy & quyền riêng tư | **TV1** | Mở rộng | `feat/T10-security-legal` |
| `T04` | `07` Trang chủ (3 tab lọc) · `08` Chi tiết bài viết (upvote & bình luận) | **TV2** | Bắt buộc | `feat/T04-home-post-detail` |
| `T05` | `12` Tạo / sửa bài viết (chọn cộng đồng, tối đa 5 thẻ, upload ảnh R2) | **TV2** | Bắt buộc | `feat/T05-create-post` |
| `T06` | `09` Khám phá cộng đồng · `10` Chi tiết cộng đồng (3 tab) | **TV2** | Bắt buộc | `feat/T06-communities` |
| `T07` | `11` Trang thẻ (`#IT002`) · `13` Tìm kiếm (+ lịch sử gần đây) | **TV2** | Mở rộng | `feat/T07-tag-search` |
| `T08` | `15` Hồ sơ cá nhân (Bài viết / Bình luận) · `17` Bài đã lưu | **TV2** | Bắt buộc | `feat/T08-profile-saved` |
| `T09` | `14` Thông báo (Tất cả / Chưa đọc / Đọc tất cả) | **TV2** | Mở rộng | `feat/T09-notifications` |
| `T11` | Tắt `DEV_BYPASS_AUTH`, kiểm thử End-to-End 20 màn, hoàn thiện & bảo vệ | **TV1 + TV2** | Bắt buộc | `chore/T11-integration-qa` |

---

## 4. Hướng dẫn cài đặt & chạy dự án (Quick Start)

1. **Clone repository và chuyển sang nhánh `develop`**:
   ```bash
   git clone https://github.com/NguyenNguyen0210/ute-connect-android.git
   cd ute-connect-android
   git checkout develop
   ```
2. **Mở project bằng Android Studio & thêm cấu hình upload ảnh vào `local.properties`**:
   - Mở thư mục `ute-connect-android` trong Android Studio (IDE sẽ tự tạo `local.properties` chứa `sdk.dir`).
   - Dán 2 dòng `R2_UPLOAD_ENDPOINT` và `R2_UPLOAD_API_KEY` (xem mẫu [local.properties.example](./local.properties.example), lấy giá trị thật từ TV1) vào cuối file `local.properties`.
3. **Sync Gradle & Run** trên Android Emulator (`API 26+`):
   - Trong giai đoạn phát triển song song (`T01`–`T10`), cờ `SessionManager.DEV_BYPASS_AUTH = true` giúp app mở thẳng vào **`07 · Trang chủ`** kèm dữ liệu mẫu HCMUTE trên Firestore để cả 2 thành viên phát triển và kiểm thử độc lập.
   - Đến giai đoạn tích hợp cuối (`T11`), đổi `DEV_BYPASS_AUTH = false` để kích hoạt đầy đủ luồng đăng nhập thật từ màn `01`.

---

## 5. Tra cứu nhanh các API dùng chung trong `core/`

| Thành phần | Cách gọi nhanh | Phục vụ |
| :--- | :--- | :--- |
| **Firebase Auth & Firestore** | `FirebaseService.getInstance().getAuth()` / `.getFirestore()` | TV1 & TV2 |
| **Phiên người dùng hiện tại** | `SessionManager.getCurrentUid()`, `.getCurrentDisplayName()`, `.signOut()` | TV1 & TV2 |
| **Upload Avatar lên R2** | `MediaStorageService.getInstance().uploadAvatar(ctx, uri, uid, cb)` | TV1 (`T03`) |
| **Upload Ảnh bài viết lên R2** | `MediaStorageService.getInstance().uploadPostImage(ctx, uri, postId, cb)` | TV2 (`T05`) |
| **Card bài viết dùng chung** | `PostAdapter` + `item_post_card.xml` | TV2 (`07`, `10`, `11`, `15`, `17`) |
| **Validate & Độ mạnh MK** | `ValidationUtils.*`, `PasswordStrengthUtils.evaluate(pw)` | TV1 (`T01`, `T02`, `T10`) |
| **Hằng số & Thời gian** | `Constants.COL_*`, `Constants.SUB_*`, `Constants.FACULTIES`, `TimeUtils.formatRelativeTime(ts)` | TV1 & TV2 |

---

## 6. Quy trình Git & Pull Request

- **Mô hình nhánh**:
  - `main`: Luôn build xanh (`./gradlew assembleDebug`), chỉ nhận merge từ `develop` sau mỗi mốc hoàn thiện.
  - `develop`: Nhánh tích hợp chung của 2 thành viên.
  - `feat/Txx-<ten-task>`: Nhánh phát triển riêng cho từng task (tách từ `develop`).
- **Các bước thực hiện 1 task**:
  ```bash
  git checkout develop
  git pull origin develop
  git checkout -b feat/T04-home-post-detail

  # ... code trong phạm vi thư mục của mình & kiểm tra build xanh ...
  ./gradlew assembleDebug

  git add .
  git commit -m "feat(T04): implement HomeFeed and PostDetail"
  git push -u origin feat/T04-home-post-detail
  ```
- **Quy tắc Pull Request & chống conflict**:
  - Mở PR từ `feat/Txx-...` → **`develop`**, tiêu đề dạng `[T04] Trang chủ (07) & Chi tiết bài viết (08)`, đính kèm checklist DoD đã tick và ảnh chụp Emulator để thành viên còn lại review & merge.
  - Mỗi thành viên chỉ sửa trong thư mục (`feature/account/` hoặc `feature/social/`) và file strings (`strings_tv1.xml` hoặc `strings_tv2.xml`) của mình.
  - Không sửa `TASKS.md` trong nhánh `feat/Txx-...`; chỉ cập nhật trạng thái `DONE` trên GitHub Issues/Projects hoặc trực tiếp trên `develop` sau khi merge PR.
