package com.example.khadma.ui;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.khadma.R;
import com.example.khadma.api.RemoteApi;
import com.example.khadma.api.PrestataireDto;
import com.example.khadma.data.DonneesDemo;
import com.example.khadma.data.KhadmaContract;
import com.example.khadma.data.KhadmaDbHelper;
import com.example.khadma.data.PrestataireDao;
import com.example.khadma.modele.Prestataire;
import com.example.khadma.ui.adapter.PrestataireAdapter;
import com.example.khadma.util.GeoUtil;
import com.example.khadma.util.IntentKeys;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public class CatalogueActivity extends AppCompatActivity {

    private static final String TAG = "CatalogueActivity";
    private static final int REQUEST_CODE_LOCALISATION = 100;
    private static final long DELAI_LOCALISATION_MS = 12000L;
    private static final long DELAI_CHARGEMENT_MS = 400L;
    private static final String STATE_PERMISSION_DEMANDEE = "state_permission_demandee";

    private static final int TRI_DISTANCE = 0;
    private static final int TRI_NOTE = 1;
    private static final int TRI_NOM = 2;

    private static final int ACTION_LOCALISATION_AUCUNE = 0;
    private static final int ACTION_LOCALISATION_PERMISSION = 1;
    private static final int ACTION_LOCALISATION_GPS = 2;
    private static final int ACTION_LOCALISATION_REESSAYER = 3;

    private Toolbar toolbar;
    private Spinner spinnerCategorie;
    private Spinner spinnerTri;
    private TextView tvLocalisation;
    private Button btnLocalisationAction;
    private Button btnReessayerCatalogue;
    private ListView listeCatalogue;
    private ProgressBar progressCatalogue;
    private View layoutVide;
    private View layoutErreur;

    private KhadmaDbHelper dbHelper;
    private PrestataireDao prestataireDao;
    private PrestataireAdapter adaptateur;
    private String[] categories;

    private final ExecutorService executeur = Executors.newSingleThreadExecutor();
    private final Handler handlerPrincipal = new Handler(Looper.getMainLooper());

    private LocationManager locationManager;
    private LocationListener ecouteurLocalisation;
    private CancellationSignal annulationLocalisation;
    private Location positionUtilisateur;
    private boolean localisationEnAttente = false;
    private boolean permissionDemandee = false;
    private boolean demandePermissionEnCours = false;
    private int triCourant = TRI_NOTE;
    private int actionLocalisation = ACTION_LOCALISATION_AUCUNE;
    private int generationChargement = 0;
    private boolean chargementEnCours = false;
    private String cleChargementCourante = null;

    private final Runnable expirationLocalisation = new Runnable() {
        @Override
        public void run() {
            surExpirationLocalisation();
        }
    };

    private final AdapterView.OnItemSelectedListener ecouteurTri = new AdapterView.OnItemSelectedListener() {
        @Override
        public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
            triCourant = modeTriDepuisPosition(position);
            chargerCatalogue();
        }

        @Override
        public void onNothingSelected(AdapterView<?> parent) {
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");
        setContentView(R.layout.activity_catalogue);

        if (savedInstanceState != null) {
            permissionDemandee = savedInstanceState.getBoolean(STATE_PERMISSION_DEMANDEE, false);
        }

        dbHelper = new KhadmaDbHelper(this);
        prestataireDao = new PrestataireDao(dbHelper);
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        categories = getResources().getStringArray(R.array.catalogue_categories);

        toolbar = findViewById(R.id.toolbar);
        spinnerCategorie = findViewById(R.id.spinner_catalogue_categorie);
        spinnerTri = findViewById(R.id.spinner_catalogue_tri);
        tvLocalisation = findViewById(R.id.tv_catalogue_localisation);
        btnLocalisationAction = findViewById(R.id.btn_catalogue_localisation_action);
        btnReessayerCatalogue = findViewById(R.id.btn_catalogue_reessayer);
        listeCatalogue = findViewById(R.id.liste_catalogue);
        progressCatalogue = findViewById(R.id.progress_catalogue);
        layoutVide = findViewById(R.id.layout_catalogue_vide);
        layoutErreur = findViewById(R.id.layout_catalogue_erreur);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.title_catalogue);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        adaptateur = new PrestataireAdapter(this, new ArrayList<Prestataire>());
        listeCatalogue.setAdapter(adaptateur);
        listeCatalogue.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Prestataire prestataire = adaptateur.getItem(position);
                if (prestataire == null) {
                    return;
                }
                Intent intent = new Intent(CatalogueActivity.this, ProviderDetailActivity.class);
                intent.putExtra(IntentKeys.EXTRA_PRESTATAIRE_ID, prestataire.getId());
                startActivity(intent);
            }
        });

        configurerSpinnerCategorie();
        installerTri();

        btnLocalisationAction.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                surActionLocalisation();
            }
        });
        btnReessayerCatalogue.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chargerCatalogue();
            }
        });

        chargerCatalogue();
    }

    private void configurerSpinnerCategorie() {
        ArrayAdapter<CharSequence> adaptateurCategorie = ArrayAdapter.createFromResource(
                this, R.array.catalogue_categories, android.R.layout.simple_spinner_item);
        adaptateurCategorie.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategorie.setAdapter(adaptateurCategorie);
        spinnerCategorie.setSelection(0, false);
        spinnerCategorie.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                chargerCatalogue();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void installerTri() {
        spinnerTri.setOnItemSelectedListener(null);
        configurerSpinnerTri();
        spinnerTri.setOnItemSelectedListener(ecouteurTri);
    }

    private void configurerSpinnerTri() {
        int tableau = positionUtilisateur != null
                ? R.array.catalogue_tri_avec_distance
                : R.array.catalogue_tri_sans_distance;
        ArrayAdapter<CharSequence> adaptateurTri = ArrayAdapter.createFromResource(
                this, tableau, android.R.layout.simple_spinner_item);
        adaptateurTri.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerTri.setAdapter(adaptateurTri);
        spinnerTri.setSelection(positionDepuisModeTri(triCourant), false);
    }

    private int modeTriDepuisPosition(int position) {
        if (positionUtilisateur != null) {
            switch (position) {
                case 0:
                    return TRI_DISTANCE;
                case 1:
                    return TRI_NOTE;
                default:
                    return TRI_NOM;
            }
        }
        return position == 0 ? TRI_NOTE : TRI_NOM;
    }

    private int positionDepuisModeTri(int mode) {
        if (positionUtilisateur != null) {
            switch (mode) {
                case TRI_DISTANCE:
                    return 0;
                case TRI_NOM:
                    return 2;
                default:
                    return 1;
            }
        }
        return mode == TRI_NOM ? 1 : 0;
    }

    private String metierSelectionne() {
        int position = spinnerCategorie.getSelectedItemPosition();
        if (position > 0 && categories != null && position < categories.length) {
            return categories[position];
        }
        return null;
    }

    private void chargerCatalogue() {
        final String metier = metierSelectionne();
        final int tri = triCourant;
        final Location position = positionUtilisateur;
        final String cle = (metier == null ? "*" : metier) + "|" + tri + "|"
                + (position == null ? "-" : position.getLatitude() + "," + position.getLongitude());
        if (chargementEnCours && cle.equals(cleChargementCourante)) {
            return;
        }
        chargementEnCours = true;
        cleChargementCourante = cle;
        final int generation = ++generationChargement;

        afficherChargementCatalogue(true);
        executeur.execute(new Runnable() {
            @Override
            public void run() {
                List<Prestataire> resultat = null;
                Exception erreur = null;
                try {
                    Thread.sleep(DELAI_CHARGEMENT_MS);
                    resultat = chargerPrestataires(metier, tri, position);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (Exception e) {
                    Log.e(TAG, "Echec du chargement du catalogue", e);
                    erreur = e;
                }
                final List<Prestataire> resultatFinal = resultat;
                final Exception erreurFinale = erreur;
                handlerPrincipal.post(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing() || isDestroyed() || generation != generationChargement) {
                            return;
                        }
                        chargementEnCours = false;
                        cleChargementCourante = null;
                        afficherChargementCatalogue(false);
                        if (erreurFinale != null) {
                            afficherErreurCatalogue();
                        } else {
                            afficherResultats(resultatFinal);
                        }
                    }
                });
            }
        });
    }

    private List<Prestataire> chargerPrestataires(String metier, int tri, Location position) {
        Cursor cursor = metier == null
                ? prestataireDao.listerApprouves()
                : prestataireDao.listerApprouvesParMetier(metier);
        List<Prestataire> liste = new ArrayList<>();
        try {
            int idxId = cursor.getColumnIndexOrThrow("_id");
            int idxUtilisateurId = cursor.getColumnIndexOrThrow(KhadmaContract.COL_UTILISATEUR_ID);
            int idxMetier = cursor.getColumnIndexOrThrow(KhadmaContract.COL_METIER);
            int idxDescription = cursor.getColumnIndexOrThrow(KhadmaContract.COL_DESCRIPTION);
            int idxZone = cursor.getColumnIndexOrThrow(KhadmaContract.COL_ZONE_INTERVENTION);
            int idxNote = cursor.getColumnIndexOrThrow(KhadmaContract.COL_NOTE_MOYENNE);
            int idxNombreAvis = cursor.getColumnIndexOrThrow(KhadmaContract.COL_NOMBRE_AVIS);
            int idxLatitude = cursor.getColumnIndexOrThrow(KhadmaContract.COL_LATITUDE);
            int idxLongitude = cursor.getColumnIndexOrThrow(KhadmaContract.COL_LONGITUDE);
            int idxNom = cursor.getColumnIndexOrThrow(KhadmaContract.COL_NOM);
            int idxEmail = cursor.getColumnIndexOrThrow(KhadmaContract.COL_EMAIL);
            int idxTelephone = cursor.getColumnIndexOrThrow(KhadmaContract.COL_TELEPHONE);
            int idxVille = cursor.getColumnIndexOrThrow(KhadmaContract.COL_VILLE);

            while (cursor.moveToNext()) {
                Prestataire prestataire = new Prestataire();
                prestataire.setId(cursor.getLong(idxId));
                prestataire.setUtilisateurId(cursor.getLong(idxUtilisateurId));
                prestataire.setMetier(lireTexte(cursor, idxMetier));
                prestataire.setDescription(lireTexte(cursor, idxDescription));
                prestataire.setZoneIntervention(lireTexte(cursor, idxZone));
                prestataire.setNoteMoyenne(cursor.getDouble(idxNote));
                prestataire.setNombreAvis(cursor.getInt(idxNombreAvis));
                prestataire.setLatitude(lireDouble(cursor, idxLatitude));
                prestataire.setLongitude(lireDouble(cursor, idxLongitude));
                prestataire.setNom(lireTexte(cursor, idxNom));
                prestataire.setEmail(lireTexte(cursor, idxEmail));
                prestataire.setTelephone(lireTexte(cursor, idxTelephone));
                prestataire.setVille(lireTexte(cursor, idxVille));
                if (position != null && prestataire.aDesCoordonnees()) {
                    prestataire.setDistanceKm((float) GeoUtil.distanceKm(
                            position.getLatitude(), position.getLongitude(),
                            prestataire.getLatitude(), prestataire.getLongitude()));
                }
                liste.add(prestataire);
            }
        } finally {
            cursor.close();
        }
        trierPrestataires(liste, tri);
        return liste;
    }

    private static String lireTexte(Cursor cursor, int index) {
        return cursor.isNull(index) ? null : cursor.getString(index);
    }

    private static Double lireDouble(Cursor cursor, int index) {
        return cursor.isNull(index) ? null : cursor.getDouble(index);
    }

    private void trierPrestataires(List<Prestataire> liste, int tri) {
        if (tri == TRI_DISTANCE) {
            Collections.sort(liste, new Comparator<Prestataire>() {
                @Override
                public int compare(Prestataire a, Prestataire b) {
                    boolean aDistance = a.getDistanceKm() >= 0f;
                    boolean bDistance = b.getDistanceKm() >= 0f;
                    if (aDistance && bDistance) {
                        return Float.compare(a.getDistanceKm(), b.getDistanceKm());
                    }
                    if (aDistance) {
                        return -1;
                    }
                    if (bDistance) {
                        return 1;
                    }
                    return comparerNoteNom(a, b);
                }
            });
        } else if (tri == TRI_NOM) {
            Collections.sort(liste, new Comparator<Prestataire>() {
                @Override
                public int compare(Prestataire a, Prestataire b) {
                    int comparaison = a.getNom().compareToIgnoreCase(b.getNom());
                    if (comparaison != 0) {
                        return comparaison;
                    }
                    return comparerNoteNom(a, b);
                }
            });
        } else {
            Collections.sort(liste, new Comparator<Prestataire>() {
                @Override
                public int compare(Prestataire a, Prestataire b) {
                    return comparerNoteNom(a, b);
                }
            });
        }
    }

    private int comparerNoteNom(Prestataire a, Prestataire b) {
        int comparaison = Double.compare(b.getNoteMoyenne(), a.getNoteMoyenne());
        if (comparaison != 0) {
            return comparaison;
        }
        return a.getNom().compareToIgnoreCase(b.getNom());
    }

    private void afficherChargementCatalogue(boolean enCours) {
        progressCatalogue.setVisibility(enCours ? View.VISIBLE : View.GONE);
        if (enCours) {
            listeCatalogue.setVisibility(View.GONE);
            layoutVide.setVisibility(View.GONE);
            layoutErreur.setVisibility(View.GONE);
        }
    }

    private void afficherResultats(List<Prestataire> resultat) {
        adaptateur.clear();
        if (resultat != null) {
            adaptateur.addAll(resultat);
        }
        adaptateur.notifyDataSetChanged();
        boolean vide = resultat == null || resultat.isEmpty();
        layoutVide.setVisibility(vide ? View.VISIBLE : View.GONE);
        listeCatalogue.setVisibility(vide ? View.GONE : View.VISIBLE);
        layoutErreur.setVisibility(View.GONE);
    }

    private void afficherErreurCatalogue() {
        adaptateur.clear();
        adaptateur.notifyDataSetChanged();
        listeCatalogue.setVisibility(View.GONE);
        layoutVide.setVisibility(View.GONE);
        layoutErreur.setVisibility(View.VISIBLE);
    }

    private boolean aPermissionLocalisation() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void demanderPermissionLocalisation() {
        if (demandePermissionEnCours) {
            return;
        }
        permissionDemandee = true;
        demandePermissionEnCours = true;
        tvLocalisation.setText(R.string.catalogue_localisation_requise);
        btnLocalisationAction.setVisibility(View.GONE);
        actionLocalisation = ACTION_LOCALISATION_PERMISSION;
        ActivityCompat.requestPermissions(this,
                new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                },
                REQUEST_CODE_LOCALISATION);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CODE_LOCALISATION) {
            demandePermissionEnCours = false;
            if (aPermissionLocalisation()) {
                demarrerLocalisation();
            } else {
                afficherFallbackLocalisation(R.string.catalogue_localisation_refusee,
                        ACTION_LOCALISATION_PERMISSION);
            }
        }
    }

    private void demarrerLocalisation() {
        if (positionUtilisateur != null) {
            return;
        }
        if (!aPermissionLocalisation()) {
            afficherFallbackLocalisation(R.string.catalogue_localisation_refusee,
                    ACTION_LOCALISATION_PERMISSION);
            return;
        }
        if (locationManager == null) {
            afficherFallbackLocalisation(R.string.catalogue_localisation_indisponible,
                    ACTION_LOCALISATION_REESSAYER);
            return;
        }
        boolean gpsActif = fournisseurActif(LocationManager.GPS_PROVIDER);
        boolean reseauActif = fournisseurActif(LocationManager.NETWORK_PROVIDER);
        if (!gpsActif && !reseauActif) {
            afficherFallbackLocalisation(R.string.catalogue_localisation_gps_desactive,
                    ACTION_LOCALISATION_GPS);
            return;
        }
        String fournisseur = gpsActif ? LocationManager.GPS_PROVIDER : LocationManager.NETWORK_PROVIDER;
        Location derniere = lireDernierePosition(fournisseur);
        if (derniere == null && gpsActif && reseauActif) {
            derniere = lireDernierePosition(LocationManager.NETWORK_PROVIDER);
        }
        if (derniere != null) {
            surLocalisationObtenue(derniere);
            return;
        }

        tvLocalisation.setText(R.string.catalogue_localisation_en_cours);
        btnLocalisationAction.setVisibility(View.GONE);
        actionLocalisation = ACTION_LOCALISATION_AUCUNE;
        localisationEnAttente = true;
        demanderPositionActuelle(fournisseur);
        handlerPrincipal.postDelayed(expirationLocalisation, DELAI_LOCALISATION_MS);
    }

    private boolean fournisseurActif(String fournisseur) {
        try {
            return locationManager.isProviderEnabled(fournisseur);
        } catch (IllegalArgumentException e) {
            Log.w(TAG, "Fournisseur de localisation inconnu", e);
            return false;
        }
    }

    private Location lireDernierePosition(String fournisseur) {
        try {
            return locationManager.getLastKnownLocation(fournisseur);
        } catch (SecurityException e) {
            Log.w(TAG, "Lecture de la derniere position refusee", e);
            return null;
        } catch (IllegalArgumentException e) {
            Log.w(TAG, "Fournisseur de localisation inconnu", e);
            return null;
        }
    }

    @SuppressWarnings("deprecation")
    private void demanderPositionActuelle(String fournisseur) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                annulationLocalisation = new CancellationSignal();
                locationManager.getCurrentLocation(fournisseur, annulationLocalisation,
                        getMainExecutor(), new Consumer<Location>() {
                            @Override
                            public void accept(Location location) {
                                if (location != null) {
                                    surLocalisationObtenue(location);
                                } else {
                                    surEchecLocalisation();
                                }
                            }
                        });
            } else {
                ecouteurLocalisation = new LocationListener() {
                    @Override
                    public void onLocationChanged(Location location) {
                        if (location != null) {
                            surLocalisationObtenue(location);
                        }
                    }
                };
                locationManager.requestSingleUpdate(fournisseur, ecouteurLocalisation,
                        Looper.getMainLooper());
            }
        } catch (SecurityException e) {
            Log.w(TAG, "Demande de position refusee", e);
            surEchecLocalisation();
        } catch (IllegalArgumentException e) {
            Log.w(TAG, "Demande de position impossible", e);
            surEchecLocalisation();
        }
    }

    private void surLocalisationObtenue(Location location) {
        arreterEcouteLocalisation();
        positionUtilisateur = location;
        tvLocalisation.setText(getString(R.string.catalogue_localisation_activee,
                location.getLatitude(), location.getLongitude()));
        btnLocalisationAction.setVisibility(View.GONE);
        actionLocalisation = ACTION_LOCALISATION_AUCUNE;
        triCourant = TRI_DISTANCE;
        installerTri();
        chargerCatalogue();
    }

    private void surEchecLocalisation() {
        arreterEcouteLocalisation();
        afficherFallbackLocalisation(R.string.catalogue_localisation_indisponible,
                ACTION_LOCALISATION_REESSAYER);
    }

    private void surExpirationLocalisation() {
        if (positionUtilisateur != null) {
            return;
        }
        arreterEcouteLocalisation();
        afficherFallbackLocalisation(R.string.catalogue_localisation_indisponible,
                ACTION_LOCALISATION_REESSAYER);
    }

    private void arreterEcouteLocalisation() {
        handlerPrincipal.removeCallbacks(expirationLocalisation);
        if (annulationLocalisation != null) {
            annulationLocalisation.cancel();
            annulationLocalisation = null;
        }
        if (locationManager != null && ecouteurLocalisation != null) {
            try {
                locationManager.removeUpdates(ecouteurLocalisation);
            } catch (SecurityException e) {
                Log.w(TAG, "Impossible de retirer l'ecouteur de localisation", e);
            }
            ecouteurLocalisation = null;
        }
        localisationEnAttente = false;
    }

    private void afficherFallbackLocalisation(int messageRes, int action) {
        tvLocalisation.setText(messageRes);
        actionLocalisation = action;
        if (action == ACTION_LOCALISATION_PERMISSION) {
            btnLocalisationAction.setText(R.string.btn_catalogue_autoriser_localisation);
            btnLocalisationAction.setVisibility(View.VISIBLE);
        } else if (action == ACTION_LOCALISATION_GPS) {
            btnLocalisationAction.setText(R.string.btn_catalogue_activer_localisation);
            btnLocalisationAction.setVisibility(View.VISIBLE);
        } else if (action == ACTION_LOCALISATION_REESSAYER) {
            btnLocalisationAction.setText(R.string.btn_catalogue_reessayer);
            btnLocalisationAction.setVisibility(View.VISIBLE);
        } else {
            btnLocalisationAction.setVisibility(View.GONE);
        }
    }

    private void surActionLocalisation() {
        switch (actionLocalisation) {
            case ACTION_LOCALISATION_PERMISSION:
                if (!aPermissionLocalisation()) {
                    boolean peutRedemander = ActivityCompat.shouldShowRequestPermissionRationale(
                            this, Manifest.permission.ACCESS_FINE_LOCATION)
                            || ActivityCompat.shouldShowRequestPermissionRationale(
                            this, Manifest.permission.ACCESS_COARSE_LOCATION);
                    if (permissionDemandee && !peutRedemander) {
                        ouvrirParametresApplication();
                    } else {
                        demanderPermissionLocalisation();
                    }
                } else {
                    demarrerLocalisation();
                }
                break;
            case ACTION_LOCALISATION_GPS:
                ouvrirParametresLocalisation();
                break;
            case ACTION_LOCALISATION_REESSAYER:
                if (!aPermissionLocalisation()) {
                    demanderPermissionLocalisation();
                } else {
                    demarrerLocalisation();
                }
                break;
            default:
                break;
        }
    }

    private void ouvrirParametresApplication() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.fromParts("package", getPackageName(), null));
        startActivity(intent);
    }

    private void ouvrirParametresLocalisation() {
        Intent intent = new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS);
        startActivity(intent);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_accueil, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_accueil_filtrer) {
            spinnerCategorie.performClick();
            return true;
        } else if (id == R.id.action_accueil_rafraichir) {
            syncFromApi();
            return true;
        } else if (id == R.id.action_accueil_changer_role) {
            Toast.makeText(this, "Utilisez l'accueil pour changer de rôle.", Toast.LENGTH_SHORT).show();
            return true;
        } else if (id == R.id.action_accueil_aide) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.aide_titre)
                    .setMessage(R.string.aide_message)
                    .setPositiveButton(R.string.btn_annuler, null)
                    .show();
            return true;
        } else if (id == R.id.action_accueil_deconnexion) {
            setResult(RESULT_OK);
            finish();
            return true;
        }
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void syncFromApi() {
        afficherChargementCatalogue(true);
        RemoteApi.fetchPrestataires(new RemoteApi.Callback() {
            @Override
            public void onResult(List<PrestataireDto> prestataires, boolean success) {
                if (!isFinishing() && !isDestroyed()) {
                    if (success) {
                        afficherResultatsApi(prestataires);
                        Toast.makeText(CatalogueActivity.this, R.string.api_sync_ok, Toast.LENGTH_SHORT).show();
                    } else {
                        chargerCatalogue();
                        Toast.makeText(CatalogueActivity.this, R.string.api_sync_echec, Toast.LENGTH_SHORT).show();
                    }
                }
            }
        });
    }

    private void afficherResultatsApi(List<PrestataireDto> dtos) {
        adaptateur.clear();
        if (dtos != null) {
            for (PrestataireDto dto : dtos) {
                Prestataire p = new Prestataire();
                p.setId(dto.id);
                p.setNom(dto.nom);
                p.setMetier(dto.metier);
                p.setVille(dto.ville);
                p.setNoteMoyenne(dto.note);
                p.setNombreAvis(0);
                adaptateur.add(p);
            }
        }
        adaptateur.notifyDataSetChanged();
        boolean vide = dtos == null || dtos.isEmpty();
        layoutVide.setVisibility(vide ? View.VISIBLE : View.GONE);
        listeCatalogue.setVisibility(vide ? View.GONE : View.VISIBLE);
        layoutErreur.setVisibility(View.GONE);
        progressCatalogue.setVisibility(View.GONE);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_PERMISSION_DEMANDEE, permissionDemandee);
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "onStart");
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "onResume");
        if (positionUtilisateur == null) {
            if (aPermissionLocalisation()) {
                demarrerLocalisation();
            } else if (!permissionDemandee) {
                demanderPermissionLocalisation();
            } else if (!demandePermissionEnCours) {
                afficherFallbackLocalisation(R.string.catalogue_localisation_refusee,
                        ACTION_LOCALISATION_PERMISSION);
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.d(TAG, "onPause");
        arreterEcouteLocalisation();
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "onStop");
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        Log.d(TAG, "onRestart");
    }

    @Override
    protected void onDestroy() {
        arreterEcouteLocalisation();
        handlerPrincipal.removeCallbacksAndMessages(null);
        executeur.shutdownNow();
        if (dbHelper != null) {
            dbHelper.close();
        }
        super.onDestroy();
        Log.d(TAG, "onDestroy");
    }
}
