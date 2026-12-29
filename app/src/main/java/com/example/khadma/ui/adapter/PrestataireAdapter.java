package com.example.khadma.ui.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.khadma.R;
import com.example.khadma.modele.Prestataire;

import java.util.List;

public class PrestataireAdapter extends ArrayAdapter<Prestataire> {

    private final LayoutInflater inflateur;

    public PrestataireAdapter(@NonNull Context context, @NonNull List<Prestataire> prestataires) {
        super(context, 0, prestataires);
        inflateur = LayoutInflater.from(context);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflateur.inflate(R.layout.item_prestataire, parent, false);
            holder = new ViewHolder();
            holder.tvNom = convertView.findViewById(R.id.tv_item_prestataire_nom);
            holder.tvNote = convertView.findViewById(R.id.tv_item_prestataire_note);
            holder.tvMetier = convertView.findViewById(R.id.tv_item_prestataire_metier);
            holder.tvVille = convertView.findViewById(R.id.tv_item_prestataire_ville);
            holder.tvDistance = convertView.findViewById(R.id.tv_item_prestataire_distance);
            holder.tvZone = convertView.findViewById(R.id.tv_item_prestataire_zone);
            holder.tvDescription = convertView.findViewById(R.id.tv_item_prestataire_description);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Prestataire prestataire = getItem(position);
        if (prestataire != null) {
            Context context = getContext();
            holder.tvNom.setText(prestataire.getNom());
            if (prestataire.getNombreAvis() > 0) {
                holder.tvNote.setText(context.getString(R.string.catalogue_item_note_format,
                        prestataire.getNoteMoyenne(), prestataire.getNombreAvis()));
            } else {
                holder.tvNote.setText(R.string.catalogue_item_nouveau);
            }
            holder.tvMetier.setText(prestataire.getMetier());
            if (prestataire.getVille() == null || prestataire.getVille().trim().isEmpty()) {
                holder.tvVille.setVisibility(View.GONE);
            } else {
                holder.tvVille.setVisibility(View.VISIBLE);
                holder.tvVille.setText(prestataire.getVille());
            }
            if (prestataire.getDistanceKm() >= 0f) {
                holder.tvDistance.setVisibility(View.VISIBLE);
                if (prestataire.getDistanceKm() < 1f) {
                    holder.tvDistance.setText(R.string.catalogue_item_distance_proche);
                } else {
                    holder.tvDistance.setText(context.getString(R.string.catalogue_item_distance_format,
                            prestataire.getDistanceKm()));
                }
            } else {
                holder.tvDistance.setVisibility(View.GONE);
            }
            String zone = prestataire.getZoneIntervention();
            if (zone == null || zone.trim().isEmpty()) {
                holder.tvZone.setVisibility(View.GONE);
            } else {
                holder.tvZone.setVisibility(View.VISIBLE);
                holder.tvZone.setText(context.getString(R.string.catalogue_item_zone_format, zone));
            }
            String description = prestataire.getDescription();
            if (description == null || description.trim().isEmpty()) {
                holder.tvDescription.setVisibility(View.GONE);
            } else {
                holder.tvDescription.setVisibility(View.VISIBLE);
                holder.tvDescription.setText(description);
            }
        }
        return convertView;
    }

    private static class ViewHolder {
        TextView tvNom;
        TextView tvNote;
        TextView tvMetier;
        TextView tvVille;
        TextView tvDistance;
        TextView tvZone;
        TextView tvDescription;
    }
}
