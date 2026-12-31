package com.example.khadma.data;

/** Contrat du schéma SQLite local (tables, colonnes, constantes métier et index). */
public final class KhadmaContract {
    public static final String NOM_BASE = "khadma.db";
    public static final int VERSION_BASE = 6;

    public static final String TABLE_UTILISATEURS = "utilisateurs";
    public static final String TABLE_PRESTATAIRES = "prestataires";
    public static final String TABLE_DISPONIBILITES = "disponibilites";
    public static final String TABLE_RESERVATIONS = "reservations";
    public static final String TABLE_MESSAGES = "messages";
    public static final String TABLE_AVIS = "avis";

    public static final String COL_ID = "id";
    public static final String COL_NOM = "nom";
    public static final String COL_EMAIL = "email";
    public static final String COL_TELEPHONE = "telephone";
    public static final String COL_ROLE = "role";
    public static final String COL_VILLE = "ville";
    public static final String COL_UTILISATEUR_ID = "utilisateur_id";
    public static final String COL_METIER = "metier";
    public static final String COL_DESCRIPTION = "description";
    public static final String COL_ZONE_INTERVENTION = "zone_intervention";
    public static final String COL_NOTE_MOYENNE = "note_moyenne";
    public static final String COL_NOMBRE_AVIS = "nombre_avis";
    public static final String COL_PRESTATAIRE_ID = "prestataire_id";
    public static final String COL_DATE = "date";
    public static final String COL_HEURE_DEBUT = "heure_debut";
    public static final String COL_HEURE_FIN = "heure_fin";
    public static final String COL_STATUT = "statut";
    public static final String COL_CLIENT_ID = "client_id";
    public static final String COL_DISPONIBILITE_ID = "disponibilite_id";
    public static final String COL_DATE_RESERVATION = "date_reservation";
    public static final String COL_ADRESSE = "adresse";
    public static final String COL_NOTE_CLIENT = "note_client";
    public static final String COL_EXPEDITEUR_ID = "expediteur_id";
    public static final String COL_DESTINATAIRE_ID = "destinataire_id";
    public static final String COL_RESERVATION_ID = "reservation_id";
    public static final String COL_CONTENU = "contenu";
    public static final String COL_ENVOYE_LE = "envoye_le";
    public static final String COL_LU = "lu";
    public static final String COL_NOTE = "note";
    public static final String COL_COMMENTAIRE = "commentaire";
    public static final String COL_DATE_AVIS = "date_avis";
    public static final String COL_LATITUDE = "latitude";
    public static final String COL_LONGITUDE = "longitude";

    public static final String ROLE_CLIENT = "CLIENT";
    public static final String ROLE_PRESTATAIRE = "PRESTATAIRE";
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String STATUT_LIBRE = "LIBRE";
    public static final String STATUT_RESERVE = "RESERVE";
    public static final String STATUT_EN_ATTENTE = "EN_ATTENTE";
    public static final String STATUT_ACCEPTEE = "ACCEPTEE";
    public static final String STATUT_REFUSEE = "REFUSEE";
    public static final String STATUT_TERMINEE = "TERMINEE";
    public static final String STATUT_ANNULEE = "ANNULEE";
    public static final String METIER_PLOMBERIE = "Plomberie";
    public static final String METIER_ELECTRICITE = "\u00c9lectricit\u00e9";
    public static final String METIER_TECHNICIEN = "Technicien";
    public static final String PRESTATIAIRE_STATUT_EN_ATTENTE = "EN_ATTENTE";
    public static final String PRESTATIAIRE_STATUT_APPROUVE = "APPROUVE";
    public static final String PRESTATIAIRE_STATUT_REFUSE = "REFUSE";
    public static final String PRESTATIAIRE_STATUT_SUSPENDU = "SUSPENDU";
    public static final String COL_STATUT_PRESTATAIRE = "statut_prestataire";
    public static final String TABLE_CATEGORIES = "categories_services";
    public static final String COL_CATEGORIE_NOM = "nom";
    public static final String COL_CATEGORIE_DESCRIPTION = "description";
    public static final String COL_DATE_CREATION = "date_creation";

