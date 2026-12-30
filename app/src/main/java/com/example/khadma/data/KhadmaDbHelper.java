package com.example.khadma.data;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class KhadmaDbHelper extends SQLiteOpenHelper {

    public KhadmaDbHelper(Context context) {
        super(context, KhadmaContract.NOM_BASE, null, KhadmaContract.VERSION_BASE);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        for (String instruction : KhadmaContract.SQL_CREATION) {
            db.execSQL(instruction);
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            ajouterColonneSiAbsente(db, KhadmaContract.TABLE_PRESTATAIRES,
                    KhadmaContract.COL_LATITUDE, "REAL");
            ajouterColonneSiAbsente(db, KhadmaContract.TABLE_PRESTATAIRES,
                    KhadmaContract.COL_LONGITUDE, "REAL");
        }
        if (oldVersion < 3) {
            ajouterColonneSiAbsente(db, KhadmaContract.TABLE_PRESTATAIRES,
                    KhadmaContract.COL_STATUT_PRESTATAIRE,
                    "TEXT NOT NULL DEFAULT '" + KhadmaContract.PRESTATIAIRE_STATUT_EN_ATTENTE + "'");
            db.execSQL(KhadmaContract.SQL_CREER_CATEGORIES);
            db.execSQL(KhadmaContract.SQL_INDEX_CATEGORIE_NOM);
        }
        if (oldVersion < 5) {
            assurerColonneDateCreation(db);
        }
    }

    private static void assurerColonneDateCreation(SQLiteDatabase db) {
        ajouterColonneSiAbsente(db, KhadmaContract.TABLE_UTILISATEURS,
                KhadmaContract.COL_DATE_CREATION, "TEXT");
        ajouterColonneSiAbsente(db, KhadmaContract.TABLE_PRESTATAIRES,
                KhadmaContract.COL_DATE_CREATION, "TEXT");
        db.execSQL("UPDATE " + KhadmaContract.TABLE_UTILISATEURS
                + " SET " + KhadmaContract.COL_DATE_CREATION + " = CURRENT_TIMESTAMP"
                + " WHERE " + KhadmaContract.COL_DATE_CREATION + " IS NULL");
        db.execSQL("UPDATE " + KhadmaContract.TABLE_PRESTATAIRES
                + " SET " + KhadmaContract.COL_DATE_CREATION + " = CURRENT_TIMESTAMP"
                + " WHERE " + KhadmaContract.COL_DATE_CREATION + " IS NULL");
    }

    private static void ajouterColonneSiAbsente(SQLiteDatabase db, String table,
                                                 String colonne, String definition) {
        if (!colonneExiste(db, table, colonne)) {
            db.execSQL("ALTER TABLE " + table + " ADD COLUMN " + colonne + " " + definition);
        }
    }

    private static boolean colonneExiste(SQLiteDatabase db, String table, String colonne) {
        Cursor cursor = db.rawQuery("PRAGMA table_info(" + table + ")", null);
        try {
            int indexNom = cursor.getColumnIndexOrThrow("name");
            while (cursor.moveToNext()) {
                if (colonne.equalsIgnoreCase(cursor.getString(indexNom))) {
                    return true;
                }
            }
            return false;
        } finally {
            cursor.close();
        }
    }
}
