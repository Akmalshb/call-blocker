package com.akmalshb.callblocker;

import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.telecom.CallRedirectionService;
import android.telecom.PhoneAccountHandle;

import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;

@RequiresApi(api = Build.VERSION_CODES.Q)
public class OutgoingCallRedirectionService extends CallRedirectionService {

    @Override
    public void onPlaceCall(@NonNull Uri handle,
                            @NonNull PhoneAccountHandle initialPhoneAccount,
                            boolean allowInteractivePrompt) {
        String rawNumber = handle.getSchemeSpecificPart();
        String outgoingNumber = rawNumber != null ? rawNumber.replaceAll("[^0-9]", "") : "";

        if (!outgoingNumber.isEmpty() && isBlacklisted(outgoingNumber)) {
            saveLog("CallRedirection blokladi: " + outgoingNumber);
            cancelCall();
            return;
        }

        placeCallUnmodified();
    }

    private void saveLog(String msg) {
        SharedPreferences prefs = getSharedPreferences("blacklist_prefs", MODE_PRIVATE);
        prefs.edit().putString("last_log", msg).apply();
    }

    private boolean isBlacklisted(String outgoingNumber) {
        SharedPreferences prefs = getSharedPreferences("blacklist_prefs", MODE_PRIVATE);
        String saved = prefs.getString("numbers", "");
        if (saved.isEmpty()) {
            return false;
        }

        String normOutgoing = outgoingNumber.length() > 9
                ? outgoingNumber.substring(outgoingNumber.length() - 9)
                : outgoingNumber;

        for (String item : saved.split(",")) {
            String target = item.trim().replaceAll("[^0-9]", "");
            if (target.isEmpty()) {
                continue;
            }
            String normTarget = target.length() > 9
                    ? target.substring(target.length() - 9)
                    : target;
            if (outgoingNumber.endsWith(target) || normOutgoing.equals(normTarget)) {
                return true;
            }
        }
        return false;
    }
}
