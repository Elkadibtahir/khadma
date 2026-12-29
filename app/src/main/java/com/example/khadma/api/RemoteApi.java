package com.example.khadma.api;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class RemoteApi {

    private static final String ENDPOINT = "https://api.khadma.local/prestataires";
    private static final int TIMEOUT_MS = 10000;

    public interface Callback {
        void onResult(List<PrestataireDto> prestataires, boolean success);
    }

    public static void fetchPrestataires(final Callback callback) {
        new Thread(() -> {
            List<PrestataireDto> result = new ArrayList<>();
            HttpURLConnection conn = null;
            boolean httpOk = false;
            try {
                URL url = new URL(ENDPOINT);
                conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(TIMEOUT_MS);
                conn.setReadTimeout(TIMEOUT_MS);
                conn.setRequestMethod("GET");
                conn.setRequestProperty("Accept", "application/json");
                int code = conn.getResponseCode();
                httpOk = (code == HttpURLConnection.HTTP_OK);
                if (httpOk) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line);
                    }
                    reader.close();
                    JSONArray arr = new JSONArray(sb.toString());
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject o = arr.getJSONObject(i);
                        PrestataireDto dto = new PrestataireDto();
                        dto.id = o.optLong("id", 0L);
                        dto.nom = o.optString("nom", "");
                        dto.metier = o.optString("metier", "");
                        dto.ville = o.optString("ville", "");
                        dto.note = o.optDouble("note", 0.0);
                        result.add(dto);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
            final List<PrestataireDto> finalResult = result;
            final boolean finalSuccess = httpOk;
            new Handler(Looper.getMainLooper()).post(() -> callback.onResult(finalResult, finalSuccess));
        }).start();
    }
}
