package com.akmalshb.callblocker;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Build;
import android.provider.CallLog;
import android.telecom.TelecomManager;
import android.telephony.TelephonyManager;

import androidx.core.content.ContextCompat;

public class CallReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) {
            return;
        }

        String action = intent.getAction();

        // 1. Chiquvchi qo'ng'iroqni bloklash (raqam terilganda yoki kontaktdan bosilganda)
        if (Intent.ACTION_NEW_OUTGOING_CALL.equals(action)) {
            String outgoingRaw = intent.getStringExtra(Intent.EXTRA_PHONE_NUMBER);
            if (outgoingRaw == null) {
                outgoingRaw = getResultData();
            }
            if (outgoingRaw != null && !outgoingRaw.isEmpty()) {
                String outgoingNumber = outgoingRaw.replaceAll("[^0-9]", "");
                if (!outgoingNumber.isEmpty() && isBlacklisted(context, outgoingNumber)) {
                    setResultData(null);
                    saveLog(context, "Chiquvchi bloklandi: " + outgoingNumber);
                }
            }
            return;
        }

        // 2. Kiruvchi qo'ng'iroqni bloklash va jurnaldan o'chirish
        if (!TelephonyManager.ACTION_PHONE_STATE_CHANGED.equals(action)) {
            return;
        }

        String state = intent.getStringExtra(TelephonyManager.EXTRA_STATE);
        if (!TelephonyManager.EXTRA_STATE_RINGING.equals(state)) {
            return;
        }

        String incomingRaw = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER);
        if (incomingRaw == null || incomingRaw.isEmpty()) {
            return;
        }

        String incomingNumber = incomingRaw.replaceAll("[^0-9]", "");
        if (incomingNumber.isEmpty() || !isBlacklisted(context, incomingNumber)) {
            return;
        }

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ANSWER_PHONE_CALLS)
                == PackageManager.PERMISSION_GRANTED) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                TelecomManager telecomManager = (TelecomManager) context.getSystemService(Context.TELECOM_SERVICE);
                if (telecomManager != null) {
                    try {
                        telecomManager.endCall();
                    } catch (Exception ignored) {
                    }
                }
            }
        }

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALL_LOG)
                == PackageManager.PERMISSION_GRANTED) {
            final PendingResult pendingResult = goAsync();
            final Context appContext = context.getApplicationContext();
            final String targetNum = incomingNumber;

            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        Thread.sleep(2000);
                        deleteFromCallLog(appContext, targetNum);
                    } catch (Exception ignored) {
                    } finally {
                        pendingResult.finish();
                    }
                }
            }).start();
        }
    }

    private void saveLog(Context context, String msg) {
        SharedPreferences prefs = context.getSharedPreferences("blacklist_prefs", Context.MODE_PRIVATE);
        prefs.edit().putString("last_log", msg).apply();
    }

    private void deleteFromCallLog(Context context, String incomingNumber) {
        String normIncoming = incomingNumber.length() > 9
                ? incomingNumber.substring(incomingNumber.length() - 9)
                : incomingNumber;

        Cursor cursor = null;
        try {
            cursor = context.getContentResolver().query(
                    CallLog.Calls.CONTENT_URI,
                    new String[]{CallLog.Calls._ID, CallLog.Calls.NUMBER},
                    null,
                    null,
                    CallLog.Calls.DATE + " DESC"
            );

            if (cursor != null) {
                int checked = 0;
                while (cursor.moveToNext() && checked < 5) {
                    checked++;
                    String id = cursor.getString(0);
                    String num = cursor.getString(1);
                    if (num != null) {
                        String clean = num.replaceAll("[^0-9]", "");
                        String normClean = clean.length() > 9
                                ? clean.substring(clean.length() - 9)
                                : clean;
                        if (clean.endsWith(incomingNumber) || normClean.equals(normIncoming)) {
                            context.getContentResolver().delete(
                                    CallLog.Calls.CONTENT_URI,
                                    CallLog.Calls._ID + "=?",
                                    new String[]{id}
                            );
                            break;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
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
