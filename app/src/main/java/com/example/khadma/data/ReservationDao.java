package com.example.khadma.data;

import android.content.ContentValues;
import android.database.Cursor;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class ReservationDao {

    private static final String REQUETE_SELECTION =
            "SELECT r." + KhadmaContract.COL_ID + " AS _id, "
                    + "r." + KhadmaContract.COL_CLIENT_ID + ", "
                    + "r." + KhadmaContract.COL_PRESTATAIRE_ID + ", "
                    + "r." + KhadmaContract.COL_DISPONIBILITE_ID + ", "
                    + "r." + KhadmaContract.COL_DATE_RESERVATION + ", "
                    + "r." + KhadmaContract.COL_HEURE_DEBUT + ", "
                    + "r." + KhadmaContract.COL_HEURE_FIN + ", "
                    + "r." + KhadmaContract.COL_ADRESSE + ", "
                    + "r." + KhadmaContract.COL_NOTE_CLIENT + ", "
                    + "r." + KhadmaContract.COL_STATUT + ", "
                    + "c." + KhadmaContract.COL_NOM + " AS nom_client, "
                    + "c." + KhadmaContract.COL_TELEPHONE + " AS telephone_client, "
                    + "p." + KhadmaContract.COL_METIER + " AS metier, "
                    + "pu." + KhadmaContract.COL_NOM + " AS nom_prestataire, "
                    + "pu." + KhadmaContract.COL_TELEPHONE + " AS telephone_prestataire "
                    + "FROM " + KhadmaContract.TABLE_RESERVATIONS + " r "
                    + "INNER JOIN " + KhadmaContract.TABLE_UTILISATEURS + " c "
                    + "ON c." + KhadmaContract.COL_ID + " = r." + KhadmaContract.COL_CLIENT_ID + " "
                    + "INNER JOIN " + KhadmaContract.TABLE_PRESTATAIRES + " p "
                    + "ON p." + KhadmaContract.COL_ID + " = r." + KhadmaContract.COL_PRESTATAIRE_ID + " "
                    + "INNER JOIN " + KhadmaContract.TABLE_UTILISATEURS + " pu "
                    + "ON pu." + KhadmaContract.COL_ID + " = p." + KhadmaContract.COL_UTILISATEUR_ID;

    private static final String ORDRE_PAR_DEFAUT =
            " ORDER BY r." + KhadmaContract.COL_DATE_RESERVATION + " DESC, "
                    + "r." + KhadmaContract.COL_HEURE_DEBUT + " DESC, "
                    + "r." + KhadmaContract.COL_ID + " DESC";

    private final KhadmaDbHelper dbHelper;

    public ReservationDao(KhadmaDbHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    public long ajouter(long clientId, long prestataireId, Long disponibiliteId,
                        String dateReservation, String heureDebut, String heureFin,
                        String adresse, String noteClient) {
        return ajouter(clientId, prestataireId, disponibiliteId, dateReservation,
                heureDebut, heureFin, adresse, noteClient, KhadmaContract.STATUT_EN_ATTENTE);
    }

    public long ajouter(long clientId, long prestataireId, Long disponibiliteId,
                        String dateReservation, String heureDebut, String heureFin,
                        String adresse, String noteClient, String statut) {
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_CLIENT_ID, clientId);
        values.put(KhadmaContract.COL_PRESTATAIRE_ID, prestataireId);
        if (disponibiliteId == null) {
            values.putNull(KhadmaContract.COL_DISPONIBILITE_ID);
        } else {
            values.put(KhadmaContract.COL_DISPONIBILITE_ID, disponibiliteId);
        }
        values.put(KhadmaContract.COL_DATE_RESERVATION, dateReservation);
        values.put(KhadmaContract.COL_HEURE_DEBUT, heureDebut);
        values.put(KhadmaContract.COL_HEURE_FIN, heureFin);
        values.put(KhadmaContract.COL_ADRESSE, adresse);
        values.put(KhadmaContract.COL_NOTE_CLIENT, noteClient);
        values.put(KhadmaContract.COL_STATUT, statut);
        return dbHelper.getWritableDatabase().insert(KhadmaContract.TABLE_RESERVATIONS, null, values);
    }

    public Cursor lister() {
        return dbHelper.getReadableDatabase().rawQuery(REQUETE_SELECTION + ORDRE_PAR_DEFAUT, null);
    }

    public Cursor listerParClient(long clientId) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE r." + KhadmaContract.COL_CLIENT_ID + " = ?" + ORDRE_PAR_DEFAUT,
                new String[]{String.valueOf(clientId)});
    }

    public Cursor listerParPrestataire(long prestataireId) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE r." + KhadmaContract.COL_PRESTATAIRE_ID + " = ?" + ORDRE_PAR_DEFAUT,
                new String[]{String.valueOf(prestataireId)});
    }

    public Cursor listerParClientEtStatut(long clientId, String statut) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE r." + KhadmaContract.COL_CLIENT_ID + " = ?"
                        + " AND r." + KhadmaContract.COL_STATUT + " = ?" + ORDRE_PAR_DEFAUT,
                new String[]{String.valueOf(clientId), statut});
    }

    public Cursor listerParPrestataireEtStatut(long prestataireId, String statut) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE r." + KhadmaContract.COL_PRESTATAIRE_ID + " = ?"
                        + " AND r." + KhadmaContract.COL_STATUT + " = ?" + ORDRE_PAR_DEFAUT,
                new String[]{String.valueOf(prestataireId), statut});
    }

    public Cursor trouverParId(long id) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE r." + KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public int modifier(long id, Long disponibiliteId, String dateReservation,
                        String heureDebut, String heureFin, String adresse,
                        String noteClient, String statut) {
        ContentValues values = new ContentValues();
        if (disponibiliteId == null) {
            values.putNull(KhadmaContract.COL_DISPONIBILITE_ID);
        } else {
            values.put(KhadmaContract.COL_DISPONIBILITE_ID, disponibiliteId);
        }
        values.put(KhadmaContract.COL_DATE_RESERVATION, dateReservation);
        values.put(KhadmaContract.COL_HEURE_DEBUT, heureDebut);
        values.put(KhadmaContract.COL_HEURE_FIN, heureFin);
        values.put(KhadmaContract.COL_ADRESSE, adresse);
        values.put(KhadmaContract.COL_NOTE_CLIENT, noteClient);
        values.put(KhadmaContract.COL_STATUT, statut);
        return dbHelper.getWritableDatabase().update(
                KhadmaContract.TABLE_RESERVATIONS,
                values,
                KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public int modifierStatut(long id, String statut) {
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_STATUT, statut);
        return dbHelper.getWritableDatabase().update(
                KhadmaContract.TABLE_RESERVATIONS,
                values,
                KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public int supprimer(long id) {
        return dbHelper.getWritableDatabase().delete(
                KhadmaContract.TABLE_RESERVATIONS,
                KhadmaContract.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public int compter() {
        Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + KhadmaContract.TABLE_RESERVATIONS, null);
        try {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        } finally {
            cursor.close();
        }
    }

    public int compterTousAvecDate(String dateDebut, String dateFin) {
        Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + KhadmaContract.TABLE_RESERVATIONS
                        + " WHERE date(" + KhadmaContract.COL_DATE_RESERVATION + ") >= date(?)"
                        + " AND date(" + KhadmaContract.COL_DATE_RESERVATION + ") <= date(?)",
                new String[]{dateDebut, dateFin});
        try {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        } finally {
            cursor.close();
        }
    }

    public int compterParStatutAvecDate(String statut, String dateDebut, String dateFin) {
        Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + KhadmaContract.TABLE_RESERVATIONS
                        + " WHERE " + KhadmaContract.COL_STATUT + " = ?"
                        + " AND date(" + KhadmaContract.COL_DATE_RESERVATION + ") >= date(?)"
                        + " AND date(" + KhadmaContract.COL_DATE_RESERVATION + ") <= date(?)",
                new String[]{statut, dateDebut, dateFin});
        try {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        } finally {
            cursor.close();
        }
    }

    public Cursor listerParDateAvecLimite(int limite) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + ORDRE_PAR_DEFAUT + " LIMIT ?",
                new String[]{String.valueOf(limite)});
    }

    public Map<String, Integer> compterParMois(int nombreMois) {
        Map<String, Integer> comptes = new LinkedHashMap<>();
        if (nombreMois <= 0) {
            return comptes;
        }
        Calendar calendrier = Calendar.getInstance();
        calendrier.set(Calendar.DAY_OF_MONTH, 1);
        calendrier.add(Calendar.MONTH, -(nombreMois - 1));
        SimpleDateFormat formatCle = new SimpleDateFormat("yyyy-MM", Locale.US);
        String moisDebut = formatCle.format(calendrier.getTime());
        for (int i = 0; i < nombreMois; i++) {
            comptes.put(formatCle.format(calendrier.getTime()), 0);
            calendrier.add(Calendar.MONTH, 1);
        }

        Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                "SELECT substr(" + KhadmaContract.COL_DATE_RESERVATION + ", 1, 7) AS mois,"
                        + " COUNT(*) FROM " + KhadmaContract.TABLE_RESERVATIONS
                        + " WHERE substr(" + KhadmaContract.COL_DATE_RESERVATION + ", 1, 7) >= ?"
                        + " GROUP BY mois",
                new String[]{moisDebut});
        try {
            int idxMois = cursor.getColumnIndexOrThrow("mois");
            while (cursor.moveToNext()) {
                String mois = cursor.getString(idxMois);
                if (comptes.containsKey(mois)) {
                    comptes.put(mois, cursor.getInt(1));
                }
            }
        } finally {
            cursor.close();
        }
        return comptes;
    }
}
