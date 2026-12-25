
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
    private DocumentFile rootFolder;
    private DocumentFile currentFolder;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.addJavascriptInterface(new Bridge(), "Android");
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient());
        setContentView(webView);

        String saved = getPreferences(0)
            .getString("folder_uri", "");

        if (!saved.isEmpty()) {
            Uri uri = Uri.parse(saved);
            rootFolder = DocumentFile.fromTreeUri(this, uri);
            currentFolder = rootFolder;
        }

        webView.loadUrl("file:///android_asset/index.html");
    }

    private class Bridge {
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
            runOnUiThread(() -> sendFiles());
        }

        @JavascriptInterface
        public void navigateFolder(String name) {
            runOnUiThread(() -> {
                if (currentFolder == null) return;
                DocumentFile child = currentFolder.findFile(name);
                if (child != null && child.isDirectory()) {
                    currentFolder = child;
                    sendFiles();
                }
            });
        }

        @JavascriptInterface
        public void goToRoot() {
            runOnUiThread(() -> {
                currentFolder = rootFolder;
                sendFiles();
            });
        }

        @JavascriptInterface
        public void createFolder(String name) {
            runOnUiThread(() -> {
                if (currentFolder != null && validName(name)) {
                    currentFolder.createDirectory(name);
                    sendFiles();
                }
            });
        }

        @JavascriptInterface
        public void renameFile(String oldName, String newName) {
            runOnUiThread(() -> {
                if (currentFolder != null && validName(newName)) {
                    DocumentFile file =
                        currentFolder.findFile(oldName);
                    if (file != null) {
                        file.renameTo(newName);
                        sendFiles();
                    }
                }
            });
        }

        @JavascriptInterface
        public void deleteFile(String name) {
            runOnUiThread(() -> {
                if (currentFolder != null) {
                    DocumentFile file = currentFolder.findFile(name);
                    if (file != null) {
                        file.delete();
                        sendFiles();
                    }
                }
            });
        }

        
@JavascriptInterface
public void openFile(String uriString) {
    Uri uri = Uri.parse(uriString);

    DocumentFile file = DocumentFile.fromSingleUri(
        MainActivity.this, uri
    );

    if (file == null) return;

    String mime = file.getType();
    if (mime == null) mime = "*/*";

    String name = file.getName() == null
        ? "File" : file.getName();

    final String finalMime = mime;

    if (mime.startsWith("image/") ||
        mime.startsWith("audio/") ||
        mime.startsWith("video/")) {

        String script = "showPreview(" +
            org.json.JSONObject.quote(uri.toString()) + "," +
            org.json.JSONObject.quote(finalMime) + "," +
            org.json.JSONObject.quote(name) + ")";

        webView.evaluateJavascript(script, null);

    } else {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, mime);
            intent.addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            );
            startActivity(intent);
        } catch (Exception e) {
            webView.evaluateJavascript(
                "alert('No compatible app found.')", null
            );
        }
    }
}
    }

    private boolean validName(String name) {
        return name != null && !name.trim().isEmpty()
            && !name.contains("/") && !name.contains("\\");
    }

    private void sendFiles() {
        JSONArray result = new JSONArray();

        if (currentFolder != null && currentFolder.isDirectory()) {
            for (DocumentFile file : currentFolder.listFiles()) {
                try {
                    JSONObject item = new JSONObject();
                    item.put("name", file.getName());
                    item.put("directory", file.isDirectory());
                    item.put("uri", file.getUri().toString());
                    item.put("mime", file.getType());
                    result.put(item);
                } catch (Exception ignored) { }
            }
        }

        webView.evaluateJavascript(
            "showFiles(" + result.toString() + ")", null);
    }

    @Override
    protected void onActivityResult(
        int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_FOLDER &&
            resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();

            if (uri != null) {
                getContentResolver().takePersistableUriPermission(
                    uri,
                    data.getFlags() &
                    (Intent.FLAG_GRANT_READ_URI_PERMISSION |
                     Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                );

                rootFolder = DocumentFile.fromTreeUri(this, uri);
                currentFolder = rootFolder;

                getPreferences(0).edit()
                    .putString("folder_uri", uri.toString())
                    .apply();

                sendFiles();
                webView.evaluateJavascript(
                    "folderSelected()", null);
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (currentFolder != null && rootFolder != null &&
            !currentFolder.getUri().equals(rootFolder.getUri())) {
            currentFolder = rootFolder;
            sendFiles();
        } else {
            super.onBackPressed();
        }
    }
}
