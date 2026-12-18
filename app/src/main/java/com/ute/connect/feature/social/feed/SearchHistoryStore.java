package com.ute.connect.feature.social.feed;

import android.content.Context;
import android.content.SharedPreferences;

import com.ute.connect.core.session.SessionManager;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

/**
 * Lưu và quản lý lịch sử tìm kiếm gần đây cục bộ theo từng tài khoản (UID).
 */
public class SearchHistoryStore {

    private static final String PREFS_NAME = "ute_connect_search_prefs";
    private static final String KEY_HISTORY_PREFIX = "recent_queries_json_";
    private static final int MAX_HISTORY_ITEMS = 10;

    private final SharedPreferences prefs;

    public SearchHistoryStore(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static String buildHistoryKey(String uid) {
        if (uid == null || uid.trim().isEmpty()) {
            return null;
        }
        return KEY_HISTORY_PREFIX + uid.trim();
    }

    public List<String> getHistory() {
        return getHistory(SessionManager.getCurrentUid());
    }

    public List<String> getHistory(String uid) {
        List<String> result = new ArrayList<>();
        String key = buildHistoryKey(uid);
        if (key == null) {
            return result;
        }
        String json = prefs.getString(key, "[]");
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
        return addQuery(SessionManager.getCurrentUid(), rawQuery);
    }

    public List<String> addQuery(String uid, String rawQuery) {
        String key = buildHistoryKey(uid);
        String query = rawQuery != null ? rawQuery.trim() : "";
        List<String> current = getHistory(uid);
        if (key == null || query.isEmpty()) return current;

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

        saveList(key, current);
        return current;
    }

    public void clearHistory() {
        clearHistory(SessionManager.getCurrentUid());
    }

    public void clearHistory(String uid) {
        String key = buildHistoryKey(uid);
        if (key == null) return;
        saveList(key, new ArrayList<>());
    }

    private void saveList(String key, List<String> items) {
        JSONArray array = new JSONArray();
        for (String item : items) {
            array.put(item);
        }
        prefs.edit().putString(key, array.toString()).apply();
    }
}
