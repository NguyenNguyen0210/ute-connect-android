# UTE Connect — Đồ Án Cuối Kỳ Lập Trình Di Động (Android Java + Firebase + Cloudflare R2)

Ứng dụng mạng xã hội / diễn đàn cộng đồng dành cho sinh viên trường Đại học Sư phạm Kỹ thuật TP.HCM (**HCMUTE**), xây dựng theo 20 màn hình thiết kế trên Figma bằng **Android Java**, **Material Components 3**, **Jetpack Navigation Component**, **Firebase (Auth & Firestore — gói Spark miễn phí)** và **Cloudflare R2** (lưu ảnh miễn phí).

> **Xem bảng phân công task (`T00`–`T11`), Figma Node ID, phạm vi file và quy trình Pull Request tại [TASKS.md](./TASKS.md).**

---

## 1. Trạng thái hạ tầng (ĐÃ CẤU HÌNH SẴN — KHÔNG CẦN TẠO LẠI)

| Hạ tầng | Trạng thái | Ghi chú cho Thành viên 2 (TV2) |
| :--- | :---: | :--- |
| **Firebase (`ute-connect`)** | Đã sẵn sàng | `app/google-services.json`, Firestore `(default)` (`asia-southeast1`), `firestore.rules` và 9 indexes đã cấu hình & deploy sẵn. **Không cần tạo lại.** |
| **Cloudflare R2 (`ute-connect-media`)** | Đã sẵn sàng | Bucket R2 và Cloudflare Worker proxy đã deploy sẵn. **Không cần tạo bucket hay deploy Worker lại** — chỉ cần dán 2 dòng cấu hình TV1 gửi vào `local.properties`. |
| **Seed Data (`DemoDataSeeder`)** | Tự động | Tự nạp 6 cộng đồng, 6 thẻ, 6 bài viết, bình luận, bài đã lưu và thông báo mẫu ngay lần chạy đầu. |

---

## 2. Hướng dẫn chạy nhanh cho Thành viên 2 (3 bước)

### Bước 1: Clone repo & chuyển sang nhánh `develop`
```bash
git clone https://github.com/NguyenNguyen0210/ute-connect-android.git
cd ute-connect-android
git checkout develop
```

### Bước 2: Mở bằng Android Studio & thêm 2 dòng R2 vào `local.properties`
1. Mở thư mục `ute-connect-android` bằng **Android Studio** (Android Studio sẽ tự tạo `local.properties` chứa `sdk.dir=...`).
2. Mở file `local.properties` ở thư mục gốc và dán thêm 2 dòng `R2_UPLOAD_ENDPOINT` + `R2_UPLOAD_API_KEY` do **TV1 gửi riêng** *(file `local.properties` đã có trong `.gitignore`, không bị đẩy lên GitHub)*.
3. Bấm **Sync Project with Gradle Files** → bấm **Run** trên Android Emulator (`API 26+`).

### Bước 3: Kiểm tra chạy xanh & nhận task
- Ở giai đoạn dev song song (`T01`–`T10`), cờ `SessionManager.DEV_BYPASS_AUTH = true` giúp app mở thẳng vào **`07 · Trang chủ`** để **TV2** code và test độc lập toàn bộ 10 màn hình mà không cần chờ màn Đăng nhập.
- Đọc **[TASKS.md](./TASKS.md)**, chọn task có `Owner = TV2` (bắt đầu từ `T04` hoặc `T06`) và tạo nhánh riêng từ `develop`.

---

## 3. Kiến trúc & Cấu trúc thư mục chống conflict Git

```text
app/src/main/java/com/ute/connect/
├── MainActivity.java          # [BASE] Host 20 màn hình, BottomNavigationView & FAB (+)
├── UteConnectApp.java         # [BASE] Khởi tạo FirebaseService, SessionManager & DemoDataSeeder
├── core/                      # [BASE - ĐÓNG BĂNG SAU T00] Models, FirebaseService, MediaStorageService, SessionManager, PostAdapter, Utils
├── feature/account/           # [ĐỘC QUYỀN TV1] 10 màn hình: Auth (01-06), EditProfile (16), Settings/Security/Legal (18-20)
└── feature/social/            # [ĐỘC QUYỀN TV2] 10 màn hình: Feed/Detail/Create/Tag/Search (07,08,11,12,13), Communities (09,10), Notifications (14), Profile/Saved (15,17)
```

---

## 4. Quy trình làm việc nhóm qua GitHub
1. **Không commit trực tiếp lên `main` hay `develop`**.
2. Tạo nhánh theo mã task từ `develop`:
   ```bash
   git checkout develop
   git pull origin develop
   git checkout -b feat/T04-home-post-detail
   ```
3. Chỉ sửa code trong thư mục và file `strings_tvX.xml` của mình (`TV1`: `feature/account/` + `strings_tv1.xml`; `TV2`: `feature/social/` + `strings_tv2.xml`).
4. Commit theo quy chuẩn `feat(Txx): mô tả ngắn`, push nhánh và mở **Pull Request → `develop`** kèm checklist DoD + ảnh chụp Emulator.
5. **Không sửa `TASKS.md` trong nhánh `feat/Txx-...`** để tránh conflict; chỉ cập nhật trạng thái `DONE` trên GitHub Issues/Projects hoặc trực tiếp trên `develop` sau khi merge PR.

---

## 5. Tài liệu vận hành hạ tầng (chỉ dùng khi cần re-deploy hoặc đổi tài khoản)
> Lưu ý: Thành viên 2 **không cần** chạy các tài liệu dưới đây khi bắt đầu code — chỉ để tham khảo hoặc dùng khi TV1 cần deploy lại rules/indexes/worker.
- Vận hành Firebase (`firestore.rules`, `firestore.indexes.json`): [docs/FIREBASE_SETUP.md](./docs/FIREBASE_SETUP.md)
- Vận hành Cloudflare R2 Worker (`infra/r2-worker/`): [docs/CLOUDFLARE_R2_SETUP.md](./docs/CLOUDFLARE_R2_SETUP.md)
