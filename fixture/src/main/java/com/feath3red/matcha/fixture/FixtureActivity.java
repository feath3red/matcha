package com.feath3red.matcha.fixture;

import android.app.Activity;
import android.os.Bundle;
import android.telephony.TelephonyManager;
import android.util.Log;
import android.widget.TextView;
import java.util.Locale;
import okhttp3.Request;

/** Reports the region the way an app sees it. */
public class FixtureActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        TelephonyManager phone = getSystemService(TelephonyManager.class);
        Request request = new Request.Builder()
            .url("https://www.tiktok.com/?aid=1&carrier_region=ZZ&mcc_mnc=00000&app_language=zz")
            .header("sys_region", "ZZ")
            .addHeader("region", "ZZ")
            .build();
        String report = "sim=" + phone.getSimCountryIso() + " network=" + phone.getNetworkCountryIso()
            + " simOperator=" + phone.getSimOperator() + " networkOperator=" + phone.getNetworkOperator()
            + " locale=" + Locale.getDefault() + " format=" + Locale.getDefault(Locale.Category.FORMAT)
            + " url=" + request.url() + " sys_region=" + request.header("sys_region") + " region=" + request.header("region");
        Log.i("MatchaFixture", report);
        TextView text = new TextView(this);
        text.setText(report);
        setContentView(text);
    }
}
