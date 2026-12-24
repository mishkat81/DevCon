package com.devcon;

import android.app.Activity;
import android.content.Intent;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.net.Uri;

public class MainActivity extends Activity {

    private WebView webView;

    private ValueCallback<Uri[]> fileCallback;

    private static final int FILE_REQUEST = 101;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        webView = new WebView(this);

        webView.getSettings()
                .setJavaScriptEnabled(true);

        webView.getSettings()
                .setDomStorageEnabled(true);

        webView.setWebViewClient(
                new WebViewClient()
        );

        webView.addJavascriptInterface(
                new DevConBridge(),
                "DevConNative"
        );

        setupFilePicker();

        setContentView(webView);

        webView.loadUrl(
                "file:///android_asset/index.html"
        );
    }

    // File Picker Configuration

    private void setupFilePicker() {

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

                        Intent intent =
                                params.createIntent();

                        startActivityForResult(
                                intent,
                                FILE_REQUEST
                        );

                        return true;

                    } catch (Exception e) {

                        fileCallback = null;

                        return false;
                    }
                }
            }
        );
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

        if (requestCode == FILE_REQUEST
                && fileCallback != null) {

            Uri[] result =
                WebChromeClient.FileChooserParams
                    .parseResult(resultCode, data);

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

    @Override
    protected void onDestroy() {

        if (fileCallback != null) {
            fileCallback.onReceiveValue(null);
            fileCallback = null;
        }

        if (webView != null) {
            webView.destroy();
        }

        super.onDestroy();
    }
}
