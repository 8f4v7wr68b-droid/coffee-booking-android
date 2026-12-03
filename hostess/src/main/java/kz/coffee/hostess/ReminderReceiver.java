package kz.coffee.hostess;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import org.json.JSONObject;
import java.util.Map;

/** Напоминание хостес за 2 часа до брони. Брони хранятся в SharedPreferences, чтобы пережить перезагрузку телефона. */
public class ReminderReceiver extends BroadcastReceiver {
    static final String PREFS = "reminders", CHANNEL = "bookings";

    static void schedule(Context c, String code, long at, String title, String text) {
        if (at <= System.currentTimeMillis()) return;
        try {
            JSONObject o = new JSONObject();
            o.put("at", at); o.put("title", title); o.put("text", text);
            c.getSharedPreferences(PREFS, 0).edit().putString(code, o.toString()).apply();
        } catch (Exception ignored) {}
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(c, code, title, text));
    }

    static void cancel(Context c, String code) {
        c.getSharedPreferences(PREFS, 0).edit().remove(code).apply();
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.cancel(pending(c, code, null, null));
    }

    /** После перезагрузки телефона заново ставим все будущие напоминания. */
    static void restoreAll(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, 0);
        for (Map.Entry<String, ?> e : p.getAll().entrySet()) {
            try {
                JSONObject o = new JSONObject(String.valueOf(e.getValue()));
                long at = o.getLong("at");
                if (at <= System.currentTimeMillis()) { p.edit().remove(e.getKey()).apply(); continue; }
                schedule(c, e.getKey(), at, o.optString("title"), o.optString("text"));
            } catch (Exception ignored) {}
        }
    }

    private static PendingIntent pending(Context c, String code, String title, String text) {
        Intent i = new Intent(c, ReminderReceiver.class).setAction("kz.coffee.hostess.REMIND." + code);
        i.putExtra("code", code); i.putExtra("title", title); i.putExtra("text", text);
        return PendingIntent.getBroadcast(c, code.hashCode(), i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    @Override
    public void onReceive(Context c, Intent in) {
        String a = in.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(a) || "android.intent.action.MY_PACKAGE_REPLACED".equals(a)) { restoreAll(c); return; }
        String code = in.getStringExtra("code");
        if (code == null) return;
        c.getSharedPreferences(PREFS, 0).edit().remove(code).apply();
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CHANNEL) == null)
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Напоминания о брони", NotificationManager.IMPORTANCE_HIGH));
        PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String text = in.getStringExtra("text");
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CHANNEL) : new Notification.Builder(c);
        b.setSmallIcon(android.R.drawable.ic_popup_reminder)
         .setContentTitle(in.getStringExtra("title"))
         .setContentText(text)
         .setStyle(new Notification.BigTextStyle().bigText(text))
         .setContentIntent(open)
         .setAutoCancel(true);
        try { nm.notify(code.hashCode(), b.build()); } catch (SecurityException ignored) {}
    }
}
