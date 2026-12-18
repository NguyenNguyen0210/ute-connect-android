# Bảng Phân Công Công Việc — UTE Connect (Nhóm 2 Thành Viên)

> **Figma thiết kế**: `UTE-Connect · 20 Mobile Wireframes` (`393 × 852`)
> **Kiến trúc chia việc**: Zero-Coupling Vertical Slice — **TV1 (10 màn hình + Base)** vs **TV2 (10 màn hình Social)**

## Thành viên & Phạm vi sở hữu (Chống Conflict Git)

| Thành viên | GitHub | Phạm vi thư mục độc quyền | File Strings riêng | Số màn hình |
| :--- | :--- | :--- | :--- | :---: |
| **TV1** | `@NguyenNguyen0210` | `feature/account/` | `res/values/strings_tv1.xml` | 10 màn (`01–06`, `16`, `18–20`) + Base `T00` |
| **TV2** | *(điền username TV2)* | `feature/social/` | `res/values/strings_tv2.xml` | 10 màn (`07–15`, `17`) |

### Quy ước trạng thái & Chống conflict `TASKS.md`
- `TODO`: Chưa bắt đầu
- `IN_PROGRESS`: Đang làm trên nhánh `feat/Txx-...`
- `REVIEW`: Đã mở Pull Request vào `develop`, chờ người còn lại review
- `DONE`: **Đã được review + build xanh + đã merge vào `develop`**
- **Quy tắc vàng**: Không sửa file `TASKS.md` bên trong nhánh `feat/Txx-...`. Quản lý trạng thái hằng ngày bằng **GitHub Issues / Projects** (hoặc chỉ người bấm Merge PR cập nhật `DONE` trực tiếp trên `develop` sau khi merge).

---

## Tổng quan 12 Task (`T00` – `T11`)

| ID | Công việc / Đầu ra | Owner | Phụ thuộc | Nhánh Git | Trạng thái |
| :--- | :--- | :---: | :---: | :--- | :---: |
| `T00` | Dựng Base Project, Design System, `nav_graph` 20 màn, `SessionManager`, `PostAdapter`, `DemoDataSeeder`, `README.md`, `TASKS.md` | TV1 | — | `main` & `develop` | `DONE` |
| `T01` | Màn `01` Đăng nhập, `02` Đăng ký, `06` Onboarding | TV1 | `T00` | `feat/T01-auth-onboarding` | `REVIEW` |
| `T02` | Màn `03` Xác minh email (OTP hybrid), `04` Quên MK, `05` Đặt lại MK | TV1 | `T01` | `feat/T02-verify-reset-pw` | `REVIEW` |
| `T03` | Màn `16` Chỉnh sửa hồ sơ (upload avatar Cloudflare R2) & `18` Cài đặt | TV1 | `T00` | `feat/T03-edit-profile-settings` | `REVIEW` |
| `T04` | Màn `07` Trang chủ (3 tab lọc) & `08` Chi tiết bài viết (upvote/comment/share/report) | TV2 | `T00` | `feat/T04-home-post-detail` | `DONE` |
| `T05` | Màn `12` Tạo / sửa bài viết (chọn cộng đồng, tối đa 5 thẻ, upload ảnh) | TV2 | `T04` | `feat/T05-create-post` | `DONE` |
| `T06` | Màn `09` Khám phá cộng đồng & `10` Chi tiết cộng đồng (3 tab) | TV2 | `T00` | `feat/T06-communities` | `REVIEW` |
| `T07` | Màn `11` Trang thẻ (`#IT002`) & `13` Tìm kiếm (+ lịch sử cục bộ) | TV2 | `T04` | `feat/T07-tag-search` | `REVIEW` |
| `T08` | Màn `15` Hồ sơ cá nhân (tab Bài viết / Bình luận) & `17` Bài đã lưu | TV2 | `T04` | `feat/T08-profile-saved` | `REVIEW` |
| `T09` | Màn `14` Thông báo (Tất cả / Chưa đọc / Đọc tất cả) | TV2 | `T04` | `feat/T09-notifications` | `REVIEW` |
| `T10` | Màn `19` Bảo mật tài khoản (2 BottomSheet) & `20` Nội quy | TV1 | `T03` | `feat/T10-security-legal` | `REVIEW` |
| `T11` | Tắt `DEV_BYPASS_AUTH`, test end-to-end 20 màn, fix bug, báo cáo & demo | TV1 + TV2 | `T01`–`T10` | `fix/T11-pre-defense-fixes` | `IN_PROGRESS` |

