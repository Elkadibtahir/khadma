package com.example.khadma.data;

import android.content.Context;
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
            db.execSQL("ALTER TABLE " + KhadmaContract.TABLE_PRESTATAIRES
                    + " ADD COLUMN " + KhadmaContract.COL_LATITUDE + " REAL");
            db.execSQL("ALTER TABLE " + KhadmaContract.TABLE_PRESTATAIRES
                    + " ADD COLUMN " + KhadmaContract.COL_LONGITUDE + " REAL");
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE " + KhadmaContract.TABLE_PRESTATAIRES
                    + " ADD COLUMN " + KhadmaContract.COL_STATUT_PRESTATAIRE
                    + " TEXT NOT NULL DEFAULT '" + KhadmaContract.PRESTATIAIRE_STATUT_EN_ATTENTE + "'");
            db.execSQL(KhadmaContract.SQL_CREER_CATEGORIES);
            db.execSQL(KhadmaContract.SQL_INDEX_CATEGORIE_NOM);
        }
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE " + KhadmaContract.TABLE_UTILISATEURS
                    + " ADD COLUMN " + KhadmaContract.COL_DATE_CREATION + " TEXT DEFAULT CURRENT_TIMESTAMP");
            db.execSQL("ALTER TABLE " + KhadmaContract.TABLE_PRESTATAIRES
                    + " ADD COLUMN " + KhadmaContract.COL_DATE_CREATION + " TEXT DEFAULT CURRENT_TIMESTAMP");
        }
    }
}
