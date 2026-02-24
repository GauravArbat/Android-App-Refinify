package com.example.refinify;

import android.Manifest;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.URLUtil;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

public class MainActivity extends AppCompatActivity {

    private WebView webView;
    private SwipeRefreshLayout swipeRefreshLayout;

    private final String WEBSITE_URL = "https://refinify-ai.vercel.app/";

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        webView = findViewById(R.id.webView);
        swipeRefreshLayout = findViewById(R.id.swipeContainer);

        // Check internet
        if (!CheckNetwork.isInternetAvailable(this)) {

            new AlertDialog.Builder(this)
                    .setTitle("No Internet")
                    .setMessage("Please check your connection.")
                    .setCancelable(false)
                    .setPositiveButton("Exit", (dialog, which) -> finish())
                    .show();

            return;
        }

        setupWebView();

        // Swipe refresh
        swipeRefreshLayout.setOnRefreshListener(() -> webView.reload());

        webView.loadUrl(WEBSITE_URL);

        // Back button
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {

                if (webView.canGoBack()) {
                    webView.goBack();
                } else {
                    showExitDialog();
                }
            }
        });

        // Download support
        webView.setDownloadListener(new DownloadListener() {

            @Override
            public void onDownloadStart(String url,
                                        String userAgent,
                                        String contentDisposition,
                                        String mimeType,
                                        long contentLength) {

                DownloadManager.Request request =
                        new DownloadManager.Request(Uri.parse(url));

                request.setMimeType(mimeType);

                String cookies =
                        CookieManager.getInstance().getCookie(url);

                request.addRequestHeader("cookie", cookies);
                request.addRequestHeader("User-Agent", userAgent);

                request.setDescription("Downloading file...");
                request.setTitle(URLUtil.guessFileName(
                        url, contentDisposition, mimeType));

                request.allowScanningByMediaScanner();

                request.setNotificationVisibility(
                        DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);

                request.setDestinationInExternalPublicDir(
                        Environment.DIRECTORY_DOWNLOADS,
                        URLUtil.guessFileName(
                                url, contentDisposition, mimeType));

                DownloadManager dm =
                        (DownloadManager) getSystemService(DOWNLOAD_SERVICE);

                dm.enqueue(request);

                Toast.makeText(getApplicationContext(),
                        "Downloading File...",
                        Toast.LENGTH_LONG).show();
            }
        });

        // Storage permission
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE},
                    1);
        }
    }


    private void setupWebView() {

        WebSettings settings = webView.getSettings();

        // Enable JavaScript
        settings.setJavaScriptEnabled(true);

        // Enable storage (CRITICAL for login)
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);

        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);

        // Mobile responsive fix
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);

        // Fix HTTPS auth issues
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);

        // Enable popup login (Google, OAuth etc.)
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        settings.setSupportMultipleWindows(true);

        // Fix authentication issue
        String ua = settings.getUserAgentString();
        settings.setUserAgentString(ua.replace("; wv", ""));

        // Enable cookies (VERY IMPORTANT)
        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        cookieManager.setAcceptThirdPartyCookies(webView, true);

        webView.setWebViewClient(new WebViewClient() {

            @Override
            public boolean shouldOverrideUrlLoading(
                    WebView view,
                    WebResourceRequest request) {

                view.loadUrl(request.getUrl().toString());
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {

                swipeRefreshLayout.setRefreshing(false);

                super.onPageFinished(view, url);
            }
        });

        // REQUIRED for login popups
        webView.setWebChromeClient(new WebChromeClient());
    }


    private void showExitDialog() {

        new AlertDialog.Builder(this)
                .setTitle("Exit App")
                .setMessage("Are you sure you want to exit?")
                .setPositiveButton("Yes",
                        (dialog, which) -> finish())
                .setNegativeButton("No", null)
                .show();
    }
}



// Internet checker
class CheckNetwork {

    public static boolean isInternetAvailable(Context context) {

        ConnectivityManager manager =
                (ConnectivityManager)
                        context.getSystemService(
                                Context.CONNECTIVITY_SERVICE);

        if (manager == null) return false;

        Network network = manager.getActiveNetwork();

        if (network == null) return false;

        NetworkCapabilities capabilities =
                manager.getNetworkCapabilities(network);

        if (capabilities == null) return false;

        return capabilities.hasTransport(
                NetworkCapabilities.TRANSPORT_WIFI)
                || capabilities.hasTransport(
                NetworkCapabilities.TRANSPORT_CELLULAR);
    }
}