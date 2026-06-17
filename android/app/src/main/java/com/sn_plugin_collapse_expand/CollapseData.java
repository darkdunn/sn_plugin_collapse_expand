package com.sn_plugin_collapse_expand;

import android.graphics.Point;

import java.util.HashMap;
import java.util.Map;

public class CollapseData {
    public int collapseType = -100;

    // 笔划号和其对应的中心中标的map
    public Map<Integer, Point> pointMap = new HashMap<>();
}
