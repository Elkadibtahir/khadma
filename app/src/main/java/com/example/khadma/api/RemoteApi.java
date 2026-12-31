package com.example.khadma.api;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Service REST/JSON de géocodage (Open-Meteo, sans clé) : ville vers coordonnées.
 * Seul le nom de la ville est envoyé. Les appels sont bloquants : thread secondaire obligatoire.
 */
public final class RemoteApi {

    private static final String ENDPOINT = "https://geocoding-api.open-meteo.com/v1/search";
    private static final int TIMEOUT_MS = 8000;

    public static class ErreurHttp extends IOException {
        public ErreurHttp(int code) {
            super("HTTP " + code);
        }
    }

    private RemoteApi() {
    }

    /** Retourne {latitude, longitude}, ou null si la ville est inconnue du service. */
    public static double[] geocoder(String ville) throws IOException, JSONException {
        URL url = new URL(ENDPOINT + "?count=1&language=fr&format=json&name="
                + URLEncoder.encode(ville, "UTF-8"));
        HttpURLConnection connexion = (HttpURLConnection) url.openConnection();
        try {
            connexion.setConnectTimeout(TIMEOUT_MS);
            connexion.setReadTimeout(TIMEOUT_MS);
            connexion.setRequestProperty("Accept", "application/json");
            int code = connexion.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                throw new ErreurHttp(code);
            }
            StringBuilder corps = new StringBuilder();
            try (BufferedReader lecteur = new BufferedReader(new InputStreamReader(
                    connexion.getInputStream(), StandardCharsets.UTF_8))) {
                String ligne;
                while ((ligne = lecteur.readLine()) != null) {
                    corps.append(ligne);
                }
            }
            JSONArray resultats = new JSONObject(corps.toString()).optJSONArray("results");
            if (resultats == null || resultats.length() == 0) {
                return null;
            }
            JSONObject premier = resultats.getJSONObject(0);
            return new double[]{premier.getDouble("latitude"), premier.getDouble("longitude")};
        } finally {
            connexion.disconnect();
        }
    }
}
