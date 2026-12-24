
package com.devcon;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.PermissionRequest;

public class MainActivity extends Activity {

    private WebView webView;

    private ValueCallback<Uri[]> fileCallback;

    private PermissionRequest pendingPermissionRequest;

    private static final int FILE_REQUEST = 101;
    private static final int CAMERA_REQUEST = 102;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);

        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);

        webView.setWebViewClient(new WebViewClient());

        webView.addJavascriptInterface(
                new DevConBridge(),
                "DevConNative"
        );

        setupWebChromeClient();

        setContentView(webView);

        webView.loadUrl(
                "file:///android_asset/index.html"
        );
    }

    // WebView Chrome Configuration

    private void setupWebChromeClient() {

        webView.setWebChromeClient(
                new WebChromeClient() {

                    @Override
                    public boolean onShowFileChooser(
                            WebView view,
                            ValueCallback<Uri[]> callback,
                            FileChooserParams params
                    ) {

                        if (fileCallback != null) {
                            fileCallback.onReceiveValue(null);
                        }

                        fileCallback = callback;

                        try {
                            Intent intent = params.createIntent();

                            startActivityForResult(
                                    intent,
                                    FILE_REQUEST
                            );

                            return true;

                        } catch (Exception e) {

                            Intent fallback = new Intent(
                                    Intent.ACTION_OPEN_DOCUMENT
                            );

                            fallback.addCategory(
                                    Intent.CATEGORY_OPENABLE
                            );

                            fallback.setType("*/*");

                            try {
                                startActivityForResult(
                                        fallback,
                                        FILE_REQUEST
                                );

                                return true;

                            } catch (Exception ex) {
                                fileCallback.onReceiveValue(null);
                                fileCallback = null;
                                return false;
                            }
                        }
                    }

                    @Override
                    public void onPermissionRequest(
                            PermissionRequest request
                    ) {

                        runOnUiThread(() -> {

                            boolean cameraRequested = false;

                            for (String resource : request.getResources()) {

                                if (PermissionRequest.RESOURCE_VIDEO_CAPTURE
                                        .equals(resource)) {
                                    cameraRequested = true;
                                }
                            }

                            if (!cameraRequested) {
                                request.deny();
                                return;
                            }

                            if (Build.VERSION.SDK_INT >= 23
                                    && checkSelfPermission(
                                    Manifest.permission.CAMERA
                            ) != PackageManager.PERMISSION_GRANTED) {

                                pendingPermissionRequest = request;

                                requestPermissions(
                                        new String[]{
                                                Manifest.permission.CAMERA
                                        },
                                        CAMERA_REQUEST
                                );

                            } else {

                                request.grant(
                                        new String[]{
                                                PermissionRequest.RESOURCE_VIDEO_CAPTURE
                                        }
                                );
                            }
                        });
                    }

                    @Override
                    public void onPermissionRequestCanceled(
                            PermissionRequest request
                    ) {

                        if (pendingPermissionRequest == request) {
                            pendingPermissionRequest = null;
                        }
                    }
                }
        );
    }

    // Android Runtime Permission Result

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults
    ) {

        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        if (requestCode == CAMERA_REQUEST) {

            if (pendingPermissionRequest != null) {

                if (grantResults.length > 0
                        && grantResults[0] == PackageManager.PERMISSION_GRANTED) {

                    pendingPermissionRequest.grant(
                            new String[]{
                                    PermissionRequest.RESOURCE_VIDEO_CAPTURE
                            }
                    );

                } else {

                    pendingPermissionRequest.deny();
                }

                pendingPermissionRequest = null;
            }
        }
    }

    // File Picker Result

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {

        super.onActivityResult(
                requestCode,
                resultCode,
                data
        );

        if (requestCode == FILE_REQUEST && fileCallback != null) {

            Uri[] result = WebChromeClient.FileChooserParams.parseResult(
                    resultCode,
                    data
            );

            fileCallback.onReceiveValue(result);

            fileCallback = null;
        }
    }

    // Native Bridge

    public class DevConBridge {

        @JavascriptInterface
        public String getStatus() {
            return "Android Native Bridge Connected";
        }

        @JavascriptInterface
        public String getAndroidVersion() {
            return Build.VERSION.RELEASE;
        }

        @JavascriptInterface
        public String getDeviceModel() {
            return Build.MODEL;
        }

        @JavascriptInterface
        public int getBatteryLevel() {

            BatteryManager battery =
                    (BatteryManager) getSystemService(
                            BATTERY_SERVICE
                    );

            if (battery == null) {
                return -1;
            }

            return battery.getIntProperty(
                    BatteryManager.BATTERY_PROPERTY_CAPACITY
            );
        }
    }

    // Activity Cleanup

    @Override
    protected void onDestroy() {

        if (fileCallback != null) {
            fileCallback.onReceiveValue(null);
            fileCallback = null;
        }

        if (pendingPermissionRequest != null) {
            pendingPermissionRequest.deny();
            pendingPermissionRequest = null;
        }

        if (webView != null) {
            webView.destroy();
            webView = null;
        }

        super.onDestroy();
    }
}
