# UTE Connect — Đồ Án Cuối Kỳ Lập Trình Di Động (Android Java + Firebase)

Ứng dụng mạng xã hội / diễn đàn cộng đồng dành cho sinh viên trường Đại học Sư phạm Kỹ thuật TP.HCM (**HCMUTE**), xây dựng theo 20 màn hình thiết kế trên Figma bằng **Android Java**, **Material Components 3**, **Jetpack Navigation Component**, **Firebase (Auth & Firestore — gói Spark miễn phí)** và **Cloudflare R2** (lưu ảnh miễn phí).

> - Bảng phân công công việc, DoD & quy trình PR: **[TASKS.md](./TASKS.md)**
> - Hướng dẫn thiết lập Firebase (Auth, Firestore, Rules, Indexes & Seed Data): **[docs/FIREBASE_SETUP.md](./docs/FIREBASE_SETUP.md)**
> - Hướng dẫn thiết lập Cloudflare R2 (lưu ảnh avatar & bài viết miễn phí): **[docs/CLOUDFLARE_R2_SETUP.md](./docs/CLOUDFLARE_R2_SETUP.md)**

---

## 1. Công nghệ & Kiến trúc
- **Ngôn ngữ**: Java 17 (Android XML + ViewBinding + Material 3)
- **Kiến trúc**: Single-Activity (`MainActivity`) + 20 Fragments + MVVM + Vertical Slice (Zero-Coupling)
- **Backend**: Firebase Authentication + Cloud Firestore (Spark miễn phí)
- **Lưu trữ ảnh**: Cloudflare R2 thông qua Cloudflare Worker ([infra/r2-worker/](./infra/r2-worker/)) + OkHttp (`MediaStorageService`)
- **Tải ảnh**: Glide

### Cấu trúc thư mục chống conflict Git
```text
app/src/main/java/com/ute/connect/
├── MainActivity.java          # [BASE] Host 20 màn hình, BottomNavigationView & FAB (+)
├── UteConnectApp.java         # [BASE] Khởi tạo FirebaseService & DemoDataSeeder
├── core/                      # [BASE - ĐÓNG BĂNG SAU T00] Models, FirebaseService, SessionManager, PostAdapter, Utils
├── feature/account/           # [ĐỘC QUYỀN TV1] 10 màn hình: Auth (01-06), EditProfile (16), Settings/Security/Legal (18-20)
└── feature/social/            # [ĐỘC QUYỀN TV2] 10 màn hình: Feed/Detail/Create/Tag/Search (07,08,11,12,13), Communities (09,10), Notifications (14), Profile/Saved (15,17)
```

---

## 2. Hướng dẫn cài đặt & chạy dự án

### Bước 1: Clone & chuyển sang nhánh `develop`
```bash
git clone https://github.com/NguyenNguyen0210/ute-connect-android.git
cd ute-connect-android
git checkout develop
```

### Bước 2: Gắn cấu hình Firebase & Cloudflare R2
> Lưu ý: Base project **vẫn build xanh và chạy được bình thường** ngay cả khi chưa gắn `google-services.json` hay R2.
1. Làm theo **[docs/FIREBASE_SETUP.md](./docs/FIREBASE_SETUP.md)** để bật **Authentication + Firestore** (gói miễn phí Spark), dán `app/google-services.json` và deploy rules/indexes.
2. Làm theo **[docs/CLOUDFLARE_R2_SETUP.md](./docs/CLOUDFLARE_R2_SETUP.md)** để tạo bucket R2 + deploy Worker và điền `R2_UPLOAD_ENDPOINT`, `R2_UPLOAD_API_KEY` vào `local.properties` (xem mẫu [local.properties.example](./local.properties.example)).

### Bước 3: Mở bằng Android Studio & Run
- Mở thư mục `ute-connect-android` bằng Android Studio → chờ Gradle Sync hoàn tất → bấm **Run** trên Android Emulator (`API 26+`).
- Ở giai đoạn dev song song (`T01`–`T10`), cờ `SessionManager.DEV_BYPASS_AUTH = true` cho phép mở thẳng vào `07 · Trang chủ` với tài khoản demo để **TV2** test độc lập mà không cần chờ màn Đăng nhập. Khi ghép cuối (`T11`), đổi về `false`.

---

## 3. Quy trình làm việc nhóm qua GitHub
1. **Không commit trực tiếp lên `main` hay `develop`**.
2. Xem mã task của mình trong [TASKS.md](./TASKS.md), tạo nhánh từ `develop`:
   ```bash
   git checkout develop
   git pull origin develop
   git checkout -b feat/T04-home-post-detail
   ```
3. Chỉ sửa code trong thư mục và file `strings_tvX.xml` của mình (`TV1`: `feature/account/` + `strings_tv1.xml`; `TV2`: `feature/social/` + `strings_tv2.xml`).
4. Commit theo quy chuẩn `feat(Txx): mô tả ngắn`, push nhánh và mở **Pull Request → `develop`** kèm checklist DoD + ảnh chụp Emulator.
5. **Không sửa `TASKS.md` trong nhánh `feat/Txx-...`** để tránh conflict; chỉ cập nhật trạng thái `DONE` trên GitHub Issues/Projects hoặc trực tiếp trên `develop` sau khi merge PR.
