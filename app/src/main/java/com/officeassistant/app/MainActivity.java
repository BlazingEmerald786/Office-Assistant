
package com.officeassistant.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.documentfile.provider.DocumentFile;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final int PICK_FOLDER = 1001;
    private WebView webView;
    private Uri folderUri;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.addJavascriptInterface(new AndroidBridge(), "Android");
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient());
        setContentView(webView);

        folderUri = Uri.parse(getPreferences(0)
            .getString("folder_uri", ""));

        webView.loadUrl("file:///android_asset/index.html");
    }

    private class AndroidBridge {
        @JavascriptInterface
        public void chooseFolder() {
            runOnUiThread(() -> {
                Intent intent =
                    new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                startActivityForResult(intent, PICK_FOLDER);
            });
        }

        @JavascriptInterface
        public void listFiles() {
            runOnUiThread(() -> {
                JSONArray result = new JSONArray();

                if (folderUri != null &&
                    !folderUri.toString().isEmpty()) {
                    DocumentFile folder =
                        DocumentFile.fromTreeUri(
                            MainActivity.this, folderUri);

                    if (folder != null && folder.isDirectory()) {
                        for (DocumentFile file : folder.listFiles()) {
                            try {
                                JSONObject item = new JSONObject();
                                item.put("name", file.getName());
                                item.put("directory",
                                    file.isDirectory());
                                item.put("uri", file.getUri().toString());
                                item.put("mime", file.getType());
                                result.put(item);
                            } catch (Exception ignored) { }
                        }
                    }
                }

                webView.evaluateJavascript(
                    "showFiles(" + result.toString() + ")", null);
            });
        }

        @JavascriptInterface
        public void openFile(String uriString) {
            try {
                Uri uri = Uri.parse(uriString);
                DocumentFile file =
                    DocumentFile.fromSingleUri(
                        MainActivity.this, uri);

                if (file != null && file.isFile()) {
                    Intent intent = new Intent(Intent.ACTION_VIEW);
                    intent.setDataAndType(uri,
                        file.getType() != null
                            ? file.getType() : "*/*");
                    intent.addFlags(
                        Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(intent);
                }
            } catch (Exception e) {
                runOnUiThread(() ->
                    webView.evaluateJavascript(
                        "alert('No compatible app found to open this file.')",
                        null));
            }
        }
    }

    @Override
    protected void onActivityResult(
        int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_FOLDER &&
            resultCode == RESULT_OK && data != null) {

            folderUri = data.getData();

            if (folderUri != null) {
                getContentResolver().takePersistableUriPermission(
                    folderUri,
                    data.getFlags() &
                    (Intent.FLAG_GRANT_READ_URI_PERMISSION |
                     Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                );

                getPreferences(0).edit()
                    .putString("folder_uri", folderUri.toString())
                    .apply();

                webView.evaluateJavascript(
                    "folderSelected()", null);
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
