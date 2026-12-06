package com.ute.connect.core.storage;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.ute.connect.BuildConfig;
import com.ute.connect.core.utils.Constants;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * [BASE - SHARED] Media upload service backed by Cloudflare R2 (via Cloudflare Worker proxy).
 * Used by TV1 (EditProfileFragment -> uploadAvatar) and TV2 (CreatePostFragment -> uploadPostImage).
 *
 * Configure R2_UPLOAD_ENDPOINT and R2_UPLOAD_API_KEY in local.properties (see docs/CLOUDFLARE_R2_SETUP.md).
 */
public final class MediaStorageService {

    public interface UploadCallback {
        void onSuccess(@NonNull String publicUrl);
        void onError(@NonNull String message);
    }

    private static final long MAX_AVATAR_BYTES = 5L * 1024 * 1024; // 5 MB
    private static final long MAX_POST_IMAGE_BYTES = 10L * 1024 * 1024; // 10 MB

    private static MediaStorageService instance;
    private final OkHttpClient httpClient;
    private final ExecutorService executor;
    private final Handler mainHandler;

    private MediaStorageService() {
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .build();
        this.executor = Executors.newFixedThreadPool(2);
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public static synchronized MediaStorageService getInstance() {
        if (instance == null) {
            instance = new MediaStorageService();
        }
        return instance;
    }

    public boolean isConfigured() {
        return BuildConfig.R2_UPLOAD_ENDPOINT != null
                && !BuildConfig.R2_UPLOAD_ENDPOINT.trim().isEmpty();
    }

    /**
     * [TV1] Uploads user avatar to Cloudflare R2 under avatars/{uid}_{uuid}.{ext}.
     */
    public void uploadAvatar(@NonNull Context context, @NonNull Uri imageUri,
                             @NonNull String uid, @NonNull UploadCallback callback) {
        String keyName = uid + "_" + UUID.randomUUID().toString().substring(0, 8);
        uploadImage(context.getApplicationContext(), imageUri, Constants.STORAGE_AVATARS,
                keyName, MAX_AVATAR_BYTES, callback);
    }

    /**
     * [TV2] Uploads post image to Cloudflare R2 under posts/{postId}_{uuid}.{ext}.
     */
    public void uploadPostImage(@NonNull Context context, @NonNull Uri imageUri,
                                @NonNull String postId, @NonNull UploadCallback callback) {
        String safePostId = (postId != null && !postId.trim().isEmpty()) ? postId : "draft";
        String keyName = safePostId + "_" + UUID.randomUUID().toString().substring(0, 8);
        uploadImage(context.getApplicationContext(), imageUri, Constants.STORAGE_POSTS,
                keyName, MAX_POST_IMAGE_BYTES, callback);
    }

    private void uploadImage(Context appContext, Uri imageUri, String folder,
                             String fileNameWithoutExt, long maxBytes, UploadCallback callback) {
        if (!isConfigured()) {
            postError(callback, "Chưa cấu hình Cloudflare R2 (R2_UPLOAD_ENDPOINT trong local.properties).");
            return;
        }

        executor.execute(() -> {
            try {
                ContentResolver resolver = appContext.getContentResolver();
                String mimeType = resolver.getType(imageUri);
                if (mimeType == null || !mimeType.startsWith("image/")) {
                    mimeType = "image/jpeg";
                }
                String ext = extensionFromMime(mimeType);
                byte[] bytes = readBytesWithLimit(resolver, imageUri, maxBytes);

                String baseUrl = BuildConfig.R2_UPLOAD_ENDPOINT.trim();
                if (baseUrl.endsWith("/")) {
                    baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
                }
                String uploadUrl = baseUrl + "/upload?folder=" + folder
                        + "&filename=" + fileNameWithoutExt + "." + ext;

                RequestBody body = RequestBody.create(bytes, MediaType.parse(mimeType));
                Request.Builder reqBuilder = new Request.Builder()
                        .url(uploadUrl)
                        .post(body)
                        .header("Content-Type", mimeType);

                if (BuildConfig.R2_UPLOAD_API_KEY != null && !BuildConfig.R2_UPLOAD_API_KEY.isEmpty()) {
                    reqBuilder.header("X-API-Key", BuildConfig.R2_UPLOAD_API_KEY);
                }

                try (Response response = httpClient.newCall(reqBuilder.build()).execute()) {
                    String respStr = response.body() != null ? response.body().string() : "";
                    if (!response.isSuccessful()) {
                        postError(callback, "Tải ảnh thất bại (HTTP " + response.code() + "): " + respStr);
                        return;
                    }
                    JSONObject json = new JSONObject(respStr);
                    String publicUrl = json.optString("url", "");
                    if (publicUrl.isEmpty()) {
                        postError(callback, "Phản hồi từ R2 Worker không có đường dẫn ảnh.");
                        return;
                    }
                    postSuccess(callback, publicUrl);
                }
            } catch (Exception e) {
                postError(callback, e.getMessage() != null ? e.getMessage() : "Lỗi tải ảnh lên Cloudflare R2.");
            }
        });
    }

    private static byte[] readBytesWithLimit(ContentResolver resolver, Uri uri, long maxBytes) throws IOException {
        try (InputStream is = resolver.openInputStream(uri)) {
            if (is == null) {
                throw new IOException("Không thể đọc file ảnh đã chọn.");
            }
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            long total = 0;
            int read;
            while ((read = is.read(chunk)) != -1) {
                total += read;
                if (total > maxBytes) {
                    long mb = maxBytes / (1024 * 1024);
                    throw new IOException("Ảnh vượt quá dung lượng tối đa (" + mb + " MB).");
                }
                buffer.write(chunk, 0, read);
            }
            return buffer.toByteArray();
        }
    }

    private static String extensionFromMime(String mimeType) {
        if ("image/png".equalsIgnoreCase(mimeType)) return "png";
        if ("image/webp".equalsIgnoreCase(mimeType)) return "webp";
        return "jpg";
    }

    private void postSuccess(UploadCallback callback, String url) {
        mainHandler.post(() -> callback.onSuccess(url));
    }

    private void postError(UploadCallback callback, String message) {
        mainHandler.post(() -> callback.onError(message));
    }
}
