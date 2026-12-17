package com.ute.connect.feature.social.feed;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Lưu và quản lý lịch sử tìm kiếm gần đây cục bộ bằng SharedPreferences.
 */
public class SearchHistoryStore {

    private static final String PREFS_NAME = "ute_connect_search_prefs";
    private static final String KEY_HISTORY_JSON = "recent_queries_json";
    private static final String KEY_INITIALIZED = "history_initialized";
    private static final int MAX_HISTORY_ITEMS = 10;

    private static final List<String> DEFAULT_HISTORY = Arrays.asList(
            "Cấu trúc dữ liệu",
            "Kinh nghiệm thực tập",
            "Đăng ký môn học",
            "Đồ án Mobile",
            "Review giảng viên"
    );

    private final SharedPreferences prefs;

    public SearchHistoryStore(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        ensureInitialized();
    }

    private void ensureInitialized() {
        if (!prefs.getBoolean(KEY_INITIALIZED, false)) {
            saveList(DEFAULT_HISTORY);
            prefs.edit().putBoolean(KEY_INITIALIZED, true).apply();
        }
    }

    public List<String> getHistory() {
        List<String> result = new ArrayList<>();
        String json = prefs.getString(KEY_HISTORY_JSON, "[]");
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                String item = array.optString(i, "").trim();
                if (!item.isEmpty()) {
                    result.add(item);
                }
            }
        } catch (JSONException ignored) {
            // Trả về danh sách rỗng nếu JSON lỗi
        }
        return result;
    }

    public List<String> addQuery(String rawQuery) {
        String query = rawQuery != null ? rawQuery.trim() : "";
        List<String> current = getHistory();
        if (query.isEmpty()) return current;

        // Xóa bản trùng (không phân biệt hoa thường) rồi đưa lên đầu
        for (int i = current.size() - 1; i >= 0; i--) {
            if (current.get(i).equalsIgnoreCase(query)) {
                current.remove(i);
            }
        }
        current.add(0, query);
        if (current.size() > MAX_HISTORY_ITEMS) {
            current = new ArrayList<>(current.subList(0, MAX_HISTORY_ITEMS));
        }

        saveList(current);
        return current;
    }

    public void clearHistory() {
        saveList(new ArrayList<>());
        prefs.edit().putBoolean(KEY_INITIALIZED, true).apply();
    }

    private void saveList(List<String> items) {
        JSONArray array = new JSONArray();
        for (String item : items) {
            array.put(item);
        }
        prefs.edit().putString(KEY_HISTORY_JSON, array.toString()).apply();
    }
}
