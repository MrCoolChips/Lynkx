package com.lynkx.matchme.presentation.questionnaire.search;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.lynkx.matchme.BuildConfig;
import com.lynkx.matchme.R;
import com.lynkx.matchme.util.DialogHelper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

/**
 * Activité de la couche Présentation pilotant le questionnaire de recherche de profils (Matching Funnel).
 * <p>
 * Cette classe orchestre un parcours de sélection visuelle itératif pour affiner les critères de recherche.
 * Elle intègre une gestion de mémoire d'état locale pour gérer les retours en arrière à l'identique du questionnaire de définition.
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.appcompat.app.AppCompatActivity
 */
public class RechercheProfilActivity extends AppCompatActivity {

    private ImageView imgLeft, imgRight, btnClose;
    private Button btnPrevious, btnSkip;
    private ProgressBar progressBar;

    private String idUser;
    private final String credentials = BuildConfig.API_KEY + ":" + BuildConfig.API_PASS;

    // Métadonnées de session pour l'API de recherche
    private int idRecherche = 0;
    private final String libRecherche = "search_" + System.currentTimeMillis();

    // État de la question courante affichée à l'écran
    private int currentQuestionId = 0;
    private String currentLeftUrl = "";
    private String currentRightUrl = "";
    private String lastProfilsJson = null;

    // --- LOGIQUE DE MÉMOIRE D'ÉTAT STRICTEMENT CALQUÉE SUR DEFINITION ---
    private int step = 0;
    private int choix = -1;
    private ArrayList<Integer> choixList = new ArrayList<>();

