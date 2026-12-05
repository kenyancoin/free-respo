package com.cointech.coinvault;

import android.Manifest;
import android.app.Activity;
import android.app.PendingIntent;
import android.content.*;
import android.os.Build;
import android.telephony.*;
import com.getcapacitor.*;
import com.getcapacitor.annotation.*;
import java.util.*;

@CapacitorPlugin(
  name = "CoinVaultSms",
  permissions = {
    @Permission(strings = { Manifest.permission.SEND_SMS, Manifest.permission.READ_PHONE_STATE }, alias = "sms")
  }
)
public class CoinVaultSmsPlugin extends Plugin {
  @PluginMethod
  public void sendSms(PluginCall call) {
    if (getPermissionState("sms") != PermissionState.GRANTED) {
      requestAllPermissions(call, "smsPermCallback");
      return;
    }
    dispatchSms(call);
  }

  @PermissionCallback
  private void smsPermCallback(PluginCall call) {
    if (getPermissionState("sms") == PermissionState.GRANTED) dispatchSms(call);
    else call.reject("SMS permission denied. Go to App Info -> 3 dots -> Allow Restricted Settings -> Enable SMS.");
  }

  private void dispatchSms(PluginCall call) {
    String phone = call.getString("phone", "").trim();
    String msg = call.getString("message", "").trim();
    int simIndex = call.getInt("simIndex", 0);

    if (phone.length() < 10 || msg.isEmpty()) {
      call.reject("Invalid phone number or empty message.");
      return;
    }

    Context ctx = getContext().getApplicationContext();
    String action = "COINV_SMS_" + UUID.randomUUID().toString();

    BroadcastReceiver receiver = new BroadcastReceiver() {
      @Override
      public void onReceive(Context context, Intent intent) {
        try { ctx.unregisterReceiver(this); } catch (Exception ignored) {}
        if (getResultCode() == Activity.RESULT_OK) {
          call.resolve();
        } else {
          call.reject("Network failed to send (code " + getResultCode() + "). Check SMS bundle, SIM selection, or signal.");
        }
      }
    };

    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ctx.registerReceiver(receiver, new IntentFilter(action), Context.RECEIVER_EXPORTED);
      } else {
        ctx.registerReceiver(receiver, new IntentFilter(action));
      }
      PendingIntent sentPI = PendingIntent.getBroadcast(ctx, 0, new Intent(action), PendingIntent.FLAG_IMMUTABLE);

      SmsManager sms = SmsManager.getDefault();
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
        SubscriptionManager sm = ctx.getSystemService(SubscriptionManager.class);
        List<SubscriptionInfo> subs = sm != null ? sm.getActiveSubscriptionInfoList() : null;
        if (subs != null && simIndex < subs.size()) {
          sms = SmsManager.getSmsManagerForSubscriptionId(subs.get(simIndex).getSubscriptionId());
        }
      }
      sms.sendTextMessage(phone, null, msg, sentPI, null);
    } catch (Exception e) {
      try { ctx.unregisterReceiver(receiver); } catch (Exception ignored) {}
      call.reject("SMS Error: " + e.getMessage());
    }
  }
}
