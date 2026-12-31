package com.example.khadma.data;

import android.content.ContentValues;
import android.database.Cursor;

public class MessageDao {

    private static final String REQUETE_SELECTION =
            "SELECT m.id AS _id, m.expediteur_id, m.destinataire_id, m.reservation_id, m.contenu, "
                    + "datetime(m.envoye_le, 'localtime') AS envoye_le, m.lu, "
                    + "e.nom AS nom_expediteur, d.nom AS nom_destinataire "
                    + "FROM " + KhadmaContract.TABLE_MESSAGES + " m "
                    + "INNER JOIN " + KhadmaContract.TABLE_UTILISATEURS + " e ON e.id = m.expediteur_id "
                    + "INNER JOIN " + KhadmaContract.TABLE_UTILISATEURS + " d ON d.id = m.destinataire_id";

    private final KhadmaDbHelper dbHelper;

    public MessageDao(KhadmaDbHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    /** L'expéditeur et le destinataire doivent être les deux parties de la réservation. */
    public long sendMessage(long reservationId, long expediteurId, long destinataireId, String contenu) {
        if (contenu == null || contenu.trim().isEmpty() || expediteurId == destinataireId
                || !Sql.existe(dbHelper.getReadableDatabase(),
                "SELECT 1 FROM " + KhadmaContract.TABLE_RESERVATIONS + " r INNER JOIN "
                        + KhadmaContract.TABLE_PRESTATAIRES + " p ON p.id = r.prestataire_id"
                        + " WHERE r.id = ? AND ((r.client_id = ? AND p.utilisateur_id = ?)"
                        + " OR (r.client_id = ? AND p.utilisateur_id = ?))",
                reservationId, expediteurId, destinataireId, destinataireId, expediteurId)) {
            return -1L;
        }
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_EXPEDITEUR_ID, expediteurId);
        values.put(KhadmaContract.COL_DESTINATAIRE_ID, destinataireId);
        values.put(KhadmaContract.COL_RESERVATION_ID, reservationId);
        values.put(KhadmaContract.COL_CONTENU, contenu.trim());
        values.put(KhadmaContract.COL_LU, 0);
        return dbHelper.getWritableDatabase().insert(KhadmaContract.TABLE_MESSAGES, null, values);
    }

    public Cursor getMessagesByBooking(long reservationId) {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " WHERE m.reservation_id = ? ORDER BY m.envoye_le ASC, m.id ASC",
                Sql.texte(reservationId));
    }

    public Cursor getAllMessages() {
        return dbHelper.getReadableDatabase().rawQuery(
                REQUETE_SELECTION + " ORDER BY m.envoye_le DESC, m.id DESC", null);
    }

    public int countMessages(long reservationId) {
        return (int) Sql.entier(dbHelper.getReadableDatabase(),
                "SELECT COUNT(*) FROM " + KhadmaContract.TABLE_MESSAGES + " WHERE reservation_id = ?",
                reservationId);
    }

    public int countMessages(long debut, long fin) {
        return (int) Sql.entier(dbHelper.getReadableDatabase(),
                "SELECT COUNT(*) FROM " + KhadmaContract.TABLE_MESSAGES
                        + " WHERE " + Sql.entre(KhadmaContract.COL_ENVOYE_LE), debut, fin);
    }

    public int markBookingMessagesRead(long reservationId, long destinataireId) {
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_LU, 1);
        return dbHelper.getWritableDatabase().update(KhadmaContract.TABLE_MESSAGES, values,
                "reservation_id = ? AND destinataire_id = ? AND lu = 0",
                Sql.texte(reservationId, destinataireId));
    }

    public int updateMessageContent(long messageId, String contenu) {
        if (contenu == null || contenu.trim().isEmpty()) {
            return 0;
        }
        ContentValues values = new ContentValues();
        values.put(KhadmaContract.COL_CONTENU, contenu.trim());
        return Sql.modifier(dbHelper.getWritableDatabase(),
                KhadmaContract.TABLE_MESSAGES, messageId, values);
    }

    public int deleteMessage(long messageId) {
        return dbHelper.getWritableDatabase().delete(KhadmaContract.TABLE_MESSAGES,
                "id = ?", Sql.texte(messageId));
    }
}
