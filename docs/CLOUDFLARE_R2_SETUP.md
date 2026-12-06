# Tài Liệu Vận Hành Cloudflare R2 Lưu Ảnh — UTE Connect

> **TRẠNG THÁI: ĐÃ TẠO BUCKET & DEPLOY WORKER XONG BỞI TV1**
> - Bucket R2 **`ute-connect-media`** (APAC) và Worker proxy `ute-connect-r2-worker` **đã hoạt động sẵn**.
> - **Thành viên 2 (TV2) KHÔNG cần tạo bucket hay deploy lại Worker** — chỉ cần dán 2 dòng `R2_UPLOAD_ENDPOINT` và `R2_UPLOAD_API_KEY` (TV1 gửi riêng) vào `local.properties` theo [README.md](../README.md).
> - Tài liệu này chỉ dùng để tham khảo kiến trúc hoặc khi TV1 cần cập nhật/deploy lại Worker tại [infra/r2-worker/](../infra/r2-worker/).

---

## Kiến trúc tải ảnh
1. App Android gọi `MediaStorageService.getInstance().uploadAvatar(...)` (TV1) hoặc `uploadPostImage(...)` (TV2).
2. `MediaStorageService` gửi HTTP `POST /upload?folder=avatars|posts` kèm header `X-API-Key` tới **Cloudflare Worker**.
3. Worker kiểm tra API key, định dạng `image/*`, dung lượng ≤ 10 MB, lưu trực tiếp vào bucket R2 `ute-connect-media` và trả về JSON `{ "url": "https://<worker>/files/..." }`.
4. App lưu URL đó vào Firestore (`users/{uid}.avatarUrl` hoặc `posts/{postId}.imageUrl`) và hiển thị bằng **Glide**.

> **Ưu điểm bảo mật**: Không bao giờ nhúng R2 Secret Access Key vào mã nguồn Android / APK.

---

## Bước 1: Tạo Bucket R2 trên Cloudflare
1. Đăng nhập [Cloudflare Dashboard](https://dash.cloudflare.com/) → vào mục **R2 Object Storage**.
2. Bấm **Create bucket** → đặt tên **`ute-connect-media`** → chọn vùng **APAC (Asia-Pacific)** → **Create bucket**.

---

## Bước 2: Deploy Cloudflare Worker (chọn Cách A hoặc Cách B)

### Cách A — Nhanh bằng Wrangler CLI (khuyên dùng)
```powershell
cd infra/r2-worker
npm install
copy wrangler.toml.example wrangler.toml
npx wrangler login
npx wrangler secret put UPLOAD_API_KEY
# Nhập 1 chuỗi bí mật bất kỳ cho nhóm (vd: ute-connect-dev-secret-2026)
npm run deploy
```
Sau khi deploy xong, terminal sẽ in ra URL Worker dạng:
`https://ute-connect-r2-worker.<subdomain>.workers.dev`

### Cách B — Không cài Node.js (dán trực tiếp trên Cloudflare Dashboard)
1. Vào **Workers & Pages → Create → Create Worker** → đặt tên `ute-connect-r2-worker` → **Deploy**.
2. Bấm **Edit code** → copy toàn bộ nội dung [infra/r2-worker/src/index.js](../infra/r2-worker/src/index.js) dán vào → **Deploy**.
3. Vào **Settings → Bindings → Add → R2 bucket**:
   - **Variable name**: `UTE_BUCKET`
   - **R2 bucket**: `ute-connect-media`
4. Vào **Settings → Variables and Secrets → Add → Secret**:
   - **Variable name**: `UPLOAD_API_KEY`
   - **Value**: chuỗi bí mật chung của nhóm.

---

## Bước 3: Cấu Hình Vào App Android (`local.properties`)
Mở file `local.properties` ở thư mục gốc repo (file này đã nằm trong `.gitignore`, **không** bị đẩy lên GitHub) và thêm 2 dòng:

```properties
R2_UPLOAD_ENDPOINT=https://ute-connect-r2-worker.<subdomain>.workers.dev
R2_UPLOAD_API_KEY=<chuỗi-UPLOAD_API_KEY-bạn-đặt-ở-Bước-2>
```

Sau đó bấm **Sync Project with Gradle Files** trong Android Studio. Gửi 2 dòng cấu hình này riêng cho Thành viên 2 dán vào `local.properties` của bạn kia.

---

## Bước 4: Kiểm Tra Nhanh (Test Upload Bằng `curl`)
```powershell
curl.exe -X POST "https://ute-connect-r2-worker.<subdomain>.workers.dev/upload?folder=posts&filename=test.jpg" `
  -H "Content-Type: image/jpeg" `
  -H "X-API-Key: <UPLOAD_API_KEY>" `
  --data-binary "@sample.jpg"
```
Nếu trả về HTTP `201` kèm `{ "url": "https://.../files/posts/test.jpg" }` và mở link đó trên trình duyệt thấy ảnh → Cloudflare R2 đã hoạt động 100%!
