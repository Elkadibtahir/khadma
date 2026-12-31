package com.example.khadma.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.widget.Toast;

import com.example.khadma.R;

/** Signale les changements de connectivité (et non l'état initial à chaque reprise). */
@SuppressWarnings("deprecation")
public class NetworkReceiver extends BroadcastReceiver {

    private Boolean dernierEtat;
    private boolean enregistre;

    public void enregistrer(Context context) {
        if (!enregistre) {
            context.registerReceiver(this, new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION));
            enregistre = true;
        }
    }

    public void desenregistrer(Context context) {
        if (enregistre) {
            context.unregisterReceiver(this);
            enregistre = false;
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        boolean connecte = estConnecte(context);
        boolean change = dernierEtat == null ? !connecte : dernierEtat != connecte;
        dernierEtat = connecte;
        if (change) {
            Toast.makeText(context,
                    connecte ? R.string.network_available : R.string.network_unavailable,
                    Toast.LENGTH_SHORT).show();
        }
    }

    public static boolean estConnecte(Context context) {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo info = cm == null ? null : cm.getActiveNetworkInfo();
        return info != null && info.isConnected();
    }
}
