<div align="center">
  <img src="app/src/main/res/drawable-nodpi/ic_ute_connect_logo.png" alt="Logo UTE Connect" width="90" />
  <h1>UTE Connect</h1>
  <p>Sinh viên HCMUTE có thể đặt câu hỏi theo môn học, trao đổi trong cộng đồng và lưu lại những bài viết hữu ích.</p>
  <p>
    <img src="https://img.shields.io/badge/Android-Min%20SDK%2026%20%7C%20Target%2035-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android SDK" />
    <img src="https://img.shields.io/badge/Java-17-ED8B00?style=flat-square&logo=openjdk&logoColor=white" alt="Java 17" />
    <img src="https://img.shields.io/badge/Backend-Firebase%20%2B%20Cloudflare%20R2-2563EB?style=flat-square&logo=firebase&logoColor=white" alt="Firebase and Cloudflare R2" />
  </p>
</div>

---

## Giao diện nổi bật

<table>
  <tr>
    <td align="center" width="33%">
      <a href="docs/screenshots/07-home-feed.png">
        <img src="docs/screenshots/07-home-feed.png" alt="Màn hình 07 - Bảng tin UTE Connect" width="240" />
      </a>
      <br />
      <strong>Bảng tin</strong><br />
      <sub>Lọc theo Dành cho bạn, Đang theo dõi và Mới nhất</sub>
    </td>
    <td align="center" width="33%">
      <a href="docs/screenshots/08-post-detail.png">
        <img src="docs/screenshots/08-post-detail.png" alt="Màn hình 08 - Chi tiết bài viết và bình luận lồng nhau" width="240" />
      </a>
      <br />
      <strong>Chi tiết bài viết</strong><br />
      <sub>Bình chọn, bình luận, trả lời lồng nhau và lưu bài</sub>
    </td>
    <td align="center" width="33%">
      <a href="docs/screenshots/09-communities.png">
        <img src="docs/screenshots/09-communities.png" alt="Màn hình 09 - Khám phá cộng đồng HCMUTE" width="240" />
      </a>
      <br />
      <strong>Khám phá cộng đồng</strong><br />
      <sub>Tìm kiếm và tham gia cộng đồng học tập theo chủ đề</sub>
    </td>
  </tr>
</table>

---

## Tính năng chính

- **Xác thực email sinh viên:** Đăng ký với email `@student.hcmute.edu.vn`, xác minh qua liên kết Firebase Authentication (`sendEmailVerification` / `reload`), quên mật khẩu, đặt lại mật khẩu và khởi tạo hồ sơ chọn khoa/cộng đồng.
- **Hỏi đáp và thảo luận theo cộng đồng:** Tạo bài viết dạng Hỏi đáp hoặc Thảo luận, gắn tối đa 5 thẻ môn học/chủ đề, hỗ trợ đính kèm ảnh và chỉnh sửa hoặc xóa bài của chính mình.
- **Tương tác bài viết đầy đủ:** Bình chọn upvote/downvote, bình luận gốc và trả lời lồng nhau, lưu bài viết để đọc lại, chia sẻ qua Android Sharesheet và báo cáo bài viết vi phạm.
- **Tìm kiếm và lọc theo thẻ môn học:** Tra cứu bài viết và thẻ theo từ khóa (hỗ trợ tiếng Việt không dấu), mở trang thẻ môn học để lọc riêng bài Thảo luận hoặc Hỏi đáp.
- **Thông báo và hồ sơ cá nhân:** Theo dõi thông báo mới/chưa đọc, đánh dấu đã đọc tất cả, quản lý bài viết, bình luận, bài đã lưu và cập nhật ảnh đại diện, thông tin cá nhân.
- **Cài đặt và bảo mật tài khoản:** Tùy chỉnh nhận thông báo, đổi mật khẩu khi đang đăng nhập, xem phiên thiết bị hiện tại và đọc nội quy cộng đồng.

---

## Thư viện ảnh 20 màn hình

<details>
<summary>Tài khoản và khởi tạo hồ sơ (01 – 06)</summary>

<br />

