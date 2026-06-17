package com.sn_plugin_collapse_expand;

import android.graphics.Point;
import android.graphics.Rect;
import android.nfc.Tag;
import android.os.Build;
import android.os.Parcel;
import android.text.TextUtils;
import android.util.Base64;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import com.facebook.react.bridge.Promise;
import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.bridge.ReactContextBaseJavaModule;
import com.facebook.react.bridge.ReactMethod;
import com.facebook.react.module.annotations.ReactModule;
import com.facebook.react.turbomodule.core.interfaces.TurboModule;
import com.ratta.supernote.plugincommon.data.common.trail.Element;
import com.ratta.supernote.plugincommon.data.common.trail.Geometry;
import com.ratta.supernote.pluginlib.api.HostCommonAPI;
import com.ratta.supernote.pluginlib.core.PluginAppAPI;
import com.ratta.supernote.pluginlib.modules.PluginModule;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@ReactModule(name = CollapseExpandModule.NAME)
public class CollapseExpandModule extends ReactContextBaseJavaModule implements TurboModule {

    public static final String NAME = "CollapseExpandModule";

    @Nullable
    private PluginModule pluginModule;

    @Nullable
    private PluginAppAPI pluginApp;

    public CollapseExpandModule(ReactApplicationContext reactContext) {
        super(reactContext);
        initPluginContext();
    }

    @Override
    public String getName() {
        return NAME;
    }

    /**
     * 初始化插件上下文，获取宿主侧的 PluginModule 和 PluginAppAPI。
     */
    private void initPluginContext() {
        pluginModule = getReactApplicationContext().getNativeModule(PluginModule.class);
        pluginApp = pluginModule != null ? pluginModule.getPluginApp() : null;
        Log.d(NAME, "initPluginContext pluginModule=" + pluginModule + ", pluginApp=" + pluginApp);
    }

    /**
     * Android 侧折叠接口的 TurboModule 空实现。
     */
    @ReactMethod
    public void collapseElement(Promise promise) {
        Log.d(NAME, "collapseElement invoked, pluginApp=" + pluginApp);

        if (pluginApp == null) {
            promise.resolve(null);
            return;
        }

        HostCommonAPI.getInstance().getLassoElements(pluginApp,
            response -> {
                String result = response.getResult(String.class);
                List<Element> elements = pluginApp.readElementFromFile(result);
                collapse(elements);

            });

        promise.resolve(null);
    }

    /**
     * Android 侧展开接口的 TurboModule 空实现。
     */
    @ReactMethod
    public void expandElement(Promise promise) {
        Log.d(NAME, "expandElement invoked, pluginApp=" + pluginApp);
        promise.resolve(null);

        HostCommonAPI.getInstance().getCurrentFilePath(pluginApp, response -> {
            Log.i(NAME, "expandElement getCurrentFilePath response:" + response);
            String path = response.getResult(String.class);
            HostCommonAPI.getInstance().getCurrentPageNum(pluginApp, response1 -> {
                Log.i(NAME, "getCurrentPageNum response:" + response1);
                int page = response1.getResult(Integer.class);
                expand(path, page);
            });
        });
    }

