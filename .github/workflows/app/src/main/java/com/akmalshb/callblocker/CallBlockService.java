package com.akmalshb.callblocker;

import android.content.SharedPreferences;
import android.os.Build;
import android.telecom.Call;
import android.telecom.CallScreeningService;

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
        if (callDetails.getHandle() != null && callDetails.getHandle().getSchemeSpecificPart() != null) {
            incomingNumber = callDetails.getHandle().getSchemeSpecificPart().replaceAll("[^0-9]", "");
        }

        boolean shouldBlock = false;
        if (!incomingNumber.isEmpty()) {
            SharedPreferences prefs = getSharedPreferences("blacklist_prefs", MODE_PRIVATE);
            String saved = prefs.getString("numbers", "");
            if (!saved.isEmpty()) {
                for (String item : saved.split(",")) {
                    String target = item.trim().replaceAll("[^0-9]", "");
                    if (!target.isEmpty() && incomingNumber.endsWith(target)) {
                        shouldBlock = true;
                        break;
                    }
                }
            }
        }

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
