package com.example.khadma.util;

import android.content.Context;

import com.example.khadma.R;
import com.example.khadma.data.KhadmaContract;

import java.util.Calendar;
import java.util.Locale;

/** Formats d'affichage. Le stockage reste en Locale.US (chiffres latins quelle que soit la langue). */
public final class Formats {

    private Formats() {
    }

    public static String dateStockage(Calendar c) {
        return String.format(Locale.US, "%04d-%02d-%02d",
                c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    }

    public static String heure(int heure, int minute) {
        return String.format(Locale.US, "%02d:%02d", heure, minute);
    }

    /** « 2026-03-05 » devient « 05/03/2026 ». */
    public static String date(String stockage) {
        if (stockage == null || stockage.length() < 10) {
            return stockage;
        }
        return stockage.substring(8, 10) + "/" + stockage.substring(5, 7) + "/" + stockage.substring(0, 4);
    }

    public static String statutReservation(Context context, String statut) {
        switch (statut) {
            case KhadmaContract.STATUT_EN_ATTENTE:
                return context.getString(R.string.statut_en_attente_display);
            case KhadmaContract.STATUT_ACCEPTEE:
                return context.getString(R.string.statut_confirmee_display);
            case KhadmaContract.STATUT_TERMINEE:
                return context.getString(R.string.statut_terminee_display);
            case KhadmaContract.STATUT_ANNULEE:
                return context.getString(R.string.statut_annulee_display);
            case KhadmaContract.STATUT_REFUSEE:
                return context.getString(R.string.statut_refusee_display);
            default:
                return statut;
        }
    }

    public static String statutPrestataire(Context context, String statut) {
        switch (statut) {
            case KhadmaContract.PRESTATIAIRE_STATUT_EN_ATTENTE:
                return context.getString(R.string.admin_statut_libelle_en_attente);
            case KhadmaContract.PRESTATIAIRE_STATUT_APPROUVE:
                return context.getString(R.string.admin_statut_libelle_approuve);
            case KhadmaContract.PRESTATIAIRE_STATUT_REFUSE:
                return context.getString(R.string.admin_statut_libelle_refuse);
            case KhadmaContract.PRESTATIAIRE_STATUT_SUSPENDU:
                return context.getString(R.string.admin_statut_libelle_suspendu);
            default:
                return statut;
        }
    }

    public static String role(Context context, String role) {
        if (KhadmaContract.ROLE_ADMIN.equals(role)) {
            return context.getString(R.string.role_admin);
        }
        return context.getString(KhadmaContract.ROLE_PRESTATAIRE.equals(role)
                ? R.string.role_prestataire : R.string.role_client);
    }
}
