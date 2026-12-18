# UTE Connect — Mạng xã hội học tập sinh viên HCMUTE

Ứng dụng Android cộng đồng hỏi đáp & chia sẻ tài liệu học tập dành cho sinh viên Trường Đại học Sư phạm Kỹ thuật TP.HCM (HCMUTE).

## Công nghệ sử dụng
- **Ngôn ngữ & Kiến trúc:** Java 17, XML (Material 3), MVVM (`ViewModel` + `LiveData`), Single-Activity + AndroidX Navigation Component (`20` màn hình).
- **Backend & Lưu trữ:**
  - **Firebase Authentication:** Đăng ký bằng email sinh viên (`@student.hcmute.edu.vn`), xác minh qua liên kết email (`sendEmailVerification` / `reload`), quên & đặt lại mật khẩu, đổi mật khẩu.
  - **Cloud Firestore:** Lưu trữ hồ sơ người dùng, cộng đồng, bài viết, bình luận/trả lời, bình chọn, bài đã lưu, thông báo, báo cáo vi phạm và phiên thiết bị kèm `firestore.rules` & `firestore.indexes.json`.
  - **Cloudflare R2 (`infra/r2-worker/`):** Worker upload ảnh đại diện và ảnh bài viết.

## Cấu trúc thư mục chính
```text
ute-connect-android/
├── app/
│   ├── build.gradle
│   ├── google-services.json          # Cấu hình Firebase (local)
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/ute/connect/
│       │   ├── MainActivity.java
│       │   ├── UteConnectApp.java
│       │   ├── core/                 # Firebase, R2 MediaStorage, Session, Models, Utils
│       │   └── feature/
│       │       ├── account/          # Auth, Onboarding, Edit Profile, Settings, Security, Legal
│       │       └── social/           # Home Feed, Post Detail, Create/Edit, Communities, Tag, Search, Notifications, Profile, Saved
│       └── res/                      # Layouts, Drawables, Navigation, Values
├── docs/                             # Tài liệu báo cáo tiến độ nhóm
├── infra/r2-worker/                  # Cloudflare Worker upload ảnh lên R2
├── firebase.json                     # Cấu hình Firestore Rules & Indexes
├── firestore.rules
├── firestore.indexes.json
└── build.gradle / settings.gradle
```

## Hướng dẫn cài đặt & build
1. Đặt file cấu hình `google-services.json` từ Firebase Console vào `app/google-services.json`.
2. Sao chép `local.properties.example` thành `local.properties` và điền `sdk.dir`, `R2_UPLOAD_ENDPOINT`, `R2_UPLOAD_API_KEY`.
3. Build & kiểm tra bằng Gradle Wrapper (JDK 17):
```powershell
.\gradlew.bat clean
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:lintDebug
```
4. Cài đặt lên thiết bị/Emulator:
```powershell
adb install -r .\app\build\outputs\apk\debug\app-debug.apk
```