    private void expand(String path, int page) {
        HostCommonAPI.getInstance().getElements(pluginApp, page, path, response -> {
            Log.i(NAME, "expand getElements response:" + response);
            if (response.isSuccess()) {
                String result = response.getResult(String.class);
                assert pluginApp != null;
                List<Element> allElements = pluginApp.readElementFromFile(result);
                if(allElements == null) {
                    return;
                }
                allElements.sort(Comparator.comparingInt(Element::getTrailNumInPage));
                Element firstElement = allElements.get(0);

                String userData = firstElement.getUserData();
                Log.i(NAME, "expand firstElement userData:"+userData);
                if(TextUtils.isEmpty(userData)) {
                    return;
                }
                try {

                    JSONObject jsonObject = new JSONObject(userData);
                    int collapseType = jsonObject.getInt("collapseType");
                    if(collapseType != -100) {
                        return;
                    }

                    Map<Integer, Point> pointMap = new HashMap<>();
                    Object pointMapObj = jsonObject.opt("pointMap");

                    if (pointMapObj != null) {
                        JSONObject pointMapJson;
                        if (pointMapObj instanceof String) {
                            // 如果是字符串，解析为 JSONObject
                            pointMapJson = new JSONObject((String) pointMapObj);
                        } else if (pointMapObj instanceof JSONObject) {
                            // 已经是 JSONObject
                            pointMapJson = (JSONObject) pointMapObj;
                        } else {
                            return;
                        }
                        Utils.json2Map(pointMapJson, pointMap, Integer.class);
                    }
                    if(pointMap.isEmpty()) {
                        return;
                    }
                    int expandNum = pointMap.keySet().iterator().next();
                    Log.i(NAME, "expand expandNum:"+expandNum);
                    Element expandElement = null;
                    for (Element element : allElements) {
                        if(element.getTrailNumInPage() == expandNum) {
                            expandElement = element;
                            break;
                        }
                    }
                    Log.i(NAME, "expand expandElement:"+expandElement);
                    if(expandElement == null) {
                        return;
                    }

                    String expandUserData = expandElement.getUserData();

                    List<Element> expandElementList = deserializeElements(expandUserData);
                    if(expandElementList.isEmpty()) {
                        return;
                    }
                    Log.i(NAME, "expand expandElementList:"+expandElementList);
                    int numInPage = allElements.get(allElements.size()-1).getTrailNumInPage() +1;
                    for (Element element: expandElementList) {
                        element.setTrailNumInPage(numInPage++);
                    }
                    allElements.addAll(expandElementList);

                    replaceElements(path, page, allElements);

                } catch (JSONException e) {
                    throw new RuntimeException(e);
                }

            }
        });
    }

    private void collapse(List<Element> elements) {
        HostCommonAPI.getInstance().getLassoRect(pluginApp,
            response -> {
                Log.i(NAME, "getLassoRect response:" + response);
                Rect rect = response.getResult(Rect.class);
                Element element = new Element();
                element.setUUID(UUID.randomUUID().toString());
                element.setType(Element.TRAIL_TYPE_GEO);
                Geometry geometry = new Geometry();
                geometry.setType("GEO_circle");
                geometry.setPenType(10);
                geometry.setPenColor(0);
                geometry.setPenWidth(500);
                geometry.setEllipseCenterPoint(new Point(rect.left, rect.top));
                geometry.setEllipseMajorAxisRadius(100);
                geometry.setEllipseMinorAxisRadius(100);
                element.setGeometry(geometry);
                element.setUserData(serializeElements(elements));
                element.setTrailNumInPage(1);
                Log.d(NAME, "collapse userData length=" + element.getUserData());


                HostCommonAPI.getInstance().getCurrentFilePath(pluginApp, response2 -> {
                    Log.i(NAME, "getCurrentFilePath response:" + response2);
                    String path = response2.getResult(String.class);
                    HostCommonAPI.getInstance().getCurrentPageNum(pluginApp, response1 -> {
                        Log.i(NAME, "getCurrentPageNum response:" + response1);
                        int page = response1.getResult(Integer.class);
                        trimAllElements(elements, element, path, page);
                    });
                });

            });
    }

