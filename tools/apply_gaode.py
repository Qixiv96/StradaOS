#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
把 StradaOS 的导航改为「高德优先」，在 CI 里对 Main.java 做三处精确替换。
任何一处没命中就报错退出，避免静默生成一个没改过的包。
"""
import sys, io, os

P = os.path.join('app', 'src', 'main', 'java', 'com', 'stradaos', 'launcher', 'Main.java')

EDITS = [
    # 1) 导航 app 白名单：高德车机版、高德地图、百度地图排前面
    (
        '    static final String[] NAV_PKGS = {"com.waze", "com.google.android.apps.maps", "com.google.android.apps.mapslite", "com.sygic.aura",',
        '    // 高德优先：车机版（amapauto）与手机版（minimap）排在最前\n'
        '    static final String[] NAV_PKGS = {"com.autonavi.amapauto", "com.autonavi.minimap", "com.baidu.BaiduMap",\n'
        '        "com.waze", "com.google.android.apps.maps", "com.google.android.apps.mapslite", "com.sygic.aura",'
    ),
    # 2) 「Abrir en otra app」：把终点直接交给高德
    (
        '        labels.add(I18n.t("Abrir en otra app"));\n'
        '        actions.add(new Runnable() { public void run() { openExternalNavApp(); } });',
        '        labels.add(I18n.t("Abrir en otra app"));\n'
        '        actions.add(new Runnable() { public void run() { if (!Amap.route(Main.this, curDest)) openExternalNavApp(); } });'
    ),
    # 3) 打开导航 app 时，高德装了就直接走高德的地图页（URI）
    (
        '    private void openExternalNavApp() {\n'
        '        String navPref = prefs.getString("nav_app", null);\n'
        '        if (navPref != null && !"internal".equals(navPref) && launchSaved("nav_app")) return;',
        '    private void openExternalNavApp() {\n'
        '        String navPref = prefs.getString("nav_app", null);\n'
        '        if (navPref == null || "internal".equals(navPref) || navPref.contains("com.autonavi")) {\n'
        '            if (Amap.viewMap(this)) return;\n'
        '        }\n'
        '        if (navPref != null && !"internal".equals(navPref) && launchSaved("nav_app")) return;'
    ),
]

def main():
    with io.open(P, 'r', encoding='utf-8') as f:
        src = f.read()
    for i, (old, new) in enumerate(EDITS, 1):
        n = src.count(old)
        if n != 1:
            print('EDIT %d: expected 1 match, got %d' % (i, n))
            sys.exit(1)
        src = src.replace(old, new)
        print('EDIT %d: ok' % i)
    with io.open(P, 'w', encoding='utf-8', newline='') as f:
        f.write(src)
    print('Main.java patched')

if __name__ == '__main__':
    main()
