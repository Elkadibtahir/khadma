package com.example.khadma.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

public class CategorieDao {

    private static final String REQUETE_SELECTION =
            "SELECT " + KhadmaContract.COL_ID + " AS _id, "
                    + KhadmaContract.COL_CATEGORIE_NOM + ", "
                    + KhadmaContract.COL_CATEGORIE_DESCRIPTION
                    + " FROM " + KhadmaContract.TABLE_CATEGORIES;

    private final KhadmaDbHelper dbHelper;

    public CategorieDao(KhadmaDbHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    /** Retourne -1 si le nom est vide ou déjà utilisé. */
    public long insertCategory(String nom, String description) {
        if (nom == null || nom.trim().isEmpty() || nomExiste(nom.trim(), -1L)) {
            return -1L;
        }
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_CATEGORIE_NOM, nom.trim());
        values.put(KhadmaContract.COL_CATEGORIE_DESCRIPTION, description);
        return dbHelper.getWritableDatabase().insert(KhadmaContract.TABLE_CATEGORIES, null, values);
    }

    public Cursor getAllCategories() {
        return dbHelper.getReadableDatabase().rawQuery(REQUETE_SELECTION + " ORDER BY "
                + KhadmaContract.COL_CATEGORIE_NOM + " COLLATE NOCASE", null);
    }

    public Cursor getCategoryById(long id) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE " + KhadmaContract.COL_ID + " = ?", Sql.texte(id));
    }

    public List<String> getCategoryNames() {
        List<String> noms = new ArrayList<>();
        Cursor cursor = getAllCategories();
        try {
            while (cursor.moveToNext()) {
                noms.add(cursor.getString(1));
            }
        } finally {
            cursor.close();
        }
        return noms;
    }

    /** Le renommage est répercuté sur le métier des prestataires concernés. */
    public int updateCategory(long id, String nom, String description) {
        if (nom == null || nom.trim().isEmpty() || nomExiste(nom.trim(), id)) {
            return 0;
        }
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            String ancien = nomDe(id);
            if (ancien == null) {
                return 0;
            }
            ContentValues values = new ContentValues();
            values.put(KhadmaContract.COL_CATEGORIE_NOM, nom.trim());
            values.put(KhadmaContract.COL_CATEGORIE_DESCRIPTION, description);
            int lignes = Sql.modifier(db, KhadmaContract.TABLE_CATEGORIES, id, values);
            ContentValues metier = new ContentValues();
            metier.put(KhadmaContract.COL_METIER, nom.trim());
            db.update(KhadmaContract.TABLE_PRESTATAIRES, metier,
                    KhadmaContract.COL_METIER + " = ?", new String[]{ancien});
            db.setTransactionSuccessful();
            return lignes;
        } finally {
            db.endTransaction();
        }
    }

    /** Refusée (0) tant qu'un prestataire utilise la catégorie. */
    public int deleteCategory(long id) {
        String nom = nomDe(id);
        if (nom == null || Sql.existe(dbHelper.getReadableDatabase(),
                "SELECT 1 FROM " + KhadmaContract.TABLE_PRESTATAIRES
                        + " WHERE " + KhadmaContract.COL_METIER + " = ?", nom)) {
            return 0;
        }
        return dbHelper.getWritableDatabase().delete(KhadmaContract.TABLE_CATEGORIES,
                KhadmaContract.COL_ID + " = ?", Sql.texte(id));
    }

    private String nomDe(long id) {
        Cursor cursor = getCategoryById(id);
        try {
            return cursor.moveToFirst() ? cursor.getString(1) : null;
        } finally {
            cursor.close();
        }
    }

    private boolean nomExiste(String nom, long idExclu) {
        return Sql.existe(dbHelper.getReadableDatabase(),
                "SELECT 1 FROM " + KhadmaContract.TABLE_CATEGORIES
                        + " WHERE " + KhadmaContract.COL_CATEGORIE_NOM + " = ? COLLATE NOCASE AND "
                        + KhadmaContract.COL_ID + " != ?", nom, idExclu);
    }
}
