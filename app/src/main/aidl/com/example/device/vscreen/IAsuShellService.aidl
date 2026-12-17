package com.example.device.vscreen;

/**
 * Strictly typed AIDL contract for A.S.U VirtualDisplay UserService running via Shizuku.
 * Intentionally exposes NO arbitrary shell execution method.
 */
interface IAsuShellService {
    // Shizuku UserService lifecycle teardown transaction code.
    void destroy() = 16777114;

    int createVirtualDisplay(int width, int height, int densityDpi) = 1;
    void destroyVirtualDisplay() = 2;
    int getDisplayId() = 3;
    int getShellUid() = 4;

    boolean launchComponentOnDisplay(String packageName, String className, int displayId) = 5;
    boolean launchUriOnDisplay(String uri, int displayId) = 6;

    boolean injectTap(int x, int y, int displayId) = 7;
    boolean injectLongPress(int x, int y, int durationMs, int displayId) = 8;
    boolean injectSwipe(int x1, int y1, int x2, int y2, int durationMs, int displayId) = 9;
    boolean injectKeyEvent(int keyCode, int displayId) = 10;

    byte[] captureScreenJpeg(int quality) = 11;
}
