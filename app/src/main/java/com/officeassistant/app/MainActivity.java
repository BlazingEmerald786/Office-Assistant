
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
    private static final int PICK_FILE = 1002;

    private WebView webView;
    private DocumentFile rootFolder;
    private DocumentFile currentFolder;
    private Uri previewUri;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.addJavascriptInterface(new Bridge(), "Android");
       webView.setWebViewClient(new WebViewClient() {
    @Override
    public android.webkit.WebResourceResponse shouldInterceptRequest(
            WebView view,
            android.webkit.WebResourceRequest request) {

       Uri requestedUri = Uri.parse(request.getUrl().toString());

if ("https".equals(requestedUri.getScheme())
        && "officeassistant.local".equals(requestedUri.getHost())
        && "/media".equals(requestedUri.getPath())
        && previewUri != null) {

    try {
        String mime = getContentResolver().getType(previewUri);

        if (mime == null) mime = "application/octet-stream";

        java.io.InputStream stream =
                getContentResolver().openInputStream(previewUri);

        return new android.webkit.WebResourceResponse(
                mime, null, stream);

    } catch (Exception e) {
        return new android.webkit.WebResourceResponse(
                "text/plain", "UTF-8", null);
    }
}

return super.shouldInterceptRequest(view, request);
    }
});
        webView.setWebChromeClient(new WebChromeClient());

        setContentView(webView);

        String saved = getPreferences(0)
                .getString("folder_uri", "");

        if (!saved.isEmpty()) {
            try {
                Uri uri = Uri.parse(saved);
                rootFolder = DocumentFile.fromTreeUri(this, uri);

                if (rootFolder != null && rootFolder.exists()) {
                    currentFolder = rootFolder;
                } else {
                    rootFolder = null;
                    getPreferences(0).edit()
                            .remove("folder_uri").apply();
                }
            } catch (Exception e) {
                rootFolder = null;
                currentFolder = null;
            }
        }

        webView.loadUrl("file:///android_asset/index.html");
    }

    private class Bridge {

        @JavascriptInterface
        public void chooseFolder() {
            runOnUiThread(() -> {
                Intent intent = new Intent(
                        Intent.ACTION_OPEN_DOCUMENT_TREE);
                startActivityForResult(intent, PICK_FOLDER);
            });
        }

        @JavascriptInterface
        public void chooseFile() {
            runOnUiThread(() -> {
                Intent intent = new Intent(
                        Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                intent.addFlags(
                        Intent.FLAG_GRANT_READ_URI_PERMISSION |
                        Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                startActivityForResult(intent, PICK_FILE);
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
                    DocumentFile file =
                            currentFolder.findFile(name);

                    if (file != null) {
                        file.delete();
                        sendFiles();
                    }
                }
            });
        }

        @JavascriptInterface
        public void openFile(String uriString) {
            runOnUiThread(() -> openFileUri(uriString));
        }
    }

 
private void openFileUri(String uriString) {
    try {
        Uri uri = Uri.parse(uriString);

        String mime = getContentResolver().getType(uri);

        if (mime == null) mime = "*/*";

        String name = "File";

        DocumentFile file =
                DocumentFile.fromSingleUri(this, uri);

        if (file != null && file.getName() != null) {
            name = file.getName();
        }

        if (mime.startsWith("image/") ||
            mime.startsWith("audio/") ||
            mime.startsWith("video/")) {
            previewUri = uri;
            String script = "showPreview(" +
                    JSONObject.quote(uri.toString()) + "," +
                    JSONObject.quote(mime) + "," +
                    JSONObject.quote(name) + ")";

            webView.evaluateJavascript(script, null);

        } else {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, mime);
            intent.addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(intent);
        }

    } catch (Exception e) {
        showMessage("Unable to open this file.");
    }
}


    private boolean validName(String name) {
        return name != null
                && !name.trim().isEmpty()
                && !name.contains("/")
                && !name.contains("\\");
    }

    private void sendFiles() {
        JSONArray result = new JSONArray();

        if (currentFolder != null &&
                currentFolder.isDirectory()) {

            for (DocumentFile file : currentFolder.listFiles()) {
                try {
                    JSONObject item = new JSONObject();
                    item.put("name", file.getName());
                    item.put("directory", file.isDirectory());
                    item.put("uri", file.getUri().toString());
                    item.put("mime", file.getType());
                    result.put(item);
                } catch (Exception ignored) {
                }
            }
        }

        webView.evaluateJavascript(
                "showFiles(" + result.toString() + ")", null);
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != RESULT_OK || data == null) {
            return;
        }

        Uri uri = data.getData();

        if (uri == null) return;

        if (requestCode == PICK_FOLDER) {
            try {
                getContentResolver().takePersistableUriPermission(
                        uri,
                        data.getFlags() &
                        (Intent.FLAG_GRANT_READ_URI_PERMISSION |
                         Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                );

                rootFolder =
                        DocumentFile.fromTreeUri(this, uri);
                currentFolder = rootFolder;

                if (rootFolder == null) return;

                getPreferences(0).edit()
                        .putString("folder_uri", uri.toString())
                        .apply();

                sendFiles();

                webView.evaluateJavascript(
                        "folderSelected()", null);

            } catch (Exception e) {
                showMessage("Unable to access this folder.");
            }

        } else if (requestCode == PICK_FILE) {
            try {
                getContentResolver().takePersistableUriPermission(
                        uri,
                        data.getFlags() &
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                );

                openFileUri(uri.toString());

            } catch (Exception e) {
                showMessage("Unable to open the selected file.");
            }
        }
    }

    private void showMessage(String message) {
        webView.evaluateJavascript(
                "alert(" + JSONObject.quote(message) + ")",
                null);
    }

    @Override
    public void onBackPressed() {
        if (currentFolder != null && rootFolder != null &&
                !currentFolder.getUri().equals(
                        rootFolder.getUri())) {

            currentFolder = rootFolder;
            sendFiles();

        } else {
            super.onBackPressed();
        }
    }
}
