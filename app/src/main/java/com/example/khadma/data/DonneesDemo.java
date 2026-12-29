package com.example.khadma.data;

import android.content.ContentValues;
import android.database.Cursor;

public final class DonneesDemo {

    private DonneesDemo() {
    }

    public static void assurerAdmin(KhadmaDbHelper dbHelper) {
        UtilisateurDao utilisateurDao = new UtilisateurDao(dbHelper);
        Cursor cursor = utilisateurDao.trouverParRole(KhadmaContract.ROLE_ADMIN);
        try {
            if (cursor.moveToFirst()) {
                return;
            }
        } finally {
            cursor.close();
        }
        utilisateurDao.ajouter("Administrateur", "admin@khadma.local", "0600000000",
                KhadmaContract.ROLE_ADMIN, "Casablanca");
    }

    public static void assurerCategories(KhadmaDbHelper dbHelper) {
        Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + KhadmaContract.TABLE_CATEGORIES, null);
        try {
            if (cursor.moveToFirst() && cursor.getInt(0) > 0) {
                return;
            }
        } finally {
            cursor.close();
        }
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_CATEGORIE_NOM, KhadmaContract.METIER_PLOMBERIE);
        values.put(KhadmaContract.COL_CATEGORIE_DESCRIPTION, "Travaux de plomberie et sanitaires");
        dbHelper.getWritableDatabase().insert(KhadmaContract.TABLE_CATEGORIES, null, values);
        values.clear();
        values.put(KhadmaContract.COL_CATEGORIE_NOM, KhadmaContract.METIER_ELECTRICITE);
        values.put(KhadmaContract.COL_CATEGORIE_DESCRIPTION, "Installation et depannage electrique");
        dbHelper.getWritableDatabase().insert(KhadmaContract.TABLE_CATEGORIES, null, values);
        values.clear();
        values.put(KhadmaContract.COL_CATEGORIE_NOM, KhadmaContract.METIER_TECHNICIEN);
        values.put(KhadmaContract.COL_CATEGORIE_DESCRIPTION, "Maintenance generale et petits travaux");
        dbHelper.getWritableDatabase().insert(KhadmaContract.TABLE_CATEGORIES, null, values);
    }
}
