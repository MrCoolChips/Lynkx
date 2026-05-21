package com.lynkx.matchme.presentation.questionnaire.definition;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.Button;
import android.widget.TextView;
import android.widget.ProgressBar;
import android.util.Log;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import com.lynkx.matchme.BuildConfig;
import com.lynkx.matchme.R;
import com.lynkx.matchme.data.local.SessionManager;
import com.lynkx.matchme.util.DialogHelper;

import org.json.JSONObject;
import org.json.JSONArray;

import java.io.InputStream;
import java.io.OutputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

/**
 * Activité de la couche Présentation orchestrant le questionnaire de définition psychologique ou comportementale du profil.
 * <p>
 * Cette classe pilote un parcours séquentiel interactif où l'utilisateur sélectionne l'une des deux images affichées. 
 * Elle prend en charge le chargement de médias distants protégés par Basic Auth, intègre une politique robuste de réenvoi 
 * automatique sur incident réseau (Retry Policy), gère la mémoire d'état lors des retours en arrière ve persiste l'avancement 
 * au sein des SharedPreferences locaux.
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.appcompat.app.AppCompatActivity
 */
public class DefProfilActivity extends AppCompatActivity {

    /** Widgets graphiques (ImageView) recevant les images alternatives de choix (gauche ve droite). */
    private ImageView imgLeft, imgRight;
    
    /** Boutons de commande permettant de valider l'avancement ou de retourner à la question précédente. */
    private Button btnNext, btnBack;
    
    /** Libellé textuel interactif permettant d'interrompre ve de passer le questionnaire. */
    private TextView tvSkip;
    
    /** Indicateur de progression linéaire reflétant le taux de complétion du questionnaire. */
    private ProgressBar progressBar;

    /** Fenêtre modale d'attente bloquante affichée durant le rapatriement initial des questions. */
    private AlertDialog loadingDialog;

    /** Index incrémentiel identifiant l'étape (la question) courante du questionnaire. */
    private int step = 0;
    
    /** Code numérique mémorisant le choix actif de l'étape (0 = Gauche, 1 = Droite, -1 = Aucun/Suivant). */
    private int choix = -1;

    /** Liste dynamique archivant séquentiellement les décisions prises par l'utilisateur à chaque étape. */
    private ArrayList<Integer> choixList = new ArrayList<>();

    /** Métadonnées textuelles associées à l'identité de l'utilisateur connecté pour la session courante. */
    private String idUser, pseudoUser;

    /** Collection d'adresses URL pointant vers les images de l'alternative gauche. */
    private ArrayList<String> urlImagesLeft = new ArrayList<>();
    
    /** Collection d'adresses URL pointant vers les images de l'alternative droite. */
    private ArrayList<String> urlImagesRight = new ArrayList<>();

    /** Identifiants de sécurité bruts exploités pour forger l'en-tête de protocole Authorization Basic. */
    private final String credentials = BuildConfig.API_KEY + ":" + BuildConfig.API_PASS;

    /**
     * Initialise l'interface graphique de l'activité, résout les pivots de session, câble les intercepteurs 
     * d'événements matériels ve amorce le chargement distant des questions.
     *
     * @param savedInstanceState Bundle de sauvegarde contenant les données de restauration de l'activité.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_def_profil);

        // Résolution ve liaison des composants graphiques décrits dans le layout XML
        imgLeft = findViewById(R.id.imgLeft);
        imgRight = findViewById(R.id.imgRight);
        btnNext = findViewById(R.id.btnNext);
        btnBack = findViewById(R.id.btnBack);
        tvSkip = findViewById(R.id.tvSkip);
        progressBar = findViewById(R.id.progressBar);

        idUser = getIntent().getStringExtra("id_user");
        pseudoUser = getIntent().getStringExtra("pseudo_user");

        // Désaliénation des métadonnées de session si absentes de l'Intent d'entrée
        if (idUser == null || idUser.trim().isEmpty()) {
            SessionManager session = new SessionManager(this);
            idUser = session.getIdUser();
            pseudoUser = session.getPseudo();
        }

        Log.d("DEF_PROFIL", "idUser utilisé = " + idUser);

        if (idUser == null || idUser.trim().isEmpty()) {
            DialogHelper.showError(this,
                    getString(R.string.error_user_not_found_title),
                    getString(R.string.error_user_not_found_message));
            finish();
            return;
        }

        // Interception du signal physique du bouton de retour Android pour gérer le recul des étapes
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                handleBackAction();
            }
        });

        fetchQuestions();
        bindActions();
    }

    /**
     * Assigne les écouteurs de clics tactiles sur l'ensemble des boutons ve zones interactives de l'écran.
     */
    private void bindActions() {
        imgLeft.setOnClickListener(v -> {
            choix = 0;
            saveAndNext();
        });

        imgRight.setOnClickListener(v -> {
            choix = 1;
            saveAndNext();
        });

        btnNext.setOnClickListener(v -> {
            choix = -1;
            saveAndNext();
        });

        btnBack.setOnClickListener(v -> handleBackAction());

        tvSkip.setOnClickListener(v -> {
            DialogHelper.showConfirmation(this,
                    getString(R.string.dialog_skip_questionnaire_title),
                    getString(R.string.dialog_skip_questionnaire_message),
                    () -> {
                        marquerProfilNonDefini();
                        goToHome();
                    });
        });
    }

