# UTE Connect — Đồ Án Cuối Kỳ Lập Trình Di Động (Android Java)

Ứng dụng mạng xã hội / diễn đàn cộng đồng cho sinh viên **HCMUTE** (20 màn hình theo thiết kế Figma), viết bằng **Android Java**, **Material 3**, **Navigation Component**, **Firebase (Auth & Firestore)** và **Cloudflare R2** (lưu ảnh).

> Chi tiết từng task (`T00`–`T11`), mã màn hình Figma (`Node ID`) và checklist hoàn thành xem tại **[TASKS.md](./TASKS.md)**.

---

## 1. Cách kéo project và chạy app (3 bước)

1. **Clone repo và chuyển sang nhánh `develop`**:
   ```bash
   git clone https://github.com/NguyenNguyen0210/ute-connect-android.git
   cd ute-connect-android
   git checkout develop
   ```
2. **Mở bằng Android Studio & dán cấu hình upload ảnh vào `local.properties`**:
   - Mở thư mục `ute-connect-android` trong Android Studio (chờ tự sinh `local.properties`).
   - Dán 2 dòng `R2_UPLOAD_ENDPOINT` và `R2_UPLOAD_API_KEY` (nhận từ TV1 qua tin nhắn) vào cuối file `local.properties`.
3. **Sync Gradle & Run** trên Android Emulator (`API 26+`):
   - App mặc định bật `SessionManager.DEV_BYPASS_AUTH = true`, tự đăng nhập demo và mở thẳng vào **`07 · Trang chủ`** cùng dữ liệu mẫu HCMUTE trên Firestore để bạn test ngay không cần chờ màn Đăng nhập.

---

## 2. Phần việc của Thành viên 2 (TV2)

Bạn phụ trách trọn gói **10 màn hình Mạng xã hội & Nội dung** (`07`–`15`, `17`), chia thành **6 task** trong [TASKS.md](./TASKS.md) (nên làm theo thứ tự từ trên xuống):

| Task | Màn hình phụ trách | Mức độ | Nhánh Git |
| :--- | :--- | :---: | :--- |
| **`T04`** | `07` Trang chủ (3 tab lọc) & `08` Chi tiết bài viết (upvote/bình luận) | **Bắt buộc** | `feat/T04-home-post-detail` |
| **`T05`** | `12` Tạo / sửa bài viết (chọn cộng đồng, tối đa 5 thẻ, đăng ảnh) | **Bắt buộc** | `feat/T05-create-post` |
| **`T06`** | `09` Khám phá cộng đồng & `10` Chi tiết cộng đồng (3 tab) | **Bắt buộc** | `feat/T06-communities` |
| **`T08`** | `15` Hồ sơ cá nhân (Bài viết / Bình luận) & `17` Bài đã lưu | **Bắt buộc** | `feat/T08-profile-saved` |
| **`T07`** | `11` Trang thẻ (`#IT002`) & `13` Tìm kiếm (+ lịch sử gần đây) | Mở rộng | `feat/T07-tag-search` |
| **`T09`** | `14` Thông báo (Tất cả / Chưa đọc / Đọc tất cả) | Mở rộng | `feat/T09-notifications` |

### Phạm vi code của bạn (để 2 người không bị conflict Git)
- **Chỉ code và chỉnh sửa trong**:
  - `app/src/main/java/com/ute/connect/feature/social/` *(đã tạo sẵn 10 Fragment khung)*
  - `app/src/main/res/values/strings_tv2.xml`
  - Các file layout XML của riêng 10 màn hình bạn (`fragment_home_feed.xml`, `fragment_post_detail.xml`, ...)
- **Không sửa**: `feature/account/`, `strings_tv1.xml`, `core/`, `nav_graph.xml` và `TASKS.md` (nếu cần thêm gì ở `core/` hoặc `nav_graph.xml`, nhắn TV1 thống nhất trước).

### Các lớp dùng chung trong `core/` đã viết sẵn cho bạn gọi luôn
- **Firestore**: `FirebaseService.getInstance().getFirestore()` (hằng số tên collection nằm sẵn ở `Constants.COL_*`, `Constants.SUB_*`).
- **Thông tin user hiện tại**: `SessionManager.getCurrentUid()`, `SessionManager.getCurrentDisplayName()`.
- **Card bài viết dùng chung**: `PostAdapter` + `item_post_card.xml` (dùng luôn cho màn `07`, `10`, `11`, `15`, `17`).
- **Upload ảnh bài viết lên Cloudflare R2**:
  ```java
  MediaStorageService.getInstance().uploadPostImage(requireContext(), imageUri, postId, callback);
  ```
- **Tiện ích & Model**: `Post`, `Comment`, `Community`, `Tag`, `NotificationItem`, `User`, `TimeUtils.formatRelativeTime(...)`.

---

## 3. Quy trình làm việc & nộp Pull Request trên GitHub

1. Chọn 1 task trong [TASKS.md](./TASKS.md) (bắt đầu từ `T04` hoặc `T06`) và tạo nhánh từ `develop`:
   ```bash
   git checkout develop
   git pull origin develop
   git checkout -b feat/T04-home-post-detail
   ```
2. Code theo đúng thiết kế Figma (xem `Figma Node ID` trong `TASKS.md`) và kiểm tra hết checklist **Tiêu chí hoàn thành**.
3. Đảm bảo build xanh (`./gradlew assembleDebug`), rồi commit và push nhánh của bạn:
   ```bash
   git add .
   git commit -m "feat(T04): implement HomeFeed and PostDetail"
   git push -u origin feat/T04-home-post-detail
   ```
4. Mở **Pull Request** trên GitHub từ nhánh `feat/Txx-...` → **`develop`** (đính kèm 1–2 ảnh chụp chạy trên Emulator) và nhắn TV1 review + merge.
5. Trước khi sang task mới, luôn chạy lại `git checkout develop && git pull origin develop` rồi mới tạo nhánh mới.
