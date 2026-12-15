package com.stradaos.launcher;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

/**
 * 高德桥：不用高德 SDK、不用 Key，只用官方 URI 协议把 StradaOS 的终点交给高德。
 *
 * 车机版（com.autonavi.amapauto）用 amapuri://，手机版（com.autonavi.minimap）用 androidamap://。
 * 逐个协议降级尝试，全失败就退回「打开高德首页」，不会抛异常打断界面。
 * 兼容 Android 4.1+（API 16），只用 Intent / Uri，无新 API。
 */
final class Amap {

    private Amap() { }

    /** 车机版优先，其次手机版；都没装返回 null。 */
    static String pkg(Context c) {
        try {
            android.content.pm.PackageManager pm = c.getPackageManager();
            for (String p : new String[]{"com.autonavi.amapauto", "com.autonavi.minimap"}) {
                if (pm.getLaunchIntentForPackage(p) != null) return p;
            }
        } catch (Throwable ignored) { }
        return null;
    }

    /** 只打开高德的地图页（没有目的地时用）。 */
    static boolean viewMap(Context c) {
        String p = pkg(c);
        if (p == null) return false;
        String src = "sourceApplication=" + enc("StradaOS");
        if (send(c, p, scheme(p) + "viewMap?" + src)) return true;
        if (send(c, p, scheme(p) + "viewMap/?" + src)) return true;
        return open(c, p);
    }

    /** 把终点交给高德开始导航。p 为空或无坐标则只打开地图。 */
    static boolean route(Context c, Nav.Place p) {
        String pkg = pkg(c);
        if (pkg == null) return false;
        if (p == null || (p.lat == 0 && p.lon == 0)) return viewMap(c);

        String src = "sourceApplication=" + enc("StradaOS");
        String name = enc(p.name != null && p.name.length() > 0 ? p.name : "目的地");
        String sc = scheme(pkg);
        String tail = "&dlat=" + p.lat + "&dlon=" + p.lon + "&dname=" + name + "&dev=0&t=0";

        // 1) 路径规划：车机版与手机版都认，带 dlat/dlon 直达导航
        if (send(c, pkg, sc + "route/plan/?" + src + tail)) return true;
        if (send(c, pkg, sc + "route/plan?" + src + tail)) return true;
        // 2) 老版本只有 navi
        if (send(c, pkg, sc + "navi?" + src + "&poiname=" + name + "&lat=" + p.lat + "&lon=" + p.lon + "&dev=0&style=2")) return true;
        // 3) 只能标点
        if (send(c, pkg, sc + "viewMap?" + src + "&poiname=" + name + "&lat=" + p.lat + "&lon=" + p.lon + "&dev=0")) return true;
        // 4) 至少把高德打开
        return open(c, pkg);
    }

    private static String scheme(String pkg) {
        return "com.autonavi.amapauto".equals(pkg) ? "amapuri://" : "androidamap://";
    }

    private static String enc(String s) {
        try { return Uri.encode(s); } catch (Throwable e) { return s; }
    }

    /** 带上包名发出去，避免弹出「用哪个应用打开」的选择框。 */
    private static boolean send(Context c, String pkg, String uri) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
            i.setPackage(pkg);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            c.startActivity(i);
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    private static boolean open(Context c, String pkg) {
        try {
            Intent i = c.getPackageManager().getLaunchIntentForPackage(pkg);
            if (i == null) return false;
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            c.startActivity(i);
            return true;
        } catch (Throwable e) {
            return false;
        }
    }
}
