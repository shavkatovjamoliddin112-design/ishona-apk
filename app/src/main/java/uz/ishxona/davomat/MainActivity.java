package uz.ishxona.davomat;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private static final String PREFS = "ishxona_prefs";
    private static final String KEY_SERVER_URL = "server_url";
    private static final String DEFAULT_SERVER_URL = "http://10.30.151.130:1333";

    private WebView webView;
    private LinearLayout errorOverlay;
    private TextView errorText;
    private SharedPreferences prefs;

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        Window window = getWindow();
        window.setStatusBarColor(Color.parseColor("#0f172a"));
        window.setNavigationBarColor(Color.parseColor("#0f172a"));

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#0f172a"));

        webView = new WebView(this);
        webView.setBackgroundColor(Color.parseColor("#0f172a"));
        root.addView(webView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        // Offline / server-unreachable overlay
        errorOverlay = buildErrorOverlay();
        errorOverlay.setVisibility(View.GONE);
        root.addView(errorOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        // Small floating button to change server URL anytime
        Button settingsBtn = new Button(this);
        settingsBtn.setText("⚙");
        settingsBtn.setTextColor(Color.WHITE);
        settingsBtn.setTextSize(16f);
        settingsBtn.setBackgroundColor(Color.parseColor("#CC1e293b"));
        settingsBtn.setPadding(0, 0, 0, 0);
        int sizePx = (int) (42 * getResources().getDisplayMetrics().density);
        FrameLayout.LayoutParams fabParams = new FrameLayout.LayoutParams(sizePx, sizePx);
        fabParams.gravity = Gravity.BOTTOM | Gravity.START;
        fabParams.leftMargin = (int) (12 * getResources().getDisplayMetrics().density);
        fabParams.bottomMargin = (int) (74 * getResources().getDisplayMetrics().density);
        settingsBtn.setOnClickListener(v -> showServerUrlDialog());
        root.addView(settingsBtn, fabParams);

        setContentView(root);

        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        cookieManager.setAcceptThirdPartyCookies(webView, true);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);

        webView.addJavascriptInterface(new AndroidBridge(), "AndroidBridge");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                CookieManager.getInstance().flush();
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) {
                    showError("Serverga ulanib bo'lmadi:\n" + getServerUrl()
                            + "\n\nKompyuter/server ishlab turganini va manzil to'g'riligini tekshiring.");
                }
            }
        });

        webView.setDownloadListener((DownloadListener) (url, userAgent, contentDisposition, mimetype, contentLength) -> {
            if (url != null && url.contains("export.csv")) {
                downloadAndShareCsv(url);
            } else if (url != null) {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            }
        });

        loadServer();
    }

    private LinearLayout buildErrorOverlay() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(Color.parseColor("#0f172a"));
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("🔌 Server bilan aloqa yo'q");
        title.setTextColor(Color.WHITE);
        title.setTextSize(20f);
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        errorText = new TextView(this);
        errorText.setTextColor(Color.parseColor("#94a3b8"));
        errorText.setTextSize(14f);
        errorText.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams msgParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        msgParams.topMargin = pad / 2;
        msgParams.bottomMargin = pad;
        box.addView(errorText, msgParams);

        Button retry = new Button(this);
        retry.setText("🔄 Qayta urinish");
        retry.setBackgroundColor(Color.parseColor("#10b981"));
        retry.setTextColor(Color.parseColor("#052e16"));
        retry.setOnClickListener(v -> loadServer());
        box.addView(retry, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Button change = new Button(this);
        change.setText("⚙️ Server manzilini o'zgartirish");
        change.setBackgroundColor(Color.parseColor("#1e293b"));
        change.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams chParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        chParams.topMargin = pad / 2;
        change.setOnClickListener(v -> showServerUrlDialog());
        box.addView(change, chParams);

        return box;
    }

    private void showError(String msg) {
        runOnUiThread(() -> {
            errorText.setText(msg);
            errorOverlay.setVisibility(View.VISIBLE);
        });
    }

    private String getServerUrl() {
        return prefs.getString(KEY_SERVER_URL, DEFAULT_SERVER_URL);
    }

    private void loadServer() {
        errorOverlay.setVisibility(View.GONE);
        String url = getServerUrl().trim();
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "http://" + url;
        }
        webView.loadUrl(url);
    }

    private void showServerUrlDialog() {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        input.setText(getServerUrl());
        input.setHint("http://10.30.151.130:1333");
        int pad = (int) (18 * getResources().getDisplayMetrics().density);
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(pad, pad / 2, pad, 0);
        TextView hint = new TextView(this);
        hint.setText("Telegram bot ishlayotgan server manzilini kiriting (bir xil baza — botda nima ko'rinsa ilovada ham shu ko'rinadi):");
        hint.setTextSize(13f);
        wrap.addView(hint);
        wrap.addView(input);

        new AlertDialog.Builder(this)
                .setTitle("Server manzili")
                .setView(wrap)
                .setPositiveButton("Ulanish", (dialog, which) -> {
                    String next = input.getText().toString().trim();
                    while (next.endsWith("/")) {
                        next = next.substring(0, next.length() - 1);
                    }
                    if (!next.isEmpty()) {
                        prefs.edit().putString(KEY_SERVER_URL, next).apply();
                        loadServer();
                    }
                })
                .setNegativeButton("Bekor", null)
                .show();
    }

    private void downloadAndShareCsv(String csvUrl) {
        new Thread(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(csvUrl).openConnection();
                String cookies = CookieManager.getInstance().getCookie(csvUrl);
                if (cookies != null) {
                    conn.setRequestProperty("Cookie", cookies);
                }
                conn.connect();
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                try (InputStream is = conn.getInputStream()) {
                    byte[] buf = new byte[4096];
                    int n;
                    while ((n = is.read(buf)) != -1) {
                        baos.write(buf, 0, n);
                    }
                }
                saveAndShareBytes("ishxona_hisobot.csv", baos.toByteArray());
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "CSV yuklashda xato: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void saveAndShareBytes(String filename, byte[] bytes) throws Exception {
        String safeName = filename.replaceAll("[^a-zA-Z0-9._-]", "_");
        if (!safeName.endsWith(".csv")) safeName += ".csv";
        File dir = new File(getCacheDir(), "exports");
        if (!dir.exists() && !dir.mkdirs()) throw new IllegalStateException("Cache error");
        File out = new File(dir, safeName);
        try (FileOutputStream fos = new FileOutputStream(out)) {
            fos.write(bytes);
        }
        Uri uri = Uri.parse("content://" + SimpleCsvProvider.AUTHORITY + "/" + safeName);
        Intent share = new Intent(Intent.ACTION_SEND);
        share.setType("text/csv");
        share.putExtra(Intent.EXTRA_STREAM, uri);
        share.putExtra(Intent.EXTRA_SUBJECT, safeName);
        share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        runOnUiThread(() -> startActivity(Intent.createChooser(share, "CSV hisobotni ulashish / saqlash")));
    }

    @Override
    protected void onPause() {
        super.onPause();
        CookieManager.getInstance().flush();
    }

    @Override
    public void onBackPressed() {
        if (errorOverlay.getVisibility() == View.VISIBLE) {
            super.onBackPressed();
        } else if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    public class AndroidBridge {
        @JavascriptInterface
        public void shareCsv(String filename, String csvContent) {
            try {
                byte[] bom = new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
                byte[] data = csvContent.getBytes(StandardCharsets.UTF_8);
                byte[] all = new byte[bom.length + data.length];
                System.arraycopy(bom, 0, all, 0, bom.length);
                System.arraycopy(data, 0, all, bom.length, data.length);
                saveAndShareBytes(filename, all);
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "CSV xatolik: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }
    }
}