<table>
  <tr>
    <td align="center" width="33%">
      <a href="docs/screenshots/01-login.png"><img src="docs/screenshots/01-login.png" alt="01 Đăng nhập" width="220" /></a><br />
      <sub>01 · Đăng nhập</sub>
    </td>
    <td align="center" width="33%">
      <a href="docs/screenshots/02-register.png"><img src="docs/screenshots/02-register.png" alt="02 Đăng ký" width="220" /></a><br />
      <sub>02 · Đăng ký</sub>
    </td>
    <td align="center" width="33%">
      <a href="docs/screenshots/03-verify-email.png"><img src="docs/screenshots/03-verify-email.png" alt="03 Xác minh email" width="220" /></a><br />
      <sub>03 · Xác minh email qua liên kết</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <a href="docs/screenshots/04-forgot-password.png"><img src="docs/screenshots/04-forgot-password.png" alt="04 Quên mật khẩu" width="220" /></a><br />
      <sub>04 · Quên mật khẩu</sub>
    </td>
    <td align="center" width="33%">
      <a href="docs/screenshots/05-reset-password.png"><img src="docs/screenshots/05-reset-password.png" alt="05 Đặt lại mật khẩu" width="220" /></a><br />
      <sub>05 · Đặt lại mật khẩu</sub>
    </td>
    <td align="center" width="33%">
      <a href="docs/screenshots/06-onboarding.png"><img src="docs/screenshots/06-onboarding.png" alt="06 Khởi tạo hồ sơ" width="220" /></a><br />
      <sub>06 · Khởi tạo hồ sơ</sub>
    </td>
  </tr>
</table>

</details>

<details>
<summary>Khám phá và đăng bài (10 – 14)</summary>

<br />

<table>
  <tr>
    <td align="center" width="33%">
      <a href="docs/screenshots/10-community-detail.png"><img src="docs/screenshots/10-community-detail.png" alt="10 Chi tiết cộng đồng" width="220" /></a><br />
      <sub>10 · Chi tiết cộng đồng</sub>
    </td>
    <td align="center" width="33%">
      <a href="docs/screenshots/11-tag-detail.png"><img src="docs/screenshots/11-tag-detail.png" alt="11 Trang thẻ môn học" width="220" /></a><br />
      <sub>11 · Trang thẻ</sub>
    </td>
    <td align="center" width="33%">
      <a href="docs/screenshots/12-create-post.png"><img src="docs/screenshots/12-create-post.png" alt="12 Tạo bài viết" width="220" /></a><br />
      <sub>12 · Tạo / sửa bài viết</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <a href="docs/screenshots/13-search.png"><img src="docs/screenshots/13-search.png" alt="13 Tìm kiếm" width="220" /></a><br />
      <sub>13 · Tìm kiếm</sub>
    </td>
    <td align="center" width="33%">
      <a href="docs/screenshots/14-notifications.png"><img src="docs/screenshots/14-notifications.png" alt="14 Thông báo" width="220" /></a><br />
      <sub>14 · Thông báo</sub>
    </td>
  </tr>
</table>

</details>

<details>
<summary>Hồ sơ và cài đặt (15 – 20)</summary>

<br />

<table>
  <tr>
    <td align="center" width="33%">
      <a href="docs/screenshots/15-profile.png"><img src="docs/screenshots/15-profile.png" alt="15 Hồ sơ cá nhân" width="220" /></a><br />
      <sub>15 · Hồ sơ cá nhân</sub>
    </td>
    <td align="center" width="33%">
      <a href="docs/screenshots/16-edit-profile.png"><img src="docs/screenshots/16-edit-profile.png" alt="16 Chỉnh sửa hồ sơ" width="220" /></a><br />
      <sub>16 · Chỉnh sửa hồ sơ</sub>
    </td>
    <td align="center" width="33%">
      <a href="docs/screenshots/17-saved-posts.png"><img src="docs/screenshots/17-saved-posts.png" alt="17 Bài đã lưu" width="220" /></a><br />
      <sub>17 · Bài đã lưu</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <a href="docs/screenshots/18-settings.png"><img src="docs/screenshots/18-settings.png" alt="18 Cài đặt" width="220" /></a><br />
      <sub>18 · Cài đặt</sub>
    </td>
    <td align="center" width="33%">
      <a href="docs/screenshots/19-security.png"><img src="docs/screenshots/19-security.png" alt="19 Bảo mật tài khoản" width="220" /></a><br />
      <sub>19 · Bảo mật tài khoản</sub>
    </td>
    <td align="center" width="33%">
      <a href="docs/screenshots/20-legal.png"><img src="docs/screenshots/20-legal.png" alt="20 Nội quy và quyền riêng tư" width="220" /></a><br />
      <sub>20 · Nội quy và quyền riêng tư</sub>
    </td>
  </tr>
</table>

</details>

*Lưu ý: Ảnh chụp màn hình trên sử dụng dữ liệu minh họa trên môi trường kiểm thử cục bộ.*

---

## Công nghệ và kiến trúc

