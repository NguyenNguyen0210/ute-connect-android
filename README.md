# UTE Connect — Đồ Án Cuối Kỳ Lập Trình Di Động (Android Java + Firebase)

Ứng dụng mạng xã hội / diễn đàn cộng đồng dành cho sinh viên trường Đại học Sư phạm Kỹ thuật TP.HCM (**HCMUTE**), xây dựng theo 20 màn hình thiết kế trên Figma bằng **Android Java**, **Material Components 3**, **Jetpack Navigation Component** và **Firebase** (Authentication, Cloud Firestore, Storage).

> - Bảng phân công công việc, DoD & quy trình PR: **[TASKS.md](./TASKS.md)**
> - Hướng dẫn thiết lập Firebase, Rules, Indexes & Seed Data chi tiết: **[docs/FIREBASE_SETUP.md](./docs/FIREBASE_SETUP.md)**

---

## 1. Công nghệ & Kiến trúc
- **Ngôn ngữ**: Java 17 (Android XML + ViewBinding + Material 3)
- **Kiến trúc**: Single-Activity (`MainActivity`) + 20 Fragments + MVVM + Vertical Slice (Zero-Coupling)
- **Backend**: Firebase Authentication, Cloud Firestore, Firebase Storage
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

### Bước 2: Gắn cấu hình Firebase (`app/google-services.json`)
> Lưu ý: Base project **vẫn build xanh và chạy được bình thường** ngay cả khi chưa gắn `google-services.json`. Để bật dữ liệu Firestore/Auth thật:
1. Vào [Firebase Console](https://console.firebase.google.com/) → tạo project `ute-connect`.
2. Bật **Authentication (Email/Password)**, **Cloud Firestore** (region `asia-southeast1`), và **Storage**.
3. Đăng ký ứng dụng Android với Package name: **`com.ute.connect`**.
4. Tải file `google-services.json` và dán vào thư mục **`app/google-services.json`**.
5. Copy nội dung `firestore.rules` và `storage.rules` lên tab Rules tương ứng (hoặc dùng Test mode trong quá trình dev).
6. Mở **Project Settings → Users and permissions** để mời thành viên còn lại (quyền `Editor`).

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
