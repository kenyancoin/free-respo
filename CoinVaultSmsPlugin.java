package com.cointech.coinvault;

import android.Manifest;
import android.os.Build;
import android.telephony.SmsManager;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import com.getcapacitor.*;
import com.getcapacitor.annotation.*;
import java.util.List;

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
    else call.reject("SMS permission required to send 20-SMS batches.");
  }

  private void dispatchSms(PluginCall call) {
    String phone = call.getString("phone");
    String msg = call.getString("message");
    int simIndex = call.getInt("simIndex", 0);
    try {
      SmsManager sms = SmsManager.getDefault();
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
        SubscriptionManager sm = getContext().getSystemService(SubscriptionManager.class);
        List<SubscriptionInfo> subs = sm != null ? sm.getActiveSubscriptionInfoList() : null;
        if (subs != null && simIndex < subs.size()) {
          sms = SmsManager.getSmsManagerForSubscriptionId(subs.get(simIndex).getSubscriptionId());
        }
      }
      sms.sendTextMessage(phone, null, msg, null, null);
      call.resolve();
    } catch (Exception e) {
      call.reject(e.getMessage());
    }
  }
}