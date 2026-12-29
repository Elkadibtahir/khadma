package com.example.khadma.data;

import android.content.ContentValues;
import android.database.Cursor;

public class PrestataireDao {

    private static final String REQUETE_SELECTION =
            "SELECT p." + KhadmaContract.COL_ID + " AS _id, "
                    + "p." + KhadmaContract.COL_UTILISATEUR_ID + ", "
                    + "p." + KhadmaContract.COL_METIER + ", "
                    + "p." + KhadmaContract.COL_DESCRIPTION + ", "
                    + "p." + KhadmaContract.COL_ZONE_INTERVENTION + ", "
                    + "p." + KhadmaContract.COL_NOTE_MOYENNE + ", "
                    + "p." + KhadmaContract.COL_NOMBRE_AVIS + ", "
                    + "p." + KhadmaContract.COL_LATITUDE + ", "
                    + "p." + KhadmaContract.COL_LONGITUDE + ", "
                    + "p." + KhadmaContract.COL_STATUT_PRESTATAIRE + ", "
                    + "u." + KhadmaContract.COL_NOM + " AS nom, "
                    + "u." + KhadmaContract.COL_EMAIL + " AS email, "
                    + "u." + KhadmaContract.COL_TELEPHONE + " AS telephone, "
                    + "u." + KhadmaContract.COL_VILLE + " AS ville "
                    + "FROM " + KhadmaContract.TABLE_PRESTATAIRES + " p "
                    + "INNER JOIN " + KhadmaContract.TABLE_UTILISATEURS + " u "
                    + "ON u." + KhadmaContract.COL_ID + " = p." + KhadmaContract.COL_UTILISATEUR_ID;

    private static final String ORDRE_PAR_DEFAUT =
            " ORDER BY p." + KhadmaContract.COL_NOTE_MOYENNE + " DESC, "
                    + "u." + KhadmaContract.COL_NOM + " COLLATE NOCASE";

    private final KhadmaDbHelper dbHelper;

    public PrestataireDao(KhadmaDbHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    public long ajouter(long utilisateurId, String metier, String description, String zoneIntervention) {
        return ajouter(utilisateurId, metier, description, zoneIntervention, null, null);
    }

    public long ajouter(long utilisateurId, String metier, String description, String zoneIntervention,
                        Double latitude, Double longitude) {
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_UTILISATEUR_ID, utilisateurId);
        values.put(KhadmaContract.COL_METIER, metier);
        values.put(KhadmaContract.COL_DESCRIPTION, description);
        values.put(KhadmaContract.COL_ZONE_INTERVENTION, zoneIntervention);
        values.put(KhadmaContract.COL_STATUT_PRESTATAIRE, KhadmaContract.PRESTATIAIRE_STATUT_EN_ATTENTE);
        if (latitude == null) {
            values.putNull(KhadmaContract.COL_LATITUDE);
        } else {
            values.put(KhadmaContract.COL_LATITUDE, latitude);
        }
        if (longitude == null) {
            values.putNull(KhadmaContract.COL_LONGITUDE);
        } else {
            values.put(KhadmaContract.COL_LONGITUDE, longitude);
        }
        return dbHelper.getWritableDatabase().insert(KhadmaContract.TABLE_PRESTATAIRES, null, values);
    }

    public Cursor lister() {
        return dbHelper.getReadableDatabase().rawQuery(REQUETE_SELECTION + ORDRE_PAR_DEFAUT, null);
    }

