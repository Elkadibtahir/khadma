package com.example.khadma.ui.admin;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.core.content.ContextCompat;

import com.example.khadma.R;

/** Vue personnalisée 2D dessinant un graphique en anneau (donut) sur Canvas avec compteur central. */
public class DonutChartView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float[] valeurs = new float[0];
    private int[] couleurs = new int[0];
    private String centreTexte = "0";
    private String centreSousTitre = null;

    public DonutChartView(Context context) {
        this(context, null);
    }

    public DonutChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void setDonnees(float[] valeurs, int[] couleurs) {
        this.valeurs = valeurs == null ? new float[0] : valeurs;
        this.couleurs = couleurs == null ? new int[0] : couleurs;
        invalidate();
    }

    public void setCentreTexte(String texte) {
        this.centreTexte = texte == null ? "" : texte;
        invalidate();
    }

    public void setCentreSousTitre(String texte) {
        this.centreSousTitre = texte;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        float densite = getResources().getDisplayMetrics().density;
        int defaut = (int) (140 * densite);
        setMeasuredDimension(resolveSize(defaut, widthMeasureSpec), resolveSize(defaut, heightMeasureSpec));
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
        float cx = largeur / 2f;
        float cy = hauteur / 2f;
        float trait = Math.min(largeur, hauteur) * 0.15f;
        float rayon = Math.min(largeur, hauteur) / 2f - trait / 2f - 2 * densite;
        if (rayon <= 0) {
            return;
        }
        RectF anneau = new RectF(cx - rayon, cy - rayon, cx + rayon, cy + rayon);

        float total = 0f;
        int slices = 0;
        for (float v : valeurs) {
            if (v > 0) {
                total += v;
                slices++;
            }
        }

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(trait);
        paint.setStrokeCap(Paint.Cap.BUTT);

        paint.setColor(ContextCompat.getColor(getContext(), R.color.khadma_chart_grille));
        canvas.drawArc(anneau, 0f, 360f, false, paint);

        if (total > 0) {
            float angle = -90f;
            int n = Math.min(valeurs.length, couleurs.length);
            for (int i = 0; i < n; i++) {
                if (valeurs[i] <= 0) {
                    continue;
                }
                float sweep = valeurs[i] / total * 360f;
                float espace = slices > 1 ? Math.min(2f, sweep * 0.25f) : 0f;
                paint.setColor(couleurs[i]);
                canvas.drawArc(anneau, angle + espace / 2f, sweep - espace, false, paint);
                angle += sweep;
            }
        }

        float tailleCentre = Math.min(largeur, hauteur);
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);

        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextSize(tailleCentre * 0.2f);
        paint.setColor(ContextCompat.getColor(getContext(), R.color.khadma_on_surface));
        Paint.FontMetrics fm = paint.getFontMetrics();
        float decalage = centreSousTitre == null
                ? -(fm.ascent + fm.descent) / 2f
                : -fm.descent - (fm.descent - fm.ascent) * 0.08f;
        canvas.drawText(centreTexte, cx, cy + decalage, paint);

        if (centreSousTitre != null && !centreSousTitre.isEmpty()) {
            paint.setTypeface(Typeface.DEFAULT);
            paint.setTextSize(tailleCentre * 0.09f);
            paint.setColor(ContextCompat.getColor(getContext(), R.color.khadma_text_secondary));
            canvas.drawText(centreSousTitre, cx, cy + tailleCentre * 0.13f, paint);
        }
    }
}
