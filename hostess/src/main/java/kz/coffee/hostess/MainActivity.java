package kz.coffee.hostess;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/** Приложение хостес: панель броней с 3D-залом. Брони хранятся на этом устройстве. */
public class MainActivity extends Activity {
    private WebView web;

    // «Назад» закрывает открытое окно (бронь, стол), иначе выходим из приложения.
    private static final String CLOSE_SHEET =
        "(function(){var o=document.querySelector('.hp-sheet.show');" +
        "if(o){o.classList.remove('show');return 1}return 0})()";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if ("file".equals(u.getScheme())) return false;
                // Звонок гостю и прочие ссылки открываем в своих приложениях
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception ignored) {}
                return true;
            }
        });
        web.addJavascriptInterface(new Bridge(), "AndroidApp");
        ReminderReceiver.restoreAll(this);
        if (savedInstanceState != null) web.restoreState(savedInstanceState);
        else web.loadUrl("file:///android_asset/index.html#hostess");
        setContentView(web);
    }

    /** Мост для страницы: напоминание хостес за 2 часа до брони. */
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

    private boolean asked = false;
    private void askNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && !asked) {
            asked = true;
            runOnUiThread(() -> {
                if (checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED)
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
            });
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript(CLOSE_SHEET, v -> { if (!"1".equals(v)) finish(); });
    }
}
