package com.example.khadma.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Petits utilitaires SQL partagés par les DAO. */
final class Sql {

    private Sql() {
    }

    static long entier(SQLiteDatabase db, String sql, Object... args) {
        Cursor cursor = db.rawQuery(sql, texte(args));
        try {
            return cursor.moveToFirst() ? cursor.getLong(0) : 0L;
        } finally {
            cursor.close();
        }
    }

    static boolean existe(SQLiteDatabase db, String sql, Object... args) {
        Cursor cursor = db.rawQuery(sql, texte(args));
        try {
            return cursor.moveToFirst();
        } finally {
            cursor.close();
        }
    }

    static String[] texte(Object... args) {
        String[] resultat = new String[args.length];
        for (int i = 0; i < args.length; i++) {
            resultat[i] = String.valueOf(args[i]);
        }
        return resultat;
    }

    /** Condition « colonne texte UTC comprise entre deux horodatages en millisecondes ». */
    static String entre(String colonne) {
        return "CAST(strftime('%s', " + colonne + ") AS INTEGER) * 1000"
                + " BETWEEN CAST(? AS INTEGER) AND CAST(? AS INTEGER)";
    }

    /** Valeur UTC au format de CURRENT_TIMESTAMP, pour les colonnes ajoutées sans DEFAULT. */
    static String maintenant() {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        return format.format(new Date());
    }

    static int modifier(SQLiteDatabase db, String table, long id, ContentValues values) {
        return db.update(table, values, KhadmaContract.COL_ID + " = ?", texte(id));
    }
}
