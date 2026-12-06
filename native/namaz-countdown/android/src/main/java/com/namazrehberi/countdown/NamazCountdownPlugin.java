package com.namazrehberi.countdown;

import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * JS tarafı: Capacitor.Plugins.NamazCountdown.start({ place, events }) / stop() / status().
 * events: [{ key, title, name, hm, day, ms, cur, dayMs }]
 *   ms     : vaktin epoch milisaniyesi
 *   cur    : vakit girince gösterilecek "mevcut vakit" metni (örn. "İkindi vakti")
 *   dayMs  : vaktin ait olduğu günün yerel gece yarısı (epoch ms)
 * Mevcut vakti bulabilmek için listede geçmiş vakitler de (dünden başlayarak) bulunmalıdır.
 */
@CapacitorPlugin(name = "NamazCountdown")
public class NamazCountdownPlugin extends Plugin {

    @PluginMethod
    public void start(PluginCall call) {
        JSArray arr = call.getArray("events");
        if (arr == null) {
            call.reject("events gerekli");
            return;
        }
        String place = call.getString("place", "");
        List<PrayerSchedule.Event> list = new ArrayList<PrayerSchedule.Event>();
        try {
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                list.add(new PrayerSchedule.Event(
                    o.optString("key", ""),
                    o.optString("title", ""),
                    o.optString("name", ""),
                    o.optString("hm", ""),
                    o.optString("day", ""),
                    o.getLong("ms"),
                    o.optString("cur", o.optString("name", "")),
                    o.optLong("dayMs", 0L)
                ));
            }
        } catch (JSONException e) {
            call.reject("events biçimi hatalı: " + e.getMessage());
            return;
        }
        PrayerSchedule s = PrayerSchedule.of(list);
        CountdownEngine.save(getContext(), s.serialize(), place);
        CountdownEngine.setEnabled(getContext(), true);
        CountdownEngine.apply(getContext());
        call.resolve(statusObject());
    }

    @PluginMethod
    public void stop(PluginCall call) {
        CountdownEngine.setEnabled(getContext(), false);
        CountdownEngine.cancelAll(getContext());
        call.resolve(statusObject());
    }

    @PluginMethod
    public void status(PluginCall call) {
        call.resolve(statusObject());
    }

    private JSObject statusObject() {
        PrayerSchedule s = CountdownEngine.schedule(getContext());
        PrayerSchedule.Event next = s.next(System.currentTimeMillis());
        JSObject ret = new JSObject();
        ret.put("enabled", CountdownEngine.isEnabled(getContext()));
        ret.put("count", s.size());
        ret.put("nextMs", next == null ? -1L : next.ms);
        return ret;
    }
}