    // Listes d'historique pour reculer localement sans casser le flux dynamique
    private ArrayList<Integer> historyQuestionIds = new ArrayList<>();
    private ArrayList<String> historyUrlLeft = new ArrayList<>();
    private ArrayList<String> historyUrlRight = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_recherche_profil);

        // Résolution et liaison des composants graphiques
        imgLeft = findViewById(R.id.imgLeft);
        imgRight = findViewById(R.id.imgRight);
        btnClose = findViewById(R.id.btnClose);
        btnPrevious = findViewById(R.id.btnPrevious);
        btnSkip = findViewById(R.id.btnSkip);
        progressBar = findViewById(R.id.progressBar);

        idUser = getIntent().getStringExtra("id_user");

        if (idUser == null || idUser.isEmpty()) {
            finish();
            return;
        }

        // Interception du bouton de retour physique d'Android (exactement comme dans DefProfilActivity)
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                handleBackAction();
            }
        });

        fetchFirstQuestion();
        bindActions();
    }

    /**
     * Assigne les écouteurs de clics tactiles à l'identique de l'activité Définition.
     */
    private void bindActions() {
        imgLeft.setOnClickListener(v -> {
            choix = extractIdFromUrl(currentLeftUrl);
            saveAndNext();
        });

        imgRight.setOnClickListener(v -> {
            choix = extractIdFromUrl(currentRightUrl);
            saveAndNext();
        });

        btnSkip.setOnClickListener(v -> {
            choix = 0; // Choix neutre / passer la question
            saveAndNext();
        });

        btnPrevious.setOnClickListener(v -> handleBackAction());

        btnClose.setOnClickListener(v -> showExitDialog());
    }

    /**
     * Archive la décision de l'étape courante et avance dans le questionnaire.
     */
    private void saveAndNext() {
        // Enregistrement ou écrasement du choix indexé selon le niveau de progression
        if (step < choixList.size()) {
            choixList.set(step, choix);
        } else {
            choixList.add(choix);
        }

        // Si on avance vers une étape qu'on avait déjà explorée (suite à des clics sur "Précédent")
        if (step < historyQuestionIds.size() - 1) {
            step++;
            restoreStepFromHistory();
        } else {
            // C'est une nouvelle étape : on envoie la réponse au script PHP pour calculer la suite
            sendChoice(choix);
        }
    }

    /**
     * Gère la régression d'étape de l'utilisateur calquée rigoureusement sur DefProfilActivity.
     */
    private void handleBackAction() {
        if (step > 0) {
            step--;
            restoreStepFromHistory();
        } else {
            showExitDialog();
        }
    }

    /**
     * Restaure instantanément l'affichage visuel depuis les listes mémoires locales (sans appel réseau).
     */
    private void restoreStepFromHistory() {
        currentQuestionId = historyQuestionIds.get(step);
        currentLeftUrl = historyUrlLeft.get(step);
        currentRightUrl = historyUrlRight.get(step);
        choix = (step < choixList.size()) ? choixList.get(step) : -1;

        progressBar.setProgress(step + 1);
        loadImageWithAuth(currentLeftUrl, imgLeft);
        loadImageWithAuth(currentRightUrl, imgRight);
    }

    private void showExitDialog() {
        DialogHelper.showConfirmation(this,
                getString(R.string.dialog_quit_search_title),
                getString(R.string.dialog_quit_search_message),
                this::finish);
    }

    /**
     * Initialise le premier appel réseau avec id_question et id_image à 0.
     */
    private void fetchFirstQuestion() {
        new Thread(() -> {
            try {
                URL url = new URL("https://www.nicolas-denis.net/lynkx/Scripts/LY-rech_profil2.php");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);

                String auth = "Basic " + android.util.Base64.encodeToString(credentials.getBytes(), android.util.Base64.NO_WRAP);
                conn.setRequestProperty("Authorization", auth);
                conn.setRequestProperty("Content-Type", "application/json");

                // Payload conforme à la documentation technique d'entrée
                JSONObject jsonSend = new JSONObject();
                jsonSend.put("id_user_n8S9", idUser);
                jsonSend.put("id_recherche_3s3U", 0);
                jsonSend.put("lib_recherche_6m7T", libRecherche);

                JSONArray arr = new JSONArray();
                JSONObject q0 = new JSONObject();
                q0.put("id_question_e3E6", 0);
                q0.put("id_img_9r2S", 0);
                arr.put(q0);
                jsonSend.put("questions_4n3T", arr);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(jsonSend.toString().getBytes(StandardCharsets.UTF_8));
                }

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();

                handleServerResponse(new JSONObject(sb.toString()), true);
            } catch (Exception e) {
                Log.e("RECH_DEBUG", "Error on initial fetch", e);
            }
        }).start();
    }

    /**
     * Envoie le choix unitaire courant sous forme de tableau au serveur.
     */
    private void sendChoice(int chosenImageId) {
        new Thread(() -> {
            try {
                URL url = new URL("https://www.nicolas-denis.net/lynkx/Scripts/LY-rech_profil2.php");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);

                String auth = "Basic " + android.util.Base64.encodeToString(credentials.getBytes(), android.util.Base64.NO_WRAP);
                conn.setRequestProperty("Authorization", auth);
                conn.setRequestProperty("Content-Type", "application/json");

                // Payload de mise à jour de session
                JSONObject json = new JSONObject();
                json.put("id_user_n8S9", idUser);
                json.put("id_recherche_3s3U", idRecherche);
                json.put("lib_recherche_6m7T", libRecherche);

                JSONArray arr = new JSONArray();
                JSONObject q = new JSONObject();
                q.put("id_question_e3E6", currentQuestionId);
                q.put("id_img_9r2S", chosenImageId);
                arr.put(q);
                json.put("questions_4n3T", arr);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(json.toString().getBytes(StandardCharsets.UTF_8));
                }

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();

                handleServerResponse(new JSONObject(sb.toString()), false);
            } catch (Exception e) {
                Log.e("RECH_DEBUG", "Send choice error", e);
            }
        }).start();
    }

    /**
     * Traite la réponse JSON retournée par le serveur.
     */
    private void handleServerResponse(JSONObject json, boolean isFirstFetch) {
        try {
            int agree = json.optInt("agree", 0);

            if (!json.has("question") && !json.has("Profil") && !json.has("profil")) {
                runOnUiThread(() ->
                        DialogHelper.showError(
                                this,
                                getString(R.string.error_profile_not_defined_title),
                                getString(R.string.error_profile_not_defined_message)
                        )
                );
                return;
            }

            // Capture de l'identifiant de recherche généré au premier retour
            if (json.has("id_recherche")) {
                idRecherche = json.optInt("id_recherche");
            }

            // Gestion de l'affichage d'un nouveau bloc de questions
            if (json.has("question")) {
                JSONArray questions = json.getJSONArray("question");
                if (questions.length() > 0) {
                    JSONObject q = questions.getJSONObject(0);

                    currentQuestionId = q.getInt("id_question");
                    currentLeftUrl = "https://www.nicolas-denis.net/lynkx/Images/" + q.getInt("id_img1") + ".jpg";
                    currentRightUrl = "https://www.nicolas-denis.net/lynkx/Images/" + q.getInt("id_img2") + ".jpg";

                    // Insertion automatique dans nos structures de suivi de l'historique local
                    historyQuestionIds.add(currentQuestionId);
                    historyUrlLeft.add(currentLeftUrl);
                    historyUrlRight.add(currentRightUrl);

                    if (!isFirstFetch) {
                        step++;
                    }

                    runOnUiThread(() -> {
                        loadImageWithAuth(currentLeftUrl, imgLeft);
                        loadImageWithAuth(currentRightUrl, imgRight);

                        int displayStep = step + 1;
                        if (displayStep > 6) displayStep = 6; // Jauge arbitraire à 6 étapes
                        progressBar.setProgress(displayStep);
                    });
                }
            }

            // Sauvegarde temporaire du tableau des profils trouvés
            if (json.has("Profil") || json.has("profil")) {
                JSONArray profils = json.has("Profil") ? json.getJSONArray("Profil") : json.getJSONArray("profil");
                lastProfilsJson = profils.toString();
            }

            // Clôture nominale du questionnaire (agree == 1)
            if (agree == 1) {
                String matchJson = lastProfilsJson != null ? lastProfilsJson : "[]";
                int capturedId = idRecherche;
                runOnUiThread(() -> {
                    Intent resultIntent = new Intent();
                    resultIntent.putExtra("MATCH_LIST_JSON", matchJson);
                    resultIntent.putExtra("ID_RECHERCHE", capturedId);
                    resultIntent.putExtra("LIB_RECHERCHE", libRecherche);
                    setResult(RESULT_OK, resultIntent);
                    finish();
                });
            }

        } catch (Exception e) {
            Log.e("RECH_DEBUG", "JSON parsing error", e);
        }
    }

    /**
     * Rapatrie l'image distante via une connexion sécurisée par Basic Auth.
     */
    private void loadImageWithAuth(String urlImage, ImageView imageView) {
        new Thread(() -> {
            try {
                URL url = new URL(urlImage);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                String auth = "Basic " + android.util.Base64.encodeToString(credentials.getBytes(), android.util.Base64.NO_WRAP);
                conn.setRequestProperty("Authorization", auth);

                try (InputStream is = conn.getInputStream()) {
                    Bitmap bitmap = BitmapFactory.decodeStream(is);
                    runOnUiThread(() -> {
                        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                        imageView.setImageBitmap(bitmap);
                    });
                }
            } catch (Exception e) {
                Log.e("IMG_DEBUG", "Image loading task failure", e);
            }
        }).start();
    }

    /**
     * Extrait l'identifiant numérique brut d'une image depuis son URL absolue.
     */
    private int extractIdFromUrl(String url) {
        try {
            String filename = url.substring(url.lastIndexOf("/") + 1);
            return Integer.parseInt(filename.replace(".jpg", ""));
        } catch (Exception e) {
            return 0;
        }
    }
}