    public Cursor listerParMetier(String metier) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE p." + KhadmaContract.COL_METIER + " = ?" + ORDRE_PAR_DEFAUT,
                new String[]{metier});
    }

    public Cursor trouverParId(long id) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE p." + KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public Cursor trouverParUtilisateurId(long utilisateurId) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE p." + KhadmaContract.COL_UTILISATEUR_ID + " = ?",
                new String[]{String.valueOf(utilisateurId)});
    }

    public int modifier(long id, String metier, String description, String zoneIntervention) {
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_METIER, metier);
        values.put(KhadmaContract.COL_DESCRIPTION, description);
        values.put(KhadmaContract.COL_ZONE_INTERVENTION, zoneIntervention);
        return dbHelper.getWritableDatabase().update(
                KhadmaContract.TABLE_PRESTATAIRES,
                values,
                KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public int modifier(long id, String metier, String description, String zoneIntervention,
                        Double latitude, Double longitude) {
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_METIER, metier);
        values.put(KhadmaContract.COL_DESCRIPTION, description);
        values.put(KhadmaContract.COL_ZONE_INTERVENTION, zoneIntervention);
        if (latitude == null) {
            values.putNull(KhadmaContract.COL_LATITUDE);
        } else {
            values.put(KhadmaContract.COL_LATITUDE, latitude);
        }
        if (longitude == null) {
            values.putNull(KhadmaContract.COL_LONGITUDE);
        } else {
            values.put(KhadmaContract.COL_LONGITUDE, longitude);
        }
        return dbHelper.getWritableDatabase().update(
                KhadmaContract.TABLE_PRESTATAIRES,
                values,
                KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public int compter() {
        Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + KhadmaContract.TABLE_PRESTATAIRES, null);
        try {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        } finally {
            cursor.close();
        }
    }

    public int compterParStatut(String statut) {
        Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + KhadmaContract.TABLE_PRESTATAIRES
                        + " WHERE " + KhadmaContract.COL_STATUT_PRESTATAIRE + " = ?",
                new String[]{statut});
        try {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        } finally {
            cursor.close();
        }
    }

    public Cursor listerApprouves() {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE p." + KhadmaContract.COL_STATUT_PRESTATAIRE + " = ?"
                        + ORDRE_PAR_DEFAUT,
                new String[]{KhadmaContract.PRESTATIAIRE_STATUT_APPROUVE});
    }

    public Cursor listerApprouvesParMetier(String metier) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE p." + KhadmaContract.COL_STATUT_PRESTATAIRE + " = ?"
                        + " AND p." + KhadmaContract.COL_METIER + " = ?" + ORDRE_PAR_DEFAUT,
                new String[]{KhadmaContract.PRESTATIAIRE_STATUT_APPROUVE, metier});
    }

    public Cursor listerParStatut(String statut) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE p." + KhadmaContract.COL_STATUT_PRESTATAIRE + " = ?"
                        + ORDRE_PAR_DEFAUT,
                new String[]{statut});
    }

    public int changerStatut(long id, String statut) {
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_STATUT_PRESTATAIRE, statut);
        return dbHelper.getWritableDatabase().update(
                KhadmaContract.TABLE_PRESTATAIRES,
                values,
                KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public int modifierNoteMoyenne(long id, double noteMoyenne, int nombreAvis) {
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_NOTE_MOYENNE, noteMoyenne);
        values.put(KhadmaContract.COL_NOMBRE_AVIS, nombreAvis);
        return dbHelper.getWritableDatabase().update(
                KhadmaContract.TABLE_PRESTATAIRES,
                values,
                KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public int compterParStatutAvecDate(String statut, String dateDebut, String dateFin) {
        Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + KhadmaContract.TABLE_PRESTATAIRES
                        + " WHERE " + KhadmaContract.COL_STATUT_PRESTATAIRE + " = ?"
                        + " AND date(" + KhadmaContract.COL_DATE_CREATION + ") >= date(?)"
                        + " AND date(" + KhadmaContract.COL_DATE_CREATION + ") <= date(?)",
                new String[]{statut, dateDebut, dateFin});
        try {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        } finally {
            cursor.close();
        }
    }

    public int supprimer(long id) {
        return dbHelper.getWritableDatabase().delete(
                KhadmaContract.TABLE_PRESTATAIRES,
                KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }
}