---

## Đặc tả chi tiết & Tiêu chí hoàn thành (DoD)

### T01 — Đăng nhập (01), Đăng ký (02) & Onboarding (06)
- **Owner**: TV1 · **Reviewer**: TV2
- **Figma Node ID**: `1:2` (Đăng nhập), `1:18` (Đăng ký), `1:81` (Onboarding)
- **Phạm vi file**: `feature/account/auth/`, `feature/account/data/AccountRepository.java`, `feature/account/viewmodel/AuthViewModel.java`, `res/layout/fragment_login.xml`, `fragment_register.xml`, `fragment_onboarding.xml`, `strings_tv1.xml`
- **Tiêu chí hoàn thành**:
  - [x] Đăng nhập bằng `FirebaseAuth.signInWithEmailAndPassword()`, hiển thị lỗi rõ ràng khi sai tài khoản/mạng.
  - [x] Đăng ký validate họ tên, email `@student.hcmute.edu.vn`, mật khẩu ≥ 6 ký tự, khớp xác nhận mật khẩu và tạo document `users/{uid}` trên Firestore.
  - [x] Onboarding cho phép chọn khoa/ngành (`Constants.FACULTIES`), chọn các cộng đồng đề xuất (đếm `Đã chọn x/3`), hỗ trợ nút *Bỏ qua*, lưu `onboardingCompleted = true` và điều hướng vào `homeFeedFragment`.
  - [x] Build xanh (`./gradlew assembleDebug`), không sửa file trong `feature/social/`.

### T02 — Xác minh email (03), Quên mật khẩu (04) & Đặt lại mật khẩu (05)
- **Owner**: TV1 · **Reviewer**: TV2
- **Figma Node ID**: `1:37` (Xác minh), `1:54` (Quên MK), `1:67` (Đặt lại MK)
- **Phạm vi file**: `feature/account/auth/`, `res/layout/fragment_verify_email.xml`, `fragment_forgot_password.xml`, `fragment_reset_password.xml`, `strings_tv1.xml`
- **Tiêu chí hoàn thành**:
  - [x] UI 6 ô OTP tự động nhảy focus, đồng hồ đếm ngược 60s gửi lại, hiển thị email đã ẩn (`ValidationUtils.maskEmail`), nút *Đổi email*.
  - [x] Hỗ trợ xác minh hybrid: gọi `sendEmailVerification()` thật **hoặc** nhập mã OTP 6 số lưu trên Firestore để tiện demo (tách biệt trạng thái `demoOtpVerified` và `emailVerified`).
  - [x] Quên mật khẩu gọi `sendPasswordResetEmail()`; Đặt lại mật khẩu hiển thị thanh độ mạnh mật khẩu theo `PasswordStrengthUtils` *(lưu ý: đổi mật khẩu bằng `oobCode` hợp lệ đã kiểm chứng trên Firebase Auth Emulator, chưa test với hộp thư thật)*.

### T03 — Chỉnh sửa hồ sơ (16) & Cài đặt (18)
- **Owner**: TV1 · **Reviewer**: TV2
- **Figma Node ID**: `1:468` (Sửa hồ sơ), `1:541` (Cài đặt)
- **Phạm vi file**: `feature/account/editprofile/`, `feature/account/settings/`, `res/layout/fragment_edit_profile.xml`, `fragment_settings.xml`, `bottom_sheet_notification_prefs.xml`, `strings_tv1.xml`
- **Tiêu chí hoàn thành**:
  - [x] Chọn ảnh đại diện từ thư viện, upload lên Cloudflare R2 qua `MediaStorageService.getInstance().uploadAvatar(...)` và lưu `avatarUrl` vào `users/{uid}`.
  - [x] Cập nhật tên hiển thị, giới thiệu, khoa/ngành và đồng bộ lên Firestore.
  - [x] Cài đặt điều hướng đủ sang Bảo mật (`19`), Bài đã lưu (`17`), Nội quy (`20`), mở BottomSheet tùy chọn thông báo và hộp thoại xác nhận *Đăng xuất*.

