package com.example.khadma.modele;

public class Utilisateur {

    private final long id;
    private final String nom;
    private final String email;
    private final String telephone;
    private final String role;
    private final String ville;
    private final boolean actif;

    public Utilisateur(long id, String nom, String email, String telephone, String role,
                       String ville, boolean actif) {
        this.id = id;
        this.nom = nom;
        this.email = email;
        this.telephone = telephone;
        this.role = role;
        this.ville = ville;
        this.actif = actif;
    }

    public long getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getEmail() {
        return email;
    }

    public String getTelephone() {
        return telephone;
    }

    public String getRole() {
        return role;
    }

    public String getVille() {
        return ville;
    }

    public boolean isActif() {
        return actif;
    }
}