    /**
     * 整理当前也的所有笔划数据
     * @param elements
     * @param collapseElement
     * @param path
     * @param page
     */
    private void trimAllElements(List<Element> elements, Element collapseElement, String path, int page) {

        HostCommonAPI.getInstance().getElements(pluginApp, page, path, response -> {
            Log.i(NAME, "trimAllElements getElements response:" + response);
            if (response.isSuccess()) {
                String result = response.getResult(String.class);
                assert pluginApp != null;
                List<Element> allElements = pluginApp.readElementFromFile(result);

                // 从 allElements 中删除 elements 中存在的元素
                for (Element element : elements) {
                    int elementNum = element.getTrailNumInPage();
                    allElements.removeIf(allElement -> allElement.getTrailNumInPage() == elementNum);
                }
                allElements.sort(Comparator.comparingInt(Element::getTrailNumInPage));
                // 第一个元素是否为记录区域位置的元素
                boolean isFirstRectElement = false;
                Element firstElement = null;
                if(!allElements.isEmpty()) {
                    firstElement = allElements.get(0);
                    allElements.remove(0);

                    if (firstElement.getTrailNumInPage() == 0) {
                        String userData = firstElement.getUserData();
                        if (TextUtils.isEmpty(userData)) {
                            isFirstRectElement = false;
                        } else {
                            try {
                                JSONObject jsonObject = new JSONObject(userData);
                                int collapseType = jsonObject.getInt("collapseType");
                                isFirstRectElement = collapseType == -100;

                            } catch (JSONException e) {
                                isFirstRectElement = false;
                                Log.e(NAME, e.toString());
                            }
                        }
                    }
                }
                try {
                    // 用来存储坐标数据，方便查询点击数据。
                    Element rectElement;
                    JSONObject jsonObject;
                    // 笔划号和其对应的中心中标的map
                    Map<Integer, Point> pointMap = new HashMap<>();
                    if (isFirstRectElement) {
                        rectElement = firstElement;

                        jsonObject = new JSONObject(firstElement.getUserData());
                        JSONObject pointMapJson = jsonObject.getJSONObject("pointMap");
                        Utils.json2Map(pointMapJson, pointMap, Integer.class);


                    } else {
                        if(firstElement != null) {
                            firstElement.setTrailNumInPage(allElements.get(allElements.size() - 1).getTrailNumInPage() + 1);
                            allElements.add(firstElement);
                        }
                        // 用来存储坐标数据，方便查询点击数据。
                        rectElement = new Element();
                        rectElement.setUUID(UUID.randomUUID().toString());
                        rectElement.setType(Element.TRAIL_TYPE_GEO);
                        Geometry geometry1 = new Geometry();
                        geometry1.setType("GEO_circle");
                        geometry1.setEllipseCenterPoint(new Point(-100, -100));
                        geometry1.setEllipseMinorAxisRadius(10);
                        geometry1.setEllipseMajorAxisRadius(10);
                        rectElement.setGeometry(geometry1);
                        jsonObject = new JSONObject();
                        jsonObject.put("collapseType", -100);
                    }
                    allElements.add(0, rectElement);
                    collapseElement.setTrailNumInPage(allElements.get(allElements.size() - 1).getTrailNumInPage() + 1);
                    pointMap.put(collapseElement.getTrailNumInPage(), collapseElement.getGeometry().getEllipseCenterPoint());
                    JSONObject pointMapJson = new JSONObject();
                    Utils.map2Json(pointMap, pointMapJson);
                    jsonObject.put("pointMap", pointMapJson);
                    Log.i(NAME, "trimAllElements pointMapJson:" + jsonObject.toString());

                    rectElement.setUserData(jsonObject.toString());


                    allElements.add(collapseElement);
                    replaceElements(path, page, allElements);


                } catch (JSONException e) {
                    Log.e(NAME, e.toString());
                }

            }
        });
    }

    private void replaceElements(String path, int page, List<Element> allElements) {
        HostCommonAPI.getInstance().replaceElements(pluginApp, path, page, allElements,
            response -> {
                Log.i(NAME, "replaceElements response:" + response.toString());

            });
    }

    /**
     * 将选中的 Element 列表序列化为 Parcel 二进制，并通过 Base64 转成字符串存入 userData。
     */
    private String serializeElements(List<Element> elements) {
        List<Element> safeElements = elements != null ? elements : new ArrayList<>();
        Parcel parcel = Parcel.obtain();

        try {
            parcel.writeTypedList(safeElements);
            byte[] bytes = parcel.marshall();
            String encoded = Base64.encodeToString(bytes, Base64.NO_WRAP);
            Log.d(NAME, "serializeElements success, size=" + safeElements.size() + ", bytes=" + bytes.length);
            return encoded;
        } catch (Exception exception) {
            Log.e(NAME, "serializeElements failed", exception);
            return "";
        } finally {
            parcel.recycle();
        }
    }

    /**
     * 将 Base64 编码的字符串反序列化为 List<Element>
     */
    private List<Element> deserializeElements(String encoded) {
        List<Element> elements = new ArrayList<>();

        if (encoded == null || encoded.isEmpty()) {
            Log.d(NAME, "deserializeElements: encoded string is null or empty");
            return elements;
        }

        Parcel parcel = Parcel.obtain();

        try {
            byte[] bytes = Base64.decode(encoded, Base64.NO_WRAP);
            parcel.unmarshall(bytes, 0, bytes.length);
            parcel.setDataPosition(0);
            elements = parcel.createTypedArrayList(Element.CREATOR);
            Log.d(NAME, "deserializeElements success, size=" + elements.size() + ", bytes=" + bytes.length);
        } catch (Exception exception) {
            Log.e(NAME, "deserializeElements failed", exception);
            elements = new ArrayList<>();
        } finally {
            parcel.recycle();
        }

        return elements;
    }
}
