package org.qianqiu.xboxoverlay.shizuku;

import org.qianqiu.xboxoverlay.shizuku.IEvdevCallback;

interface IEvdevService {
    void destroy() = 16777114;
    void start(String deviceName, IEvdevCallback callback) = 1;
    void stop() = 2;
    String listDevices() = 3;
}
