package com.example.khadma.util;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import com.example.khadma.R;

/** Intents implicites : appel et partage. */
public final class IntentUtils {

    private IntentUtils() {
    }

    public static void appeler(Context context, String telephone) {
        if (telephone == null || telephone.trim().isEmpty()) {
            Toast.makeText(context, R.string.telephone_absent, Toast.LENGTH_SHORT).show();
            return;
        }
        lancer(context, new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", telephone, null)));
    }

    public static void partager(Context context, String sujet, String texte) {
        Intent envoi = new Intent(Intent.ACTION_SEND);
        envoi.setType("text/plain");
        envoi.putExtra(Intent.EXTRA_SUBJECT, sujet);
        envoi.putExtra(Intent.EXTRA_TEXT, texte);
        lancer(context, Intent.createChooser(envoi, context.getString(R.string.btn_partager)));
    }

    private static void lancer(Context context, Intent intent) {
        try {
            context.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(context, R.string.application_absente, Toast.LENGTH_SHORT).show();
        }
    }
}
