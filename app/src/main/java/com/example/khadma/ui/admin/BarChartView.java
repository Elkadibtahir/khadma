package com.example.khadma.ui.admin;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.core.content.ContextCompat;

import com.example.khadma.R;

import java.util.Locale;

/** Vue personnalisée 2D dessinant un histogramme proportionnel sur Canvas pour le tableau de bord Admin. */
public class BarChartView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private String[] labels = new String[0];
    private float[] valeurs = new float[0];
    private String texteVide = "Aucune donnée";
    private int couleurBarres = 0;

    public BarChartView(Context context) {
        this(context, null);
    }

    public BarChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void setDonnees(String[] labels, float[] valeurs) {
        this.labels = labels == null ? new String[0] : labels;
        this.valeurs = valeurs == null ? new float[0] : valeurs;
        invalidate();
    }

    public void setTexteVide(String texte) {
        this.texteVide = texte == null ? "" : texte;
        invalidate();
    }

    public void setCouleurBarres(int couleur) {
        this.couleurBarres = couleur;
        invalidate();
    }

    private float sp(float valeur) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, valeur,
                getResources().getDisplayMetrics());
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        float densite = getResources().getDisplayMetrics().density;
        int defautLargeur = (int) (280 * densite);
        int defautHauteur = (int) (180 * densite);
        setMeasuredDimension(resolveSize(defautLargeur, widthMeasureSpec),
                resolveSize(defautHauteur, heightMeasureSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float largeur = getWidth();
        float hauteur = getHeight();
        if (largeur <= 0 || hauteur <= 0) {
            return;
        }
        float densite = getResources().getDisplayMetrics().density;

        float margeGauche = 8 * densite;
        float margeDroite = 8 * densite;
        float margeHaut = sp(18);
        float margeBas = sp(22);
        float zoneLargeur = largeur - margeGauche - margeDroite;
        float zoneHauteur = hauteur - margeHaut - margeBas;
        if (zoneLargeur <= 0 || zoneHauteur <= 0) {
            return;
        }
        float baseY = margeHaut + zoneHauteur;

        int n = Math.min(labels.length, valeurs.length);

        float max = 0f;
        float total = 0f;
        for (int i = 0; i < n; i++) {
            if (valeurs[i] > max) {
                max = valeurs[i];
            }
            if (valeurs[i] > 0) {
                total += valeurs[i];
            }
        }

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1f * densite);
        paint.setColor(ContextCompat.getColor(getContext(), R.color.khadma_chart_grille));
        for (int i = 0; i <= 4; i++) {
            float y = margeHaut + zoneHauteur * i / 4f;
            canvas.drawLine(margeGauche, y, largeur - margeDroite, y, paint);
        }

        if (n == 0) {
            dessinerTexteVide(canvas, largeur, hauteur);
            return;
        }

        paint.setTextAlign(Paint.Align.CENTER);
        paint.setStyle(Paint.Style.FILL);

        float echelle = max <= 0 ? 1f : max;
        float largeurSlot = zoneLargeur / n;
        float largeurBarre = Math.min(largeurSlot * 0.55f, 42 * densite);
        float rayon = 5 * densite;
        int couleur = couleurBarres != 0
                ? couleurBarres
                : ContextCompat.getColor(getContext(), R.color.khadma_primary);

        for (int i = 0; i < n; i++) {
            float centreX = margeGauche + largeurSlot * i + largeurSlot / 2f;
            float valeur = Math.max(0f, valeurs[i]);
            float hauteurBarre = valeur / echelle * zoneHauteur;

            if (valeur > 0) {
                float gauche = centreX - largeurBarre / 2f;
                float haut = baseY - hauteurBarre;
                paint.setColor(couleur);
                canvas.drawRoundRect(new RectF(gauche, haut, gauche + largeurBarre, baseY),
                        rayon, rayon, paint);

                paint.setTextSize(sp(11));
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                paint.setColor(ContextCompat.getColor(getContext(), R.color.khadma_on_surface));
                String texteValeur = valeur == Math.rint(valeur)
                        ? String.valueOf((int) valeur)
                        : String.format(Locale.getDefault(), "%.1f", valeur);
                canvas.drawText(texteValeur, centreX, haut - 5 * densite, paint);
            }

            paint.setTextSize(sp(11));
            paint.setTypeface(Typeface.DEFAULT);
            paint.setColor(ContextCompat.getColor(getContext(), R.color.khadma_text_secondary));
            canvas.drawText(labels[i], centreX, hauteur - 6 * densite, paint);
        }

        if (total <= 0) {
            paint.setTextSize(sp(13));
            paint.setTypeface(Typeface.DEFAULT);
            paint.setColor(ContextCompat.getColor(getContext(), R.color.khadma_text_secondary));
            canvas.drawText(texteVide, largeur / 2f, margeHaut + zoneHauteur / 2f, paint);
        }
    }

    private void dessinerTexteVide(Canvas canvas, float largeur, float hauteur) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(ContextCompat.getColor(getContext(), R.color.khadma_text_secondary));
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(sp(13));
        paint.setTypeface(Typeface.DEFAULT);
        canvas.drawText(texteVide, largeur / 2f, hauteur / 2f, paint);
    }
}