    /**
     * Archive la décision de l'étape courante ve orchestre le passage à la question suivante.
     * <p>
     * <b>Clôture du parcours :</b> Si l'index de progression atteint la borne maximale de la collection, 
     * l'activité verrouille l'état complété dans les préférences, amorce un thread de soumission globale ve 
     * redirige l'utilisateur vers le tableau de bord principal.
     * </p>
     */
    private void saveAndNext() {
        // Enregistrement ou écrasement du choix indexé selon le niveau de progression
        if (step < choixList.size()) {
            choixList.set(step, choix);
        } else {
            choixList.add(choix);
        }

        if (step < urlImagesLeft.size() - 1) {
            step++;
            // Restauration d'un choix antérieur si existant, ou initialisation à vide (-1)
            choix = (step < choixList.size()) ? choixList.get(step) : -1;
            loadImages();
        } else {
            // Clôture nominale du questionnaire
            marquerProfilDefini();
            new Thread(this::sendAllChoices).start();

            DialogHelper.showFlashSuccess(this,
                    getString(R.string.flash_questionnaire_done_title),
                    getString(R.string.flash_questionnaire_done_message),
                    this::goToHome);
        }
    }

    /**
     * Enregistre de façon persistante l'état de complétion positive du questionnaire au sein des SharedPreferences.
     */
    private void marquerProfilDefini() {
        SharedPreferences prefs = getSharedPreferences("APP_PREF", MODE_PRIVATE);
        prefs.edit()
                .putBoolean("profil_defini_" + idUser, true)
                .apply();
        Log.d("DEF_PROFIL_SAVE", "profil_defini_" + idUser + " = true");
    }

    /**
     * Enregistre de façon persistante l'état de vacuité ou d'abandon du questionnaire au sein des SharedPreferences.
     */
    private void marquerProfilNonDefini() {
        SharedPreferences prefs = getSharedPreferences("APP_PREF", MODE_PRIVATE);
        prefs.edit()
                .putBoolean("profil_defini_" + idUser, false)
                .apply();
        Log.d("DEF_PROFIL_SAVE", "profil_defini_" + idUser + " = false");
    }

    /**
     * Gère la régression d'étape de l'utilisateur. Recule l'index d'unité, restaure la décision 
     * passée ve actualise l'affichage, ou déploie une alerte de confirmation d'abandon si l'utilisateur est à l'index 0.
     */
    private void handleBackAction() {
        if (step > 0) {
            step--;
            choix = (step < choixList.size()) ? choixList.get(step) : -1;
            loadImages();
        } else {
            DialogHelper.showConfirmation(this,
                    getString(R.string.dialog_quit_questionnaire_title),
                    getString(R.string.dialog_quit_questionnaire_message),
                    () -> {
                        marquerProfilNonDefini();
                        goToHome();
                    });
        }
    }

