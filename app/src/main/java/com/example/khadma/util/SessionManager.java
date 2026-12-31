package com.example.khadma.util;

import android.content.Context;
import android.content.SharedPreferences;

/** Ne conserve que l'identifiant : rôle et statut sont toujours relus dans la base. */
public final class SessionManager {

    private static final String PREFS_NAME = "khadma_session";
    private static final String KEY_ID = "session_utilisateur_id";

    private SessionManager() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static void ouvrirSession(Context context, long utilisateurId) {
        prefs(context).edit().putLong(KEY_ID, utilisateurId).apply();
    }

    /** -1 si personne n'est connecté. */
    public static long getId(Context context) {
        return prefs(context).getLong(KEY_ID, -1L);
    }

    public static void fermerSession(Context context) {
        prefs(context).edit().clear().apply();
    }
}
