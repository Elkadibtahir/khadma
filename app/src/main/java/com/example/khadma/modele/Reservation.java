package com.example.khadma.modele;

public class Reservation {

    public final long id;
    public final long clientId;
    public final long prestataireId;
    public final String date;
    public final String heureDebut;
    public final String heureFin;
    public final String adresse;
    public final String statut;
    public final String nomClient;
    public final String nomPrestataire;
    public final long utilisateurPrestataireId;

    public Reservation(long id, long clientId, long prestataireId, String date, String heureDebut,
                       String heureFin, String adresse, String statut, String nomClient,
                       String nomPrestataire, long utilisateurPrestataireId) {
        this.id = id;
        this.clientId = clientId;
        this.prestataireId = prestataireId;
        this.date = date;
        this.heureDebut = heureDebut;
        this.heureFin = heureFin;
        this.adresse = adresse;
        this.statut = statut;
        this.nomClient = nomClient;
        this.nomPrestataire = nomPrestataire;
        this.utilisateurPrestataireId = utilisateurPrestataireId;
    }
}
