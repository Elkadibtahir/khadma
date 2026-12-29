package com.example.khadma.util;

import android.content.Context;
import android.content.SharedPreferences;

public final class SessionManager {
    public static final String ROLE_CLIENT = "CLIENT";
    public static final String ROLE_PRESTATAIRE = "PRESTATAIRE";

    private static final String PREFS_NAME = "khadma_session";
    private static final String KEY_CONNECTE = "session_active";
    private static final String KEY_ID = "utilisateur_id";
    private static final String KEY_NOM = "utilisateur_nom";
    private static final String KEY_EMAIL = "utilisateur_email";
    private static final String KEY_ROLE = "utilisateur_role";

    private SessionManager() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static String nouvelIdentifiant() {
        return "USR-" + System.currentTimeMillis();
    }

    public static void ouvrirSession(Context context, String id, String nom, String email, String role) {
        prefs(context).edit()
                .putBoolean(KEY_CONNECTE, true)
                .putString(KEY_ID, id)
                .putString(KEY_NOM, nom)
                .putString(KEY_EMAIL, email)
                .putString(KEY_ROLE, role)
                .apply();
    }

    public static boolean estConnecte(Context context) {
        SharedPreferences prefs = prefs(context);
        return prefs.getBoolean(KEY_CONNECTE, false) && prefs.getString(KEY_ID, null) != null;
    }

    public static String getId(Context context) {
        return prefs(context).getString(KEY_ID, null);
    }

    public static String getNom(Context context) {
        return prefs(context).getString(KEY_NOM, null);
    }

    public static String getEmail(Context context) {
        return prefs(context).getString(KEY_EMAIL, null);
    }

    public static String getRole(Context context) {
        return prefs(context).getString(KEY_ROLE, ROLE_CLIENT);
    }

    public static void fermerSession(Context context) {
        prefs(context).edit().clear().apply();
    }
}
