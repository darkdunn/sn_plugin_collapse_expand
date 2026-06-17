package com.sn_plugin_collapse_expand;

import android.graphics.Point;
import android.util.Log;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Iterator;
import java.util.Map;

public class Utils {

    private final static String TAG = "Utils";

    /**
     * 将 JSONObject 转换为 Map（通用方法）
     * @param jsonObject 源 JSONObject
     * @param map 目标 Map，key 为字符串，value 为 Object
     */
    public static <K, V> void json2Map(JSONObject jsonObject, Map<K, V> map, Class<K> keyType) {
        if (jsonObject == null || map == null) {
            Log.w(TAG, "json2Map: jsonObject or map is null");
            return;
        }

        try {
            Iterator<String> keys = jsonObject.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                try {
                    Object value = jsonObject.get(key);

                    // 特殊处理 Point 对象：如果 value 是 JSONObject 且包含 x 和 y，则转换为 Point
                    if (value instanceof JSONObject) {
                        JSONObject valueJson = (JSONObject) value;
                        if (valueJson.has("x") && valueJson.has("y")) {
                            int x = valueJson.getInt("x");
                            int y = valueJson.getInt("y");
                            value = new Point(x, y);
                        }
                    }

                    V convertedValue = (V) value;
                    K convertedKey = convertKey(key, keyType);
                    if (convertedKey != null) {
                        map.put(convertedKey, convertedValue);
                    }
                } catch (ClassCastException e) {
                    Log.w(TAG, "json2Map: value type mismatch for key: " + key);
                }
            }
        } catch (JSONException e) {
            Log.e(TAG, "json2Map error: " + e.getMessage(), e);
        }
    }

    /**
     * 转换 key 类型的辅助方法
     */
    @SuppressWarnings("unchecked")
    private static <K> K convertKey(String key, Class<K> keyType) {
        try {
            if (keyType == Integer.class) {
                return (K) Integer.valueOf(key);
            } else if (keyType == Long.class) {
                return (K) Long.valueOf(key);
            } else if (keyType == String.class) {
                return (K) key;
            } else if (keyType == Double.class) {
                return (K) Double.valueOf(key);
            } else {
                Log.w(TAG, "convertKey: unsupported key type: " + keyType.getSimpleName());
                return null;
            }
        } catch (NumberFormatException e) {
            Log.w(TAG, "convertKey: invalid format for key: " + key);
            return null;
        }
    }

    /**
     * 将 Map 转换为 JSONObject（通用方法）
     * @param map 源 Map
     * @param jsonObject 目标 JSONObject
     */
    public static <K, V> void map2Json(Map<K, V> map, JSONObject jsonObject) {
        if (map == null || jsonObject == null) {
            Log.w(TAG, "map2Json: map or jsonObject is null");
            return;
        }

        try {
            for (Map.Entry<K, V> entry : map.entrySet()) {
                try {
                    String key = entry.getKey() != null ? entry.getKey().toString() : "";
                    Object value = entry.getValue();

                    // 特殊处理 Point 对象
                    if (value instanceof Point) {
                        Point point = (Point) value;
                        JSONObject pointJson = new JSONObject();
                        pointJson.put("x", point.x);
                        pointJson.put("y", point.y);
                        jsonObject.put(key, pointJson);
                    } else {
                        jsonObject.put(key, value);
                    }
                } catch (JSONException e) {
                    Log.w(TAG, "map2Json: failed to put value for key: " + entry.getKey());
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "map2Json error: " + e.getMessage(), e);
        }
    }


}
