package com.akmalshb.callblocker;

import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.telecom.Call;
import android.telecom.CallScreeningService;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;

@RequiresApi(api = Build.VERSION_CODES.Q)
public class CallBlockService extends CallScreeningService {

    @Override
    public void onScreenCall(@NonNull Call.Details callDetails) {
        if (callDetails.getCallDirection() != Call.Details.DIRECTION_INCOMING) {
            respondToCall(callDetails, new CallResponse.Builder().build());
            return;
        }

        String incomingNumber = "";
        Uri handle = callDetails.getHandle();
        if (handle != null && handle.getSchemeSpecificPart() != null) {
            incomingNumber = handle.getSchemeSpecificPart().replaceAll("[^0-9]", "");
        }

        boolean shouldBlock = false;
        if (!incomingNumber.isEmpty()) {
            SharedPreferences prefs = getSharedPreferences("blacklist_prefs", MODE_PRIVATE);
            String saved = prefs.getString("numbers", "");
            if (!saved.isEmpty()) {
                for (String item : saved.split(",")) {
                    String target = item.trim().replaceAll("[^0-9]", "");
                    if (!target.isEmpty()) {
                        String normIncoming = incomingNumber.length() > 9
                                ? incomingNumber.substring(incomingNumber.length() - 9)
                                : incomingNumber;
                        String normTarget = target.length() > 9
                                ? target.substring(target.length() - 9)
                                : target;
                        if (incomingNumber.endsWith(target) || normIncoming.equals(normTarget)) {
                            shouldBlock = true;
                            break;
                        }
                    }
                }
            }
        }

        final String debugMsg = "Kiruvchi: " + (incomingNumber.isEmpty() ? "Noma'lum" : incomingNumber)
                + (shouldBlock ? " -> BLOKLANDI" : " -> O'TKAZILDI");
        new Handler(Looper.getMainLooper()).post(() ->
                Toast.makeText(getApplicationContext(), debugMsg, Toast.LENGTH_LONG).show()
        );

        CallResponse.Builder response = new CallResponse.Builder();
        if (shouldBlock) {
            response.setDisallowCall(true);
            response.setRejectCall(true);
            response.setSkipCallLog(false);
            response.setSkipNotification(true);
        }
        respondToCall(callDetails, response.build());
    }
}
