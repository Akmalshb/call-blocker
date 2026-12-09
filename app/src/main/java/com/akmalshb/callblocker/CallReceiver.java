package com.akmalshb.callblocker;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.telecom.TelecomManager;
import android.telephony.TelephonyManager;

import androidx.core.content.ContextCompat;

public class CallReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !TelephonyManager.ACTION_PHONE_STATE_CHANGED.equals(intent.getAction())) {
            return;
        }

        String state = intent.getStringExtra(TelephonyManager.EXTRA_STATE);
        if (!TelephonyManager.EXTRA_STATE_RINGING.equals(state)) {
            return;
        }

        String incomingRaw = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER);
        if (incomingRaw == null || incomingRaw.isEmpty()) {
            saveLog(context, "RINGING: raqam bo'sh (null)");
            return;
        }

        String incomingNumber = incomingRaw.replaceAll("[^0-9]", "");
        if (incomingNumber.isEmpty() || !isBlacklisted(context, incomingNumber)) {
            saveLog(context, "Mos emas: " + incomingNumber);
            return;
        }

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ANSWER_PHONE_CALLS)
                != PackageManager.PERMISSION_GRANTED) {
            saveLog(context, "Ruxsat yo'q: ANSWER_PHONE_CALLS");
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            TelecomManager telecomManager = (TelecomManager) context.getSystemService(Context.TELECOM_SERVICE);
            if (telecomManager != null) {
                try {
                    boolean ended = telecomManager.endCall();
                    saveLog(context, "Bloklash (" + incomingNumber + "): endCall=" + ended);
                } catch (Exception e) {
                    saveLog(context, "Xato: " + e.getMessage());
                }
            } else {
                saveLog(context, "TelecomManager = null");
            }
        }
    }

    private void saveLog(Context context, String msg) {
        SharedPreferences prefs = context.getSharedPreferences("blacklist_prefs", Context.MODE_PRIVATE);
        prefs.edit().putString("last_log", msg).apply();
    }

    private boolean isBlacklisted(Context context, String incomingNumber) {
        SharedPreferences prefs = context.getSharedPreferences("blacklist_prefs", Context.MODE_PRIVATE);
        String saved = prefs.getString("numbers", "");
        if (saved.isEmpty()) {
            return false;
        }

        String normIncoming = incomingNumber.length() > 9
                ? incomingNumber.substring(incomingNumber.length() - 9)
                : incomingNumber;

        for (String item : saved.split(",")) {
            String target = item.trim().replaceAll("[^0-9]", "");
            if (target.isEmpty()) {
                continue;
            }
            String normTarget = target.length() > 9
                    ? target.substring(target.length() - 9)
                    : target;
            if (incomingNumber.endsWith(target) || normIncoming.equals(normTarget)) {
                return true;
            }
        }
        return false;
    }
}