    public static final String COL_MOT_DE_PASSE = "mot_de_passe";
    public static final String COL_ACTIF = "actif";
    public static final String COL_MOTIF_STATUT = "motif_statut";
    public static final String TABLE_ADMIN_LOGS = "admin_logs";
    public static final String COL_ADMIN_ID = "admin_id";
    public static final String COL_ACTION = "action";
    public static final String COL_TYPE_CIBLE = "type_cible";
    public static final String COL_CIBLE_ID = "cible_id";
    public static final String COL_DETAILS = "details";
    public static final String COL_HORODATAGE = "horodatage";

    public static final String SQL_CREER_ADMIN_LOGS =
            "CREATE TABLE IF NOT EXISTS " + TABLE_ADMIN_LOGS + " ("
                    + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_ADMIN_ID + " INTEGER NOT NULL, "
                    + COL_ACTION + " TEXT NOT NULL, "
                    + COL_TYPE_CIBLE + " TEXT NOT NULL, "
                    + COL_CIBLE_ID + " INTEGER NOT NULL, "
                    + COL_DETAILS + " TEXT, "
                    + COL_HORODATAGE + " INTEGER NOT NULL)";

    public static final String SQL_CREER_UTILISATEURS =
            "CREATE TABLE " + TABLE_UTILISATEURS + " ("
                    + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_NOM + " TEXT NOT NULL, "
                    + COL_EMAIL + " TEXT NOT NULL COLLATE NOCASE UNIQUE, "
                    + COL_TELEPHONE + " TEXT, "
                    + COL_ROLE + " TEXT NOT NULL, "
                    + COL_VILLE + " TEXT, "
                    + COL_MOT_DE_PASSE + " TEXT, "
                    + COL_ACTIF + " INTEGER NOT NULL DEFAULT 1, "
                    + COL_DATE_CREATION + " TEXT DEFAULT CURRENT_TIMESTAMP)";

    public static final String SQL_CREER_PRESTATAIRES =
            "CREATE TABLE " + TABLE_PRESTATAIRES + " ("
                    + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_UTILISATEUR_ID + " INTEGER NOT NULL UNIQUE, "
                    + COL_METIER + " TEXT NOT NULL, "
                    + COL_DESCRIPTION + " TEXT, "
                    + COL_ZONE_INTERVENTION + " TEXT, "
                    + COL_NOTE_MOYENNE + " REAL NOT NULL DEFAULT 0, "
                    + COL_NOMBRE_AVIS + " INTEGER NOT NULL DEFAULT 0, "
                    + COL_LATITUDE + " REAL, "
                    + COL_LONGITUDE + " REAL, "
                    + COL_STATUT_PRESTATAIRE + " TEXT NOT NULL DEFAULT '" + PRESTATIAIRE_STATUT_EN_ATTENTE + "', "
                    + COL_MOTIF_STATUT + " TEXT, "
                    + COL_DATE_CREATION + " TEXT DEFAULT CURRENT_TIMESTAMP, "
                    + "FOREIGN KEY (" + COL_UTILISATEUR_ID + ") REFERENCES "
                    + TABLE_UTILISATEURS + "(" + COL_ID + ") ON DELETE CASCADE)";

    public static final String SQL_CREER_DISPONIBILITES =
            "CREATE TABLE " + TABLE_DISPONIBILITES + " ("
                    + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_PRESTATAIRE_ID + " INTEGER NOT NULL, "
                    + COL_DATE + " TEXT NOT NULL, "
                    + COL_HEURE_DEBUT + " TEXT NOT NULL, "
                    + COL_HEURE_FIN + " TEXT NOT NULL, "
                    + COL_STATUT + " TEXT NOT NULL DEFAULT '" + STATUT_LIBRE + "', "
                    + "UNIQUE (" + COL_PRESTATAIRE_ID + ", " + COL_DATE + ", " + COL_HEURE_DEBUT + "), "
                    + "FOREIGN KEY (" + COL_PRESTATAIRE_ID + ") REFERENCES "
                    + TABLE_PRESTATAIRES + "(" + COL_ID + ") ON DELETE CASCADE)";

