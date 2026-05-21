package com.lynkx.matchme.presentation.questionnaire.search;

import android.content.Context;
import android.os.Bundle;
import android.util.Log;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.lynkx.matchme.R;
import com.lynkx.matchme.data.local.SessionManager;
import com.lynkx.matchme.util.DialogHelper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Activité utilitaire responsable de l'extraction et de la sauvegarde locale des profils matchés.
 * <p>
 * <b>Fonctionnalités :</b>
 * <ul>
 * <li>Récupération de la liste finale des profils après une recherche via {@code LY-rech_profil2.php}.</li>
 * <li>Validation du volume de données avant traitement.</li>
 * <li>Sauvegarde de la liste au format JSON dans le stockage interne de l'application.</li>
 * <li>Gestion des retours utilisateurs et des états de chargement.</li>
 * </ul>
 */
public class ExtractionListe extends AppCompatActivity {

    private static final String TAG = "EXTRACTION_DEBUG";
    private String idUser;
    /** Référence du dialogue de progression pour fermeture asynchrone */
    private AlertDialog loadingDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Activité de traitement, pas de layout spécifique défini par défaut
        SessionManager session = new SessionManager(this);
        idUser = session.getIdUser();
        // Gestion du bouton retour
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                finish();
            }
        });
        // Récupération du nombre de profils à traiter (50 par défaut)
        int nbProfils = getIntent().getIntExtra("NB_PROFILS", 50);
        // Seuil de sécurité pour éviter les traitements trop lourds sur le thread principal
        if (nbProfils < 100) {
            extractAndSaveList();
        } else {
            DialogHelper.showError(this, getString(R.string.error_extraction_volume_title), getString(R.string.error_extraction_volume_message));
        }
    }

    /**
     * Exécute l'appel API pour récupérer les profils et les écrit dans un fichier local.
     * <p>
     * Le processus s'effectue sur un thread séparé pour ne pas bloquer l'UI.
     * Le fichier généré est nommé {@code liste_finale.txt}.
     * </p>
     */
    private void extractAndSaveList() {
        loadingDialog = DialogHelper.showLoading(this, getString(R.string.loading_extraction));

        new Thread(() -> {
            try {
                URL url = new URL("https://www.nicolas-denis.net/lynkx/Scripts/LY-rech_profil2.php");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json");
                // Construction du payload JSON pour l'API de recherche
                JSONObject jsonSend = new JSONObject();
                jsonSend.put("id_user_n8S9", idUser);
                jsonSend.put("id_recherche_3s3U", 0);
                jsonSend.put("lib_recherche_6m7T", "marecher01");
                
                OutputStream os = conn.getOutputStream();
                os.write(jsonSend.toString().getBytes());
                os.close();
                // Lecture de la réponse serveur
                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                reader.close();

                JSONObject response = new JSONObject(sb.toString());
                JSONArray profils = response.has("Profil") ? response.getJSONArray("Profil") : new JSONArray();

                if (profils.length() == 0) {
                    runOnUiThread(() -> {
                        if (loadingDialog != null) loadingDialog.dismiss();
                        DialogHelper.showError(this, getString(R.string.error_extraction_empty_title), getString(R.string.error_extraction_empty_message));
                    });
                    return;
                }
                // Sauvegarde locale sécurisée dans le répertoire privé de l'app
                String filename = "liste_finale.txt";
                FileOutputStream fos = openFileOutput(filename, Context.MODE_PRIVATE);
                fos.write(profils.toString(4).getBytes());
                fos.close();

                runOnUiThread(() -> {
                    if (loadingDialog != null) loadingDialog.dismiss();
                    DialogHelper.showFlashSuccess(this, getString(R.string.flash_extraction_title), getString(R.string.flash_extraction_message, profils.length()), this::finish);
                    Log.d(TAG, "Fichier écrit : " + getFilesDir() + "/" + filename);
                });

            } catch (Exception e) {
                Log.e(TAG, "Erreur extraction", e);
                runOnUiThread(() -> {
                    if (loadingDialog != null) loadingDialog.dismiss();
                    DialogHelper.showError(this, getString(R.string.error_extraction_failed_title), getString(R.string.error_extraction_failed_prefix) + e.getMessage());
                });
            }
        }).start();
    }
}