| Thành phần | Công nghệ sử dụng | Vai trò trong hệ thống |
|---|---|---|
| Ngôn ngữ & Giao diện | Java 17, XML, Material Components, ViewBinding | Xây dựng 20 màn hình theo giao diện Material 3 và ánh xạ view an toàn |
| Kiến trúc & Điều hướng | MVVM (`ViewModel`, `LiveData`), AndroidX Navigation | Tách biệt lớp hiển thị, trạng thái màn hình và điều hướng Single-Activity |
| Xác thực & Cơ sở dữ liệu | Firebase Authentication, Cloud Firestore, Firestore Rules | Quản lý đăng nhập, xác minh email qua liên kết và lưu trữ dữ liệu có phân quyền |
| Lưu trữ hình ảnh | Cloudflare Worker + Cloudflare R2 | Proxy upload ảnh đại diện và ảnh đính kèm bài viết qua HTTP |
| Mạng & Hiển thị ảnh | OkHttp, Glide | Gửi multipart upload tới R2 Worker và tải/cache ảnh mượt mà trên UI |

**Luồng dữ liệu:** `Fragment` quan sát `LiveData` từ `ViewModel` để cập nhật giao diện; mọi thao tác đọc/ghi dữ liệu đi qua lớp `Repository` làm việc với `FirebaseAuth`, `FirebaseFirestore` và `MediaStorageService`. Riêng hình ảnh bài viết và ảnh đại diện được tải lên Cloudflare R2 thông qua Cloudflare Worker, sau đó URL công khai được lưu vào document trên Cloud Firestore và bảo vệ bằng `firestore.rules`.

**Thư mục chính trong mã nguồn:**
- [`app/src/main/java/com/ute/connect/`](app/src/main/java/com/ute/connect/) — `MainActivity`, `UteConnectApp`, lớp `core/` (Firebase, R2, Session, Models) và hai module `feature/account/`, `feature/social/`.
- [`app/src/main/res/`](app/src/main/res/) — Layout XML, đồ họa vector, logo, chuỗi giao diện và `nav_graph.xml`.
- [`infra/r2-worker/`](infra/r2-worker/) — Mã nguồn Cloudflare Worker xử lý upload ảnh lên R2.
- [`firestore.rules`](firestore.rules) & [`firestore.indexes.json`](firestore.indexes.json) — Quy tắc bảo mật và chỉ mục truy vấn Cloud Firestore.

---

## Chạy ứng dụng

### Yêu cầu môi trường
- **Android Studio** (khuyến nghị bản hỗ trợ Gradle 9 / AGP mới) và **JDK 17**.
- **Android SDK:** `compileSdk 37`, `targetSdk 35`, `minSdk 26` (Android 8.0 trở lên).

### Cấu hình cục bộ trước khi build
- **Các file đã có sẵn trong Git:** toàn bộ mã nguồn Java/XML, `gradlew` / `gradlew.bat`, `firebase.json`, `firestore.rules`, `firestore.indexes.json`, `local.properties.example`, `.firebaserc.example` và `infra/r2-worker/`.
- **Các file cần cấp riêng trên máy local (không đưa lên Git):**
  1. **Cấu hình Firebase:** Tải `google-services.json` từ Firebase Console của project và đặt tại `app/google-services.json`.
  2. **Cấu hình SDK & Cloudflare R2 (`local.properties`):** Giữ nguyên dòng `sdk.dir` do Android Studio tự tạo trong `local.properties`, sau đó mở [`local.properties.example`](local.properties.example) và bổ sung hai biến `R2_UPLOAD_ENDPOINT` cùng `R2_UPLOAD_API_KEY` vào `local.properties` (không ghi đè mất `sdk.dir`). *Lưu ý: Tính năng upload ảnh bài viết và đổi ảnh đại diện cần cấu hình Cloudflare R2 hợp lệ; các luồng xác thực và Firestore vẫn chạy bình thường nếu chưa cấu hình R2.*

### Build, cài đặt và kiểm tra

**Windows (PowerShell):**
```powershell
git clone https://github.com/NguyenNguyen0210/ute-connect-android.git
cd ute-connect-android

.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:lintDebug
adb install -r .\app\build\outputs\apk\debug\app-debug.apk
```

**macOS / Linux:**
```bash
git clone https://github.com/NguyenNguyen0210/ute-connect-android.git
cd ute-connect-android

./gradlew :app:assembleDebug
./gradlew :app:lintDebug
adb install -r ./app/build/outputs/apk/debug/app-debug.apk
```

---

## Thông tin đồ án

- **Môn học:** Lập trình Di động — Trường Đại học Sư phạm Kỹ thuật TP.HCM (HCMUTE).
- **Nhóm thực hiện:** Nhóm 20 (tài liệu tiến độ lưu tại [`docs/BaoCaoTienDo_Nhom20.docx`](docs/BaoCaoTienDo_Nhom20.docx)).
