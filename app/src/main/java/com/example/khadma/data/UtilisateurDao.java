package com.example.khadma.data;

import android.content.ContentValues;
import android.database.Cursor;

public class UtilisateurDao {

    private static final String REQUETE_SELECTION =
            "SELECT " + KhadmaContract.COL_ID + " AS _id, "
                    + KhadmaContract.COL_NOM + ", "
                    + KhadmaContract.COL_EMAIL + ", "
                    + KhadmaContract.COL_TELEPHONE + ", "
                    + KhadmaContract.COL_ROLE + ", "
                    + KhadmaContract.COL_VILLE
                    + " FROM " + KhadmaContract.TABLE_UTILISATEURS;

    private final KhadmaDbHelper dbHelper;

    public UtilisateurDao(KhadmaDbHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    public long ajouter(String nom, String email, String telephone, String role, String ville) {
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_NOM, nom);
        values.put(KhadmaContract.COL_EMAIL, email);
        values.put(KhadmaContract.COL_TELEPHONE, telephone);
        values.put(KhadmaContract.COL_ROLE, role);
        values.put(KhadmaContract.COL_VILLE, ville);
        return dbHelper.getWritableDatabase().insert(KhadmaContract.TABLE_UTILISATEURS, null, values);
    }

    public Cursor lister() {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " ORDER BY " + KhadmaContract.COL_NOM
                        + " COLLATE NOCASE, " + KhadmaContract.COL_ID,
                null);
    }

    public Cursor trouverParId(long id) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE " + KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public Cursor trouverParEmail(String email) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE " + KhadmaContract.COL_EMAIL + " = ?",
                new String[]{email});
    }

    public int modifier(long id, String nom, String email, String telephone, String role, String ville) {
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_NOM, nom);
        values.put(KhadmaContract.COL_EMAIL, email);
        values.put(KhadmaContract.COL_TELEPHONE, telephone);
        values.put(KhadmaContract.COL_ROLE, role);
        values.put(KhadmaContract.COL_VILLE, ville);
        return dbHelper.getWritableDatabase().update(
                KhadmaContract.TABLE_UTILISATEURS,
                values,
                KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public int supprimer(long id) {
        return dbHelper.getWritableDatabase().delete(
                KhadmaContract.TABLE_UTILISATEURS,
                KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public int compter() {
        Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + KhadmaContract.TABLE_UTILISATEURS, null);
        try {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        } finally {
            cursor.close();
        }
    }

    public int compterParRole(String role) {
        Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + KhadmaContract.TABLE_UTILISATEURS
                        + " WHERE " + KhadmaContract.COL_ROLE + " = ?",
                new String[]{role});
        try {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        } finally {
            cursor.close();
        }
    }

    public Cursor trouverParRole(String role) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE " + KhadmaContract.COL_ROLE + " = ?"
                        + " ORDER BY " + KhadmaContract.COL_NOM + " COLLATE NOCASE",
                new String[]{role});
    }
}
