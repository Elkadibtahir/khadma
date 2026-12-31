package com.example.khadma.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.khadma.modele.Reservation;
import com.example.khadma.util.Validation;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class ReservationDao {

    private static final String REQUETE_SELECTION =
            "SELECT r.id AS _id, r.client_id, r.prestataire_id, r.disponibilite_id, "
                    + "r.date_reservation, r.heure_debut, r.heure_fin, r.adresse, r.note_client, r.statut, "
                    + "c.nom AS nom_client, c.telephone AS telephone_client, p.metier AS metier, "
                    + "pu.nom AS nom_prestataire, pu.telephone AS telephone_prestataire, "
                    + "pu.id AS utilisateur_prestataire "
                    + "FROM " + KhadmaContract.TABLE_RESERVATIONS + " r "
                    + "INNER JOIN " + KhadmaContract.TABLE_UTILISATEURS + " c ON c.id = r.client_id "
                    + "INNER JOIN " + KhadmaContract.TABLE_PRESTATAIRES + " p ON p.id = r.prestataire_id "
                    + "INNER JOIN " + KhadmaContract.TABLE_UTILISATEURS + " pu ON pu.id = p.utilisateur_id";

    private static final String ORDRE_PAR_DEFAUT =
            " ORDER BY r.date_reservation DESC, r.heure_debut DESC, r.id DESC";

    private final KhadmaDbHelper dbHelper;

    public ReservationDao(KhadmaDbHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    /**
     * Réserve un créneau libre et futur d'un prestataire approuvé. Retourne -1 sinon,
     * ou si le client ou le prestataire a déjà une réservation active sur cette plage.
     */
    public long createBooking(long clientId, long disponibiliteId, String adresse, String noteClient) {
        if (adresse == null || adresse.trim().isEmpty()) {
            return -1L;
        }
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            if (!Sql.existe(db, "SELECT 1 FROM " + KhadmaContract.TABLE_UTILISATEURS
                    + " WHERE id = ? AND role = ? AND actif = 1", clientId, KhadmaContract.ROLE_CLIENT)) {
                return -1L;
            }
            long prestataireId;
            String date;
            String debut;
            String fin;
            Cursor creneau = db.rawQuery(
                    "SELECT d.prestataire_id, d.date, d.heure_debut, d.heure_fin FROM "
                            + KhadmaContract.TABLE_DISPONIBILITES + " d "
                            + "INNER JOIN " + KhadmaContract.TABLE_PRESTATAIRES + " p ON p.id = d.prestataire_id "
                            + "INNER JOIN " + KhadmaContract.TABLE_UTILISATEURS + " u ON u.id = p.utilisateur_id "
                            + "WHERE d.id = ? AND d.statut = ? AND p.statut_prestataire = ? AND u.actif = 1"
                            + " AND datetime(d.date || ' ' || d.heure_debut) > datetime('now', 'localtime')",
                    Sql.texte(disponibiliteId, KhadmaContract.STATUT_LIBRE,
                            KhadmaContract.PRESTATIAIRE_STATUT_APPROUVE));
            try {
                if (!creneau.moveToFirst()) {
                    return -1L;
                }
                prestataireId = creneau.getLong(0);
                date = creneau.getString(1);
                debut = creneau.getString(2);
                fin = creneau.getString(3);
            } finally {
                creneau.close();
            }
            if (conflit(db, clientId, prestataireId, date, debut, fin, -1L)) {
                return -1L;
            }

            ContentValues values = new ContentValues();
            values.put(KhadmaContract.COL_CLIENT_ID, clientId);
            values.put(KhadmaContract.COL_PRESTATAIRE_ID, prestataireId);
            values.put(KhadmaContract.COL_DISPONIBILITE_ID, disponibiliteId);
            values.put(KhadmaContract.COL_DATE_RESERVATION, date);
            values.put(KhadmaContract.COL_HEURE_DEBUT, debut);
            values.put(KhadmaContract.COL_HEURE_FIN, fin);
            values.put(KhadmaContract.COL_ADRESSE, adresse.trim());
            values.put(KhadmaContract.COL_NOTE_CLIENT, noteClient);
            values.put(KhadmaContract.COL_STATUT, KhadmaContract.STATUT_EN_ATTENTE);
            values.put(KhadmaContract.COL_DATE_CREATION, Sql.maintenant());
            long id = db.insert(KhadmaContract.TABLE_RESERVATIONS, null, values);
            if (id == -1L) {
                return -1L;
            }
            changerCreneau(db, disponibiliteId, KhadmaContract.STATUT_RESERVE);
            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    public Reservation getBookingById(long id) {
        Cursor c = dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE r.id = ?", Sql.texte(id));
        try {
            if (!c.moveToFirst()) {
                return null;
            }
            return new Reservation(c.getLong(0), c.getLong(1), c.getLong(2),
                    c.getString(4), c.getString(5), c.getString(6), c.getString(7), c.getString(9),
                    c.getString(10), c.getString(13), c.getLong(15));
        } finally {
            c.close();
        }
    }

    public Cursor getBookingsByClient(long clientId) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE r.client_id = ?" + ORDRE_PAR_DEFAUT, Sql.texte(clientId));
    }

    public Cursor getBookingsByProvider(long prestataireId) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE r.prestataire_id = ?" + ORDRE_PAR_DEFAUT,
                Sql.texte(prestataireId));
    }

    public Cursor getAllBookings() {
        return dbHelper.getReadableDatabase().rawQuery(REQUETE_SELECTION + ORDRE_PAR_DEFAUT, null);
    }

    /** Compte par date de création de la réservation ; horodatages en millisecondes. */
    public int getBookingsCountByStatus(String statut, long debut, long fin) {
        return (int) Sql.entier(dbHelper.getReadableDatabase(),
                "SELECT COUNT(*) FROM " + KhadmaContract.TABLE_RESERVATIONS
                        + " WHERE statut = ? AND " + Sql.entre(KhadmaContract.COL_DATE_CREATION),
                statut, debut, fin);
    }

    /**
     * Reporte une réservation active en conservant sa durée. Elle repasse EN_ATTENTE
     * pour que le prestataire la confirme à nouveau.
     */
    public boolean updateBookingSchedule(long reservationId, String nouvelleDate, String nouvelleHeure) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            Cursor c = db.rawQuery("SELECT client_id, prestataire_id, disponibilite_id, heure_debut, "
                            + "heure_fin, statut FROM " + KhadmaContract.TABLE_RESERVATIONS + " WHERE id = ?",
                    Sql.texte(reservationId));
            long clientId;
            long prestataireId;
            Long ancienCreneau;
            String nouvelleFin;
            try {
                if (!c.moveToFirst() || !estActive(c.getString(5))) {
                    return false;
                }
                clientId = c.getLong(0);
                prestataireId = c.getLong(1);
                ancienCreneau = c.isNull(2) ? null : c.getLong(2);
                int duree = minutes(c.getString(4)) - minutes(c.getString(3));
                if (!Validation.heureValide(nouvelleHeure)) {
                    return false;
                }
                int fin = minutes(nouvelleHeure) + duree;
                if (fin >= 24 * 60) {
                    return false;
                }
                nouvelleFin = String.format(Locale.US, "%02d:%02d", fin / 60, fin % 60);
            } finally {
                c.close();
            }
            if (!Validation.creneauValide(nouvelleDate, nouvelleHeure, nouvelleFin)
                    || conflit(db, clientId, prestataireId, nouvelleDate, nouvelleHeure,
                    nouvelleFin, reservationId)) {
                return false;
            }
            if (ancienCreneau != null) {
                changerCreneau(db, ancienCreneau, KhadmaContract.STATUT_LIBRE);
            }
            long nouveauCreneau = Sql.entier(db, "SELECT id FROM " + KhadmaContract.TABLE_DISPONIBILITES
                            + " WHERE prestataire_id = ? AND date = ? AND heure_debut = ? AND heure_fin = ?"
                            + " AND statut = ?",
                    prestataireId, nouvelleDate, nouvelleHeure, nouvelleFin, KhadmaContract.STATUT_LIBRE);
            ContentValues values = new ContentValues();
            values.put(KhadmaContract.COL_DATE_RESERVATION, nouvelleDate);
            values.put(KhadmaContract.COL_HEURE_DEBUT, nouvelleHeure);
            values.put(KhadmaContract.COL_HEURE_FIN, nouvelleFin);
            values.put(KhadmaContract.COL_STATUT, KhadmaContract.STATUT_EN_ATTENTE);
            if (nouveauCreneau > 0) {
                values.put(KhadmaContract.COL_DISPONIBILITE_ID, nouveauCreneau);
                changerCreneau(db, nouveauCreneau, KhadmaContract.STATUT_RESERVE);
            } else {
                values.putNull(KhadmaContract.COL_DISPONIBILITE_ID);
            }
            Sql.modifier(db, KhadmaContract.TABLE_RESERVATIONS, reservationId, values);
            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    /** Applique une transition autorisée et libère le créneau en cas de refus ou d'annulation. */
    public int updateBookingStatus(long reservationId, String statut) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            Cursor cursor = db.rawQuery("SELECT statut, disponibilite_id FROM "
                    + KhadmaContract.TABLE_RESERVATIONS + " WHERE id = ?", Sql.texte(reservationId));
            String actuel;
            Long creneau;
            try {
                if (!cursor.moveToFirst()) {
                    return 0;
                }
                actuel = cursor.getString(0);
                creneau = cursor.isNull(1) ? null : cursor.getLong(1);
            } finally {
                cursor.close();
            }
            if (!transitionPermise(actuel, statut)) {
                return 0;
            }
            ContentValues values = new ContentValues();
            values.put(KhadmaContract.COL_STATUT, statut);
            Sql.modifier(db, KhadmaContract.TABLE_RESERVATIONS, reservationId, values);
            if (creneau != null && (KhadmaContract.STATUT_REFUSEE.equals(statut)
                    || KhadmaContract.STATUT_ANNULEE.equals(statut))) {
                changerCreneau(db, creneau, KhadmaContract.STATUT_LIBRE);
            }
            db.setTransactionSuccessful();
            return 1;
        } finally {
            db.endTransaction();
        }
    }

    public static boolean transitionPermise(String actuel, String nouveau) {
        if (KhadmaContract.STATUT_EN_ATTENTE.equals(actuel)) {
            return KhadmaContract.STATUT_ACCEPTEE.equals(nouveau)
                    || KhadmaContract.STATUT_REFUSEE.equals(nouveau)
                    || KhadmaContract.STATUT_ANNULEE.equals(nouveau);
        }
        if (KhadmaContract.STATUT_ACCEPTEE.equals(actuel)) {
            return KhadmaContract.STATUT_TERMINEE.equals(nouveau)
                    || KhadmaContract.STATUT_ANNULEE.equals(nouveau);
        }
        return false;
    }

    public static boolean estActive(String statut) {
        return KhadmaContract.STATUT_EN_ATTENTE.equals(statut)
                || KhadmaContract.STATUT_ACCEPTEE.equals(statut);
    }

    /** Supprime la réservation (et son avis), libère le créneau et recalcule la note. */
    public int deleteBooking(long reservationId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            Cursor c = db.rawQuery("SELECT prestataire_id, disponibilite_id, statut FROM "
                    + KhadmaContract.TABLE_RESERVATIONS + " WHERE id = ?", Sql.texte(reservationId));
            long prestataireId;
            try {
                if (!c.moveToFirst()) {
                    return 0;
                }
                prestataireId = c.getLong(0);
                if (!c.isNull(1) && estActive(c.getString(2))) {
                    changerCreneau(db, c.getLong(1), KhadmaContract.STATUT_LIBRE);
                }
            } finally {
                c.close();
            }
            int lignes = db.delete(KhadmaContract.TABLE_RESERVATIONS, "id = ?", Sql.texte(reservationId));
            AvisDao.recalculer(db, prestataireId);
            db.setTransactionSuccessful();
            return lignes;
        } finally {
            db.endTransaction();
        }
    }

    /** Nombre de rendez-vous par mois sur les derniers mois (mois en cours inclus). */
    public Map<String, Integer> getBookingsPerMonth(int nombreMois) {
        Map<String, Integer> comptes = new LinkedHashMap<>();
        Calendar calendrier = Calendar.getInstance();
        calendrier.set(Calendar.DAY_OF_MONTH, 1);
        calendrier.add(Calendar.MONTH, -(nombreMois - 1));
        SimpleDateFormat formatCle = new SimpleDateFormat("yyyy-MM", Locale.US);
        for (int i = 0; i < nombreMois; i++) {
            String mois = formatCle.format(calendrier.getTime());
            comptes.put(mois, (int) Sql.entier(dbHelper.getReadableDatabase(),
                    "SELECT COUNT(*) FROM " + KhadmaContract.TABLE_RESERVATIONS
                            + " WHERE substr(date_reservation, 1, 7) = ?", mois));
            calendrier.add(Calendar.MONTH, 1);
        }
        return comptes;
    }

    private static boolean conflit(SQLiteDatabase db, long clientId, long prestataireId, String date,
                                   String debut, String fin, long idExclu) {
        return Sql.existe(db, "SELECT 1 FROM " + KhadmaContract.TABLE_RESERVATIONS
                        + " WHERE (client_id = ? OR prestataire_id = ?) AND date_reservation = ?"
                        + " AND statut IN (?, ?) AND heure_debut < ? AND heure_fin > ? AND id != ?",
                clientId, prestataireId, date, KhadmaContract.STATUT_EN_ATTENTE,
                KhadmaContract.STATUT_ACCEPTEE, fin, debut, idExclu);
    }

    private static void changerCreneau(SQLiteDatabase db, long creneauId, String statut) {
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_STATUT, statut);
        Sql.modifier(db, KhadmaContract.TABLE_DISPONIBILITES, creneauId, values);
    }

    private static int minutes(String heure) {
        String[] parties = heure.split(":");
        return Integer.parseInt(parties[0]) * 60 + Integer.parseInt(parties[1]);
    }
}