    /**
     * Initialise une connexion HTTP POST asynchrone pour télécharger la structure JSON du questionnaire.
     * <p>
     * <b>Parsing de flux :</b> Envoie une charge utile d'initialisation (génération de la graine à l'index 0), 
     * décode la réponse JSON distante, isole le tableau de nœuds ve extrait les identifiants d'images valides 
     * pour alimenter les listes d'adresses absolues.
     * </p>
     */
    private void fetchQuestions() {
        loadingDialog = DialogHelper.showLoading(this, getString(R.string.loading_questionnaire));

        new Thread(() -> {
            try {
                URL url = new URL("https://www.nicolas-denis.net/lynkx/Scripts/LY-def_profil.php");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);

                String auth = "Basic " + android.util.Base64.encodeToString(credentials.getBytes(StandardCharsets.UTF_8), android.util.Base64.NO_WRAP);
                conn.setRequestProperty("Authorization", auth);
                conn.setRequestProperty("Content-Type", "application/json");

                JSONObject jsonSend = new JSONObject();
                jsonSend.put("id_user_8qR7", idUser);

                JSONArray arr = new JSONArray();
                JSONObject q0 = new JSONObject();
                q0.put("id_question_mU73", 0);
                q0.put("id_img_Ss47", 0);
                arr.put(q0);
                jsonSend.put("questions_3Lp4", arr);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(jsonSend.toString().getBytes(StandardCharsets.UTF_8));
                }

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                reader.close();

                Log.d("DEF_PROFIL_SEND", jsonSend.toString());
                Log.d("DEF_PROFIL_RESPONSE", sb.toString());

                JSONObject json = new JSONObject(sb.toString());

                if (!json.has("question")) {
                    runOnUiThread(() -> {
                        if (loadingDialog != null) loadingDialog.dismiss();
                        DialogHelper.showError(this,
                                getString(R.string.error_load_questions_title),
                                getString(R.string.error_no_questions_received));
                    });
                    return;
                }

                JSONArray questions = json.getJSONArray("question");

                for (int i = 0; i < questions.length(); i++) {
                    JSONObject q = questions.getJSONObject(i);

                    // Filtrage des lignes actives selon l'indicateur d'état technique de l'API
                    if (!q.has("etat") || q.optInt("etat", 1) == 1) {
                        urlImagesLeft.add("https://nicolas-denis.net/lynkx/Images/" + q.getInt("id_img1") + ".jpg");
                        urlImagesRight.add("https://nicolas-denis.net/lynkx/Images/" + q.getInt("id_img2") + ".jpg");
                    }
                }

                runOnUiThread(() -> {
                    if (loadingDialog != null) loadingDialog.dismiss();
                    loadImages();
                });

            } catch (Exception e) {
                Log.e("DEF_PROFIL_DEBUG", "ERREUR FETCH", e);
                runOnUiThread(() -> {
                    if (loadingDialog != null) loadingDialog.dismiss();
                    DialogHelper.showError(this, getString(R.string.error_load_questions_title), getString(R.string.error_load_questions_message));
                });
            }
        }).start();
    }

    /**
     * Ajuste l'état d'avancement de la jauge graphique ve déclenche le chargement en parallèle 
     * des deux alternatives visuelles liées à l'étape courante.
     */
    private void loadImages() {
        if (step < urlImagesLeft.size()) {
            progressBar.setMax(urlImagesLeft.size());
            progressBar.setProgress(step + 1);

            loadImageWithAuth(urlImagesLeft.get(step), imgLeft);
            loadImageWithAuth(urlImagesRight.get(step), imgRight);
        }
    }

    /**
     * Initialise un flux réseau POST d'arrière-plan synchrone pour télécharger un fichier binaire image protégé 
     * ve matérialise l'instance Bitmap finale sur son conteneur graphique.
     *
     * @param imageUrl  L'adresse URL d'accès absolu au fichier JPEG distant.
     * @param imageView Le composant récepteur ImageView devant afficher l'image.
     */
    private void loadImageWithAuth(String imageUrl, ImageView imageView) {
        new Thread(() -> {
            try {
                URL url = new URL(imageUrl);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();

                String auth = "Basic " + android.util.Base64.encodeToString(credentials.getBytes(StandardCharsets.UTF_8), android.util.Base64.NO_WRAP);
                conn.setRequestProperty("Authorization", auth);

                // Décodage du flux brut en objet Bitmap exploitable matériellement
                try (InputStream is = conn.getInputStream()) {
                    Bitmap bitmap = BitmapFactory.decodeStream(is);
                    runOnUiThread(() -> {
                        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                        imageView.setImageBitmap(bitmap);
                    });
                }

            } catch (Exception e) {
                Log.e("DEF_PROFIL_DEBUG", "ERREUR LOAD", e);
            }
        }).start();
    }

    /**
     * Transmet l'intégralité du tableau de choix consolidé à l'infrastructure réseau distante de l'API.
     * <p>
     * <b>Retry Policy (Politique de résilience) :</b> En présence d'incidents d'infrastructures intermittents 
     * (erreurs HTTP 503 générées par des surcharges de passerelles proxies), l'algorithme intercepte le code de retour, 
     * suspend l'exécution du thread pendant 2000 ms ve initie une nouvelle tentative de soumission (jusqu'à 4 essais), 
     * prémunissant le système contre les pertes sèches de données utilisateurs.
     * </p>
     */
    private void sendAllChoices() {
        final int MAX_RETRIES = 4;
        final long RETRY_DELAY_MS = 2000;

        try {
            JSONObject json = new JSONObject();
            json.put("id_user_8qR7", idUser);

            JSONArray arr = new JSONArray();
            for (int i = 0; i < choixList.size(); i++) {
                if (choixList.get(i) != -1) {
                    JSONObject q = new JSONObject();
                    q.put("id_question_mU73", i + 1); // Alignement base 1 pour correspondre à la signature de la BDD
                    q.put("id_img_Ss47", choixList.get(i));
                    arr.put(q);
                }
            }
            json.put("questions_3Lp4", arr);

            // Boucle d'implémentation de la politique de Retry
            for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
                try {
                    URL url = new URL("https://www.nicolas-denis.net/lynkx/Scripts/LY-def_profil.php");
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setDoOutput(true);

                    String auth = "Basic " + android.util.Base64.encodeToString(credentials.getBytes(StandardCharsets.UTF_8), android.util.Base64.NO_WRAP);
                    conn.setRequestProperty("Authorization", auth);
                    conn.setRequestProperty("Content-Type", "application/json");

                    try (OutputStream os = conn.getOutputStream()) {
                        os.write(json.toString().getBytes(StandardCharsets.UTF_8));
                    }

                    int code = conn.getResponseCode();
                    Log.d("DEF_PROFIL_SEND", "attempt=" + attempt + " code=" + code);

                    // Sortie anticipée immédiate en cas de validation nominale par le serveur
                    if (code == HttpURLConnection.HTTP_OK) return;

                    // Interception spécifique de l'erreur d'indisponibilité pour déclencher le délai d'attente
                    if (code == HttpURLConnection.HTTP_UNAVAILABLE && attempt < MAX_RETRIES) {
                        Log.w("DEF_PROFIL_SEND", "503 — retry dans " + RETRY_DELAY_MS + " ms");
                        Thread.sleep(RETRY_DELAY_MS);
                    }
                } catch (Exception e) {
                    Log.e("DEF_PROFIL_DEBUG", "ERREUR SEND (attempt=" + attempt + ")", e);
                    if (attempt < MAX_RETRIES) Thread.sleep(RETRY_DELAY_MS);
                }
            }
        } catch (Exception e) {
            Log.e("DEF_PROFIL_DEBUG", "ERREUR SEND ALL", e);
        }
    }

    /**
     * Méthode de commodité rattachée à l'acheminement unitaire des requêtes (méthode dépréciée ou réservée aux tests).
     */
    @SuppressWarnings("unused")
    private void sendChoice() {
        sendAllChoices();
    }

    /**
     * Formule les Intent système explicites ve applique le nettoyage de la pile d'activités (Task Stack Clear) 
     * avant de basculer définitivement vers le tableau de bord applicatif.
     */
    private void goToHome() {
        Intent intent = new Intent(DefProfilActivity.this, com.lynkx.matchme.presentation.home.HomeActivity.class);
        // Nettoyage de la pile d'activités pour désigner la HomeActivity comme racine
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra("id_user", idUser);
        intent.putExtra("pseudo_user", pseudoUser);
        startActivity(intent);
        finish();
    }
}