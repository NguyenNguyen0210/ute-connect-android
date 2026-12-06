# Tài Liệu Vận Hành Hạ Tầng Firebase — UTE Connect (Gói Miễn Phí Spark)

> **TRẠNG THÁI: ĐÃ THIẾT LẬP & DEPLOY XONG BỞI TV1**
> - Project Firebase **`ute-connect`**, file `app/google-services.json`, Cloud Firestore `(default)` (`asia-southeast1`), `firestore.rules` và 9 indexes **đã được cấu hình sẵn trong repo**.
> - **Thành viên 2 (TV2) KHÔNG cần làm theo các bước tạo mới bên dưới** — chỉ cần làm theo 3 bước chạy nhanh trong [README.md](../README.md).
> - Tài liệu này chỉ dùng để lưu trữ hoặc khi cần deploy lại `firestore.rules` / `firestore.indexes.json` hoặc dựng mới trên tài khoản khác.

---

## Bước 1: Tạo Firebase Project & Bật 2 Dịch Vụ (Miễn Phí)
1. Truy cập [Firebase Console](https://console.firebase.google.com/) → **Add project** → đặt tên `ute-connect` (tắt Google Analytics cho gọn).
2. Vào menu **Build** bên trái và bật:
   - **Authentication → Get started → Sign-in method**:
     - Bật **Email/Password** (cho luồng thật của TV1).
     - Bật **Anonymous** *(quan trọng cho giai đoạn dev `DEV_BYPASS_AUTH = true`, giúp TV2 ghi/đọc Firestore không bị lỗi `PERMISSION_DENIED` khi chưa có màn Login; đến Task `T11` có thể tắt đi)*.
   - **Firestore Database → Create database**:
     - Chọn location **`asia-southeast1` (Singapore)** để tốc độ tại Việt Nam nhanh nhất.
     - Chọn **Start in production mode** (sẽ deploy `firestore.rules` ở Bước 3).
   - *(Không cần bật Firebase Storage vì dự án dùng Cloudflare R2 miễn phí).*

---

## Bước 2: Đăng Ký Ứng Dụng Android & Tải `google-services.json`
1. Tại trang tổng quan Project → bấm biểu tượng **Android**.
2. Điền thông tin:
   - **Android package name**: `com.ute.connect` *(bắt buộc chính xác)*
   - **App nickname**: `UTE Connect`
   - **Debug signing certificate SHA-1** *(khuyên thêm)*: chạy lệnh sau tại thư mục gốc repo để lấy SHA-1 của máy:
     ```powershell
     .\gradlew.bat signingReport
     ```
3. Tải file **`google-services.json`** và đặt vào **`app/google-services.json`** *(đã có sẵn trong repo Private)*.
4. Chạy **Gradle Sync** trong Android Studio — `app/build.gradle` sẽ tự động áp dụng plugin `com.google.gms.google-services` ngay khi thấy file này.

> **Chia sẻ cho Thành viên 2**:
> - Vào **Project Settings → Users and permissions → Add member** → nhập Gmail của TV2 (quyền **Editor**) để TV2 xem được dữ liệu Firestore/Auth.
> - Nếu repo GitHub là **Private**, TV1 có thể commit `app/google-services.json` lên nhánh `develop` để TV2 clone về chạy ngay. Nếu repo **Public**, giữ `app/google-services.json` trong `.gitignore` và gửi file trực tiếp cho TV2.

---

## Bước 3: Deploy Firestore Rules & Composite Indexes

Repo đã chuẩn bị sẵn các file hạ tầng chuẩn Firebase CLI:
- [firebase.json](../firebase.json)
- [firestore.rules](../firestore.rules)
- [firestore.indexes.json](../firestore.indexes.json) *(9 indexes cho lọc bài viết theo cộng đồng, thẻ `#tag`, loại bài, thông báo chưa đọc, và collection-group bình luận)*

### Cách A — Nhanh nhất bằng Firebase CLI (khuyên dùng)
```powershell
npm install -g firebase-tools
firebase login
copy .firebaserc.example .firebaserc
# Mở .firebaserc và thay YOUR_FIREBASE_PROJECT_ID bằng Project ID thật trên Firebase Console
firebase deploy --only firestore
```

### Cách B — Không dùng CLI (copy tay trên Firebase Console)
1. Vào **Firestore Database → Rules** → dán toàn bộ nội dung [firestore.rules](../firestore.rules) → **Publish**.
2. Khi app chạy các truy vấn lọc phức tạp lần đầu, nếu thấy logcat báo link tạo index, bấm vào link đó trên Firebase Console (hoặc dùng Cách A để tạo 1 lần toàn bộ 9 indexes).

---

## Bước 4: Kiểm Tra Tự Động Seed Data (`DemoDataSeeder`)

Ngay lần đầu tiên chạy app trên Android Emulator (sau khi đã đặt `app/google-services.json` và bật **Anonymous Auth**):
1. `UteConnectApp` gọi `SessionManager.ensureDevSessionReady(DemoDataSeeder::seedIfEmpty)`.
2. Nếu collection `communities` đang trống, `DemoDataSeeder` tự động nạp 1 batch hoàn chỉnh vào Cloud Firestore:
   - **6 cộng đồng**: `ute-cntt`, `goc-hoc-tap`, `tan-sinh-vien`, `doi-song-ute`, `ky-thuat`, `cau-lac-bo`.
   - **6 thẻ**: `#it002` (đã xác thực môn học), `#co-so-du-lieu`, `#mobile`, `#android-java`, `#asp-net-core`, `#on-tap`.
   - **6 bài viết mẫu** đủ 2 loại `QA` & `DISCUSSION` trải đều các cộng đồng/thẻ.
   - **4 bình luận** (có trả lời lồng nhau trên `post_seed_01`).
   - **Hồ sơ user hiện tại + 2 bài đã lưu + 4 thông báo (2 chưa đọc, 2 đã đọc) + 1 phiên thiết bị hoạt động**.
3. Mở **Firebase Console → Firestore Database → Data** xác nhận đã xuất hiện đủ các collection `communities`, `tags`, `posts`, `users` → hạ tầng sẵn sàng 100% cho cả 2 thành viên!

---

## Bước 5: Chuyển Sang Chế Độ Production Cuối Đồ Án (Task `T11`)
1. Mở [SessionManager.java](../app/src/main/java/com/ute/connect/core/session/SessionManager.java) và đổi:
   ```java
   public static final boolean DEV_BYPASS_AUTH = false;
   ```
2. Tắt **Anonymous** trong Firebase Console → Authentication → Sign-in method (chỉ giữ **Email/Password**).
3. Kiểm tra lại toàn bộ luồng Đăng ký → Xác minh email → Onboarding → Trang chủ → Đăng xuất.
