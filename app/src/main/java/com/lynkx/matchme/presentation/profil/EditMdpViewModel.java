package com.lynkx.matchme.presentation.profil;

import androidx.lifecycle.ViewModel;
import com.lynkx.matchme.BuildConfig;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import android.util.Base64;
import android.os.Handler;
import android.os.Looper;

/**
 * ViewModel orchestrant la procédure sécurisée de changement de mot de passe.
 * <p>
 * <b>Logique de fonctionnement :</b>
 * Cette classe exécute un processus en deux étapes obligatoires :
 * 1. Authentification de l'utilisateur avec l'ancien mot de passe (via LY-connexion.php).
 * 2. En cas de succès, mise à jour du profil avec le nouveau mot de passe (via LY-maj_profil4.php).
 * </p>
 * * @author LYNKX Development Team
 */
public class EditMdpViewModel extends ViewModel {

    /** Interface de callback pour communiquer les résultats asynchrones à l'Activity */
    public interface MdpCallback {
        void onResult(boolean success, String message);
    }

    /**
     * Lance la procédure de validation et de mise à jour sur un thread secondaire.
     * * @param email Email pour la vérification initiale.
     * @param oldPassword Ancien mot de passe à valider.
     * @param userId Identifiant utilisateur pour la mise à jour.
     * @param newPassword Nouveau mot de passe à enregistrer.
     * @param callback Callback de retour UI.
     */
    public void validateAndUpdate(String email, String oldPassword, String userId, String newPassword,
                                  String pseudo, String gender, String texte, String country,
                                  String city, String phone, String loisirs, MdpCallback callback) {
        new Thread(() -> {
            try {
                // --- ÉTAPE 1 : VÉRIFICATION DE L'IDENTITÉ ---
                // On utilise le script de connexion existant pour confirmer l'ancien MDP
                if (!checkOldPassword(email, oldPassword)) {
                    postResult(callback, false, "L'ancien mot de passe est incorrect");
                    return;
                }
                // --- ÉTAPE 2 : MISE À JOUR DU MOT DE PASSE ---
                // Si l'étape 1 est validée, on envoie les nouvelles données
                boolean updateSuccess = performUpdate(userId, newPassword, pseudo, gender, texte, country, city, phone, loisirs);

                if (updateSuccess) {
                    postResult(callback, true, "Mot de passe mis à jour !");
                } else {
                    postResult(callback, false, "Erreur serveur lors de la mise à jour");
                }

            } catch (Exception e) {
                postResult(callback, false, "Erreur réseau : " + e.getMessage());
            }
        }).start();
    }

    /**
     * Appelle le script de connexion pour vérifier la validité des identifiants actuels.
     */
    private boolean checkOldPassword(String email, String password) throws Exception {
        URL url = new URL("http://www.nicolas-denis.net/lynkx/Scripts/LY-connexion.php");
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        setupHeaders(conn);

        JSONObject json = new JSONObject();
        json.put("mail_user_4Wb3", email);
        json.put("pwd_user_x5X8", password);

        sendJson(conn, json);
        return readResponse(conn).optString("agree").equals("0");
    }

    /**
     * Appelle le script de mise à jour du profil pour enregistrer le nouveau mot de passe.
     */
    private boolean performUpdate(String userId, String pass, String pseudo, String gender, String texte,
                                  String country, String city, String phone, String loisirs) throws Exception {
        URL url = new URL("http://www.nicolas-denis.net/lynkx/Scripts/LY-maj_profil4.php");
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        setupHeaders(conn);

        JSONObject json = new JSONObject();

        json.put("id_user_Yd39", userId);
        json.put("pwd_user_27eY", pass);
        json.put("pseudo_user_AFJQ", pseudo);
        json.put("gender_user_57Tu", gender);
        json.put("texte_iZ55", texte);
        json.put("country_user_7T2p", country);
        json.put("city_user_G5s6", city);
        json.put("num_user_c67V", phone);
        json.put("loisirs_4yt2", loisirs);

        sendJson(conn, json);
        return readResponse(conn).optString("agree").equals("0");
    }

    /**
     * Configure les en-têtes HTTP requis (Basic Auth et JSON).
     */
    private void setupHeaders(HttpURLConnection conn) {
        String auth = "Basic " + Base64.encodeToString((BuildConfig.API_KEY + ":" + BuildConfig.API_PASS).getBytes(), Base64.NO_WRAP);
        conn.setRequestProperty("Authorization", auth);
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
    }

    /**
     * Écrit le corps JSON dans le flux de sortie de la connexion.
     */
    private void sendJson(HttpURLConnection conn, JSONObject json) throws Exception {
        byte[] bytes = json.toString().getBytes(StandardCharsets.UTF_8);
        try (OutputStream os = conn.getOutputStream()) { os.write(bytes); }
    }

     /**
     * Lit la réponse du serveur et la convertit en objet JSON.
     */
    private JSONObject readResponse(HttpURLConnection conn) throws Exception {
        BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line);
        return new JSONObject(sb.toString());
    }

    /**
     * Utilise le Looper principal pour renvoyer le résultat à l'Activity sur le thread UI.
     */
    private void postResult(MdpCallback cb, boolean success, String msg) {
        new Handler(Looper.getMainLooper()).post(() -> cb.onResult(success, msg));
    }
}
