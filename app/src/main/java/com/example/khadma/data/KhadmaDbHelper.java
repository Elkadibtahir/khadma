package com.example.khadma.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.khadma.util.MotDePasse;

public class KhadmaDbHelper extends SQLiteOpenHelper {

    public static final String ADMIN_EMAIL = "admin@khadma.local";
    public static final String ADMIN_MOT_DE_PASSE_INITIAL = "Admin123!";

    public KhadmaDbHelper(Context context) {
        this(context, KhadmaContract.NOM_BASE);
    }

    KhadmaDbHelper(Context context, String nomBase) {
        super(context, nomBase, null, KhadmaContract.VERSION_BASE);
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
        insererCategoriesInitiales(db);
        assurerAdmin(db);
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
            insererCategoriesInitiales(db);
        }
        if (oldVersion < 5) {
            ajouterDateCreation(db, KhadmaContract.TABLE_UTILISATEURS);
            ajouterDateCreation(db, KhadmaContract.TABLE_PRESTATAIRES);
        }
        if (oldVersion < 6) {
            ajouterColonneSiAbsente(db, KhadmaContract.TABLE_UTILISATEURS,
                    KhadmaContract.COL_MOT_DE_PASSE, "TEXT");
            ajouterColonneSiAbsente(db, KhadmaContract.TABLE_UTILISATEURS,
                    KhadmaContract.COL_ACTIF, "INTEGER NOT NULL DEFAULT 1");
            ajouterColonneSiAbsente(db, KhadmaContract.TABLE_PRESTATAIRES,
                    KhadmaContract.COL_MOTIF_STATUT, "TEXT");
            ajouterDateCreation(db, KhadmaContract.TABLE_RESERVATIONS);
            db.execSQL(KhadmaContract.SQL_CREER_ADMIN_LOGS);
        }
        assurerAdmin(db);
    }

    private static void insererCategoriesInitiales(SQLiteDatabase db) {
        String[][] categories = {
                {KhadmaContract.METIER_PLOMBERIE, "Travaux de plomberie et sanitaires"},
                {KhadmaContract.METIER_ELECTRICITE, "Installation et dépannage électrique"},
                {KhadmaContract.METIER_TECHNICIEN, "Maintenance générale et petits travaux"}
        };
        for (String[] categorie : categories) {
            ContentValues values = new ContentValues();
            values.put(KhadmaContract.COL_CATEGORIE_NOM, categorie[0]);
            values.put(KhadmaContract.COL_CATEGORIE_DESCRIPTION, categorie[1]);
            db.insertWithOnConflict(KhadmaContract.TABLE_CATEGORIES, null, values,
                    SQLiteDatabase.CONFLICT_IGNORE);
        }
    }

    /** Garantit un compte administrateur par défaut doté d'un mot de passe. */
    private static void assurerAdmin(SQLiteDatabase db) {
        Cursor cursor = db.rawQuery("SELECT " + KhadmaContract.COL_ID + ", "
                        + KhadmaContract.COL_MOT_DE_PASSE + " FROM " + KhadmaContract.TABLE_UTILISATEURS
                        + " WHERE " + KhadmaContract.COL_ROLE + " = ?",
                new String[]{KhadmaContract.ROLE_ADMIN});
        try {
            if (cursor.moveToFirst()) {
                do {
                    if (cursor.isNull(1)) {
                        ContentValues values = new ContentValues();
                        values.put(KhadmaContract.COL_MOT_DE_PASSE,
                                MotDePasse.hacher(ADMIN_MOT_DE_PASSE_INITIAL));
                        db.update(KhadmaContract.TABLE_UTILISATEURS, values,
                                KhadmaContract.COL_ID + " = ?",
                                new String[]{String.valueOf(cursor.getLong(0))});
                    }
                } while (cursor.moveToNext());
                return;
            }
        } finally {
            cursor.close();
        }
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_NOM, "Administrateur");
        values.put(KhadmaContract.COL_EMAIL, ADMIN_EMAIL);
        values.put(KhadmaContract.COL_ROLE, KhadmaContract.ROLE_ADMIN);
        values.put(KhadmaContract.COL_MOT_DE_PASSE, MotDePasse.hacher(ADMIN_MOT_DE_PASSE_INITIAL));
        db.insert(KhadmaContract.TABLE_UTILISATEURS, null, values);
    }

    private static void ajouterDateCreation(SQLiteDatabase db, String table) {
        ajouterColonneSiAbsente(db, table, KhadmaContract.COL_DATE_CREATION, "TEXT");
        db.execSQL("UPDATE " + table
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
