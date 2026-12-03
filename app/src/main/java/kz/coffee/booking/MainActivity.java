package kz.coffee.booking;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {
    private WebView web;

    // Гостевое приложение: прячем вход в панель хостес.
    private static final String HIDE_HOSTESS =
        "(function(){var s=document.createElement('style');" +
        "s.textContent='#hpOpen,#hp{display:none!important}';" +
        "document.head.appendChild(s);" +
        "try{localStorage.removeItem('hp-open')}catch(e){}" +
        "document.body.classList.remove('hp-on');})();";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                String sc = u.getScheme();
                if ("file".equals(sc)) return false;
                // Ссылки на телефон, карты, мессенджеры открываем в своих приложениях
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception ignored) {}
                return true;
            }
            @Override
            public void onPageFinished(WebView v, String url) {
                v.evaluateJavascript(HIDE_HOSTESS, null);
            }
        });
        web.addJavascriptInterface(new Bridge(), "AndroidApp");
        ReminderReceiver.restoreAll(this);
        if (savedInstanceState != null) web.restoreState(savedInstanceState);
        else web.loadUrl("file:///android_asset/index.html");
        setContentView(web);
    }

    /** Мост для страницы: напоминание за 2 часа до брони. */
    class Bridge {
        @JavascriptInterface
        public void remind(String code, double at, String title, String text) {
            ReminderReceiver.schedule(MainActivity.this, code, (long) at, title, text);
            askNotifications();
        }
        @JavascriptInterface
        public void cancelReminder(String code) {
            ReminderReceiver.cancel(MainActivity.this, code);
        }
    }

    private void askNotifications() {
        if (Build.VERSION.SDK_INT >= 33)
            runOnUiThread(() -> {
                if (checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED)
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
            });
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }
}