    public static final String SQL_CREER_RESERVATIONS =
            "CREATE TABLE " + TABLE_RESERVATIONS + " ("
                    + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_CLIENT_ID + " INTEGER NOT NULL, "
                    + COL_PRESTATAIRE_ID + " INTEGER NOT NULL, "
                    + COL_DISPONIBILITE_ID + " INTEGER, "
                    + COL_DATE_RESERVATION + " TEXT NOT NULL, "
                    + COL_HEURE_DEBUT + " TEXT NOT NULL, "
                    + COL_HEURE_FIN + " TEXT NOT NULL, "
                    + COL_ADRESSE + " TEXT NOT NULL, "
                    + COL_NOTE_CLIENT + " TEXT, "
                    + COL_STATUT + " TEXT NOT NULL DEFAULT '" + STATUT_EN_ATTENTE + "', "
                    + COL_DATE_CREATION + " TEXT DEFAULT CURRENT_TIMESTAMP, "
                    + "FOREIGN KEY (" + COL_CLIENT_ID + ") REFERENCES "
                    + TABLE_UTILISATEURS + "(" + COL_ID + ") ON DELETE CASCADE, "
                    + "FOREIGN KEY (" + COL_PRESTATAIRE_ID + ") REFERENCES "
                    + TABLE_PRESTATAIRES + "(" + COL_ID + ") ON DELETE CASCADE, "
                    + "FOREIGN KEY (" + COL_DISPONIBILITE_ID + ") REFERENCES "
                    + TABLE_DISPONIBILITES + "(" + COL_ID + ") ON DELETE SET NULL)";

    public static final String SQL_CREER_MESSAGES =
            "CREATE TABLE " + TABLE_MESSAGES + " ("
                    + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_EXPEDITEUR_ID + " INTEGER NOT NULL, "
                    + COL_DESTINATAIRE_ID + " INTEGER NOT NULL, "
                    + COL_RESERVATION_ID + " INTEGER, "
                    + COL_CONTENU + " TEXT NOT NULL, "
                    + COL_ENVOYE_LE + " TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, "
                    + COL_LU + " INTEGER NOT NULL DEFAULT 0, "
                    + "FOREIGN KEY (" + COL_EXPEDITEUR_ID + ") REFERENCES "
                    + TABLE_UTILISATEURS + "(" + COL_ID + ") ON DELETE CASCADE, "
                    + "FOREIGN KEY (" + COL_DESTINATAIRE_ID + ") REFERENCES "
                    + TABLE_UTILISATEURS + "(" + COL_ID + ") ON DELETE CASCADE, "
                    + "FOREIGN KEY (" + COL_RESERVATION_ID + ") REFERENCES "
                    + TABLE_RESERVATIONS + "(" + COL_ID + ") ON DELETE SET NULL)";

    public static final String SQL_CREER_AVIS =
            "CREATE TABLE " + TABLE_AVIS + " ("
                    + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_RESERVATION_ID + " INTEGER NOT NULL UNIQUE, "
                    + COL_CLIENT_ID + " INTEGER NOT NULL, "
                    + COL_PRESTATAIRE_ID + " INTEGER NOT NULL, "
                    + COL_NOTE + " INTEGER NOT NULL, "
                    + COL_COMMENTAIRE + " TEXT, "
                    + COL_DATE_AVIS + " TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, "
                    + "FOREIGN KEY (" + COL_RESERVATION_ID + ") REFERENCES "
                    + TABLE_RESERVATIONS + "(" + COL_ID + ") ON DELETE CASCADE, "
                    + "FOREIGN KEY (" + COL_CLIENT_ID + ") REFERENCES "
                    + TABLE_UTILISATEURS + "(" + COL_ID + ") ON DELETE CASCADE, "
                    + "FOREIGN KEY (" + COL_PRESTATAIRE_ID + ") REFERENCES "
                    + TABLE_PRESTATAIRES + "(" + COL_ID + ") ON DELETE CASCADE)";

    public static final String SQL_INDEX_PRESTATAIRE_METIER =
            "CREATE INDEX idx_prestataires_metier ON " + TABLE_PRESTATAIRES + " (" + COL_METIER + ")";
    public static final String SQL_INDEX_DISPONIBILITE_DATE =
            "CREATE INDEX idx_disponibilites_date ON " + TABLE_DISPONIBILITES + " (" + COL_DATE + ")";
    public static final String SQL_INDEX_RESERVATION_CLIENT =
            "CREATE INDEX idx_reservations_client ON " + TABLE_RESERVATIONS + " (" + COL_CLIENT_ID + ")";
    public static final String SQL_INDEX_RESERVATION_PRESTATAIRE =
            "CREATE INDEX idx_reservations_prestataire ON " + TABLE_RESERVATIONS + " (" + COL_PRESTATAIRE_ID + ")";
    public static final String SQL_INDEX_RESERVATION_DISPONIBILITE =
            "CREATE INDEX idx_reservations_disponibilite ON " + TABLE_RESERVATIONS + " (" + COL_DISPONIBILITE_ID + ")";
    public static final String SQL_INDEX_MESSAGE_EXPEDITEUR =
            "CREATE INDEX idx_messages_expediteur ON " + TABLE_MESSAGES + " (" + COL_EXPEDITEUR_ID + ")";
    public static final String SQL_INDEX_MESSAGE_DESTINATAIRE =
            "CREATE INDEX idx_messages_destinataire ON " + TABLE_MESSAGES + " (" + COL_DESTINATAIRE_ID + ")";
    public static final String SQL_INDEX_MESSAGE_RESERVATION =
            "CREATE INDEX idx_messages_reservation ON " + TABLE_MESSAGES + " (" + COL_RESERVATION_ID + ")";
    public static final String SQL_INDEX_AVIS_PRESTATAIRE =
            "CREATE INDEX idx_avis_prestataire ON " + TABLE_AVIS + " (" + COL_PRESTATAIRE_ID + ")";
    public static final String SQL_INDEX_AVIS_CLIENT =
            "CREATE INDEX idx_avis_client ON " + TABLE_AVIS + " (" + COL_CLIENT_ID + ")";

    public static final String SQL_CREER_CATEGORIES =
            "CREATE TABLE " + TABLE_CATEGORIES + " ("
                    + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_CATEGORIE_NOM + " TEXT NOT NULL UNIQUE, "
                    + COL_CATEGORIE_DESCRIPTION + " TEXT)";

    public static final String SQL_INDEX_CATEGORIE_NOM =
            "CREATE INDEX idx_categories_nom ON " + TABLE_CATEGORIES + " (" + COL_CATEGORIE_NOM + ")";

    public static final String[] SQL_CREATION = {
            SQL_CREER_UTILISATEURS,
            SQL_CREER_PRESTATAIRES,
            SQL_CREER_DISPONIBILITES,
            SQL_CREER_RESERVATIONS,
            SQL_CREER_MESSAGES,
            SQL_CREER_AVIS,
            SQL_INDEX_PRESTATAIRE_METIER,
            SQL_INDEX_DISPONIBILITE_DATE,
            SQL_INDEX_RESERVATION_CLIENT,
            SQL_INDEX_RESERVATION_PRESTATAIRE,
            SQL_INDEX_RESERVATION_DISPONIBILITE,
            SQL_INDEX_MESSAGE_EXPEDITEUR,
            SQL_INDEX_MESSAGE_DESTINATAIRE,
            SQL_INDEX_MESSAGE_RESERVATION,
            SQL_INDEX_AVIS_PRESTATAIRE,
            SQL_INDEX_AVIS_CLIENT,
            SQL_CREER_CATEGORIES,
            SQL_INDEX_CATEGORIE_NOM,
            SQL_CREER_ADMIN_LOGS
    };

    private KhadmaContract() {
    }
}