### T04 — Trang chủ (07) & Chi tiết bài viết (08)
- **Owner**: TV2 · **Reviewer**: TV1
- **Figma Node ID**: `1:103` (Trang chủ), `1:149` (Chi tiết bài viết)
- **Phạm vi file**: `feature/social/feed/`, `feature/social/data/PostRepository.java`, `feature/social/viewmodel/FeedViewModel.java`, `PostDetailViewModel.java`, `res/layout/fragment_home_feed.xml`, `fragment_post_detail.xml`, `item_comment.xml`, `strings_tv2.xml`
- **Tiêu chí hoàn thành**:
  - [x] Tái sử dụng `PostAdapter` từ `core/ui/`, lọc đúng 3 chip: *Dành cho bạn*, *Đang theo dõi*, *Mới nhất*; kéo xuống để refresh (`SwipeRefreshLayout`).
  - [x] Upvote/downvote cập nhật Firestore bằng Transaction (`posts/{postId}/votes/{uid}`), nút *Lưu* đồng bộ vào `users/{uid}/savedPosts/{postId}`.
  - [x] Chi tiết bài viết hiển thị đầy đủ nội dung, ảnh, menu `⋯` (sửa/xóa nếu là chủ bài, chia sẻ `ACTION_SEND`, báo cáo vi phạm lưu lên collection `reports` cho bài người khác), danh sách bình luận + trả lời + upvote bình luận.
  - [x] Có trạng thái loading, empty và lỗi mạng; build xanh (`./gradlew assembleDebug`), không sửa file trong `feature/account/`.

### T05 — Tạo / sửa bài viết (12)
- **Owner**: TV2 · **Reviewer**: TV1
- **Figma Node ID**: `1:314`
- **Phạm vi file**: `feature/social/feed/CreatePostFragment.java`, `res/layout/fragment_create_post.xml`, `strings_tv2.xml`
- **Tiêu chí hoàn thành**:
  - [x] Chọn cộng đồng, chọn loại bài (*Thảo luận* / *Hỏi đáp*), nhập tiêu đề & nội dung (validate không bỏ trống).
  - [x] Gắn tối đa 5 thẻ `#tag` (có gợi ý từ collection `tags`), cho phép xóa chip thẻ bằng `×`.
  - [x] Chọn ảnh đính kèm và upload lên Cloudflare R2 qua `MediaStorageService.getInstance().uploadPostImage(...)`; hỗ trợ mở ở chế độ chỉnh sửa khi truyền `editPostId`.

### T06 — Khám phá cộng đồng (09) & Chi tiết cộng đồng (10)
- **Owner**: TV2 · **Reviewer**: TV1
- **Figma Node ID**: `1:185` (Cộng đồng), `1:230` (Chi tiết cộng đồng)
- **Phạm vi file**: `feature/social/community/`, `feature/social/data/CommunityRepository.java`, `feature/social/viewmodel/CommunityViewModel.java`, `res/layout/fragment_communities.xml`, `fragment_community_detail.xml`, `item_community.xml`, `strings_tv2.xml`
- **Tiêu chí hoàn thành**:
  - [x] Tìm kiếm cộng đồng theo tên/mô tả realtime; nút toggle *Tham gia / Đã tham gia* cập nhật đồng thời `memberCount` và `users/{uid}.joinedCommunities`.
  - [x] Chi tiết cộng đồng hiển thị banner, số thành viên/bài viết, 3 tab (*Bài viết* dùng `PostAdapter`, *Giới thiệu*, *Thành viên*) và bấm FAB `+` truyền sẵn `communitySlug` sang màn Tạo bài.

