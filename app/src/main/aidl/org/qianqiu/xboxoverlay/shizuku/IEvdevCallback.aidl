package org.qianqiu.xboxoverlay.shizuku;

interface IEvdevCallback {
    void onEvent(int type, int code, int value);
    void onError(String message);
    void onReady(String deviceNode, String axisInfo);
}