### T07 — Trang thẻ (11) & Tìm kiếm (13)
- **Owner**: TV2 · **Reviewer**: TV1
- **Figma Node ID**: `1:273` (Trang thẻ), `1:348` (Tìm kiếm)
- **Phạm vi file**: `feature/social/feed/TagDetailFragment.java`, `SearchFragment.java`, `feature/social/data/TagRepository.java`, `res/layout/fragment_tag_detail.xml`, `fragment_search.xml`, `strings_tv2.xml`
- **Tiêu chí hoàn thành**:
  - [x] Trang thẻ hiển thị banner `#IT002`, nhãn *MÔN HỌC* & ghi chú xác thực nếu `isVerified = true`, lọc (*Tất cả / Thảo luận / Hỏi đáp*) và danh sách bài gắn thẻ.
  - [x] Tìm kiếm có nút xóa nhanh `×`, lọc (*Tất cả / Bài viết / Thẻ*), lưu lịch sử tìm kiếm gần đây bằng `SharedPreferences` và nút *Xóa lịch sử*.

### T08 — Hồ sơ cá nhân (15) & Bài đã lưu (17)
- **Owner**: TV2 · **Reviewer**: TV1
- **Figma Node ID**: `1:425` (Trang cá nhân), `1:501` (Bài đã lưu)
- **Phạm vi file**: `feature/social/profile/`, `feature/social/viewmodel/ProfileViewModel.java`, `res/layout/fragment_profile.xml`, `fragment_saved_posts.xml`, `strings_tv2.xml`
- **Tiêu chí hoàn thành**:
  - [x] Hồ sơ hiển thị avatar/tên/khoa/thống kê lấy từ `users/{SessionManager.getCurrentUid()}`, 2 tab (*Bài viết* dùng `PostAdapter` & *Bình luận*).
  - [x] Bấm *Sửa hồ sơ* điều hướng sang `editProfileFragment`, bấm icon *Cài đặt* điều hướng sang `settingsFragment`.
  - [x] Bài đã lưu hiển thị danh sách từ `users/{uid}/savedPosts` bằng `PostAdapter` và cho phép bỏ lưu tức thì.

### T09 — Thông báo (14)
- **Owner**: TV2 · **Reviewer**: TV1
- **Figma Node ID**: `1:386`
- **Phạm vi file**: `feature/social/notification/`, `feature/social/data/NotificationRepository.java`, `feature/social/viewmodel/NotificationViewModel.java`, `res/layout/fragment_notifications.xml`, `item_notification.xml`, `strings_tv2.xml`
- **Tiêu chí hoàn thành**:
  - [x] Lọc 2 tab *Tất cả* và *Chưa đọc*, hiển thị chấm xanh cho thông báo chưa đọc.
  - [x] Nút *Đọc tất cả* cập nhật hàng loạt `read = true` trên Firestore; bấm vào thông báo đánh dấu đã đọc và mở `PostDetailFragment`.

### T10 — Bảo mật tài khoản (19) & Nội quy cộng đồng (20)
- **Owner**: TV1 · **Reviewer**: TV2
- **Figma Node ID**: `1:578` (Bảo mật), `1:612` (Nội quy)
- **Phạm vi file**: `feature/account/settings/SecurityFragment.java`, `LegalFragment.java`, `res/layout/fragment_security.xml`, `fragment_legal.xml`, `bottom_sheet_change_password.xml`, `bottom_sheet_sessions.xml`, `strings_tv1.xml`
- **Tiêu chí hoàn thành**:
  - [x] BottomSheet *Đổi mật khẩu* (`reauthenticate` + `updatePassword`), hiển thị trạng thái xác minh email.
  - [x] BottomSheet *Phiên hiện tại* đọc `users/{uid}/sessions` và hộp thoại xác nhận *Đăng xuất thiết bị* *(đã kiểm chứng trên 1 thiết bị; chưa kiểm chứng đăng xuất chéo trên 2 thiết bị song song)*.
  - [x] Màn *Nội quy cộng đồng* hiển thị đủ 5 điều khoản, ngày cập nhật và thông tin liên hệ quản trị viên đúng Figma.

### T11 — Tích hợp cuối, Kiểm thử End-to-End & Bảo vệ
- **Owner**: TV1 + TV2
- **Tiêu chí hoàn thành**:
  - [x] Đổi `SessionManager.DEV_BYPASS_AUTH = false`, kiểm thử xuyên suốt từ màn `01` đến màn `20` trên Emulator (bao gồm R2 upload và báo cáo vi phạm lên Firestore sau khi deploy `firestore.rules`).
  - [ ] Merge `develop` → `main` xanh 100%, chuẩn bị slide và kịch bản demo cho 2 thành viên.
