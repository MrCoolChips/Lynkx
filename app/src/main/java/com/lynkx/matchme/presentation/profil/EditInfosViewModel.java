package com.lynkx.matchme.presentation.profil;

import android.app.Application;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.Log;
import androidx.lifecycle.ViewModel;
import com.lynkx.matchme.BuildConfig;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * ViewModel gérant la logique de mise à jour du profil utilisateur.
 * <p>
 * <b>Spécificités techniques :</b>
 * <ul>
 * <li>Gestion de requêtes asynchrones via des Threads natifs (pour un contrôle total du flux).</li>
 * <li>Double format de transmission : JSON pour les infos profil, Form-Data pour la photo.</li>
 * <li>Utilisation de {@link Handler} pour retourner les résultats sur le Main Thread (UI Thread).</li>
 * </ul>
 * </p>
 */
public class EditInfosViewModel extends ViewModel {
    /** Callback permettant de notifier l'Activity de la réussite ou de l'échec d'une opération */
    public interface UpdateCallback { void onResult(boolean success); }
    /** En-tête d'authentification Basic calculé une seule fois pour la session */
    private final String AUTH_HEADER = "Basic " + Base64.encodeToString((BuildConfig.API_KEY + ":" + BuildConfig.API_PASS).getBytes(), Base64.NO_WRAP);

    /**
     * Met à jour les informations textuelles du profil sur le serveur.
     * <p>Utilise le format <b>application/json</b>.</p>
     * * @param userId ID de l'utilisateur.
     * @param pseudo Nouveau pseudo choisi.
     * @param gender Genre ("H" ou "F").
     * @param texte Description de profil.
     * @param callback Retourne true si le code HTTP est 200.
     */
    public void updateProfil(String userId, String pseudo, String gender, String texte, UpdateCallback callback) {
        new Thread(() -> {
            try {
                URL url = new URL("http://www.nicolas-denis.net/lynkx/Scripts/LY-maj_profil4.php");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setRequestProperty("Authorization", AUTH_HEADER);
                conn.setRequestProperty("Content-Type", "application/json");
                // Construction du corps de la requête JSON avec les clés spécifiques à l'API
                JSONObject json = new JSONObject();
                json.put("id_user_Yd39", userId.trim());
                json.put("pseudo_user_AFJQ", pseudo);
                json.put("gender_user_57Tu", gender);
                json.put("texte_iZ55", texte);
                json.put("country_user_7T2p", "FR"); // Valeurs par défaut requises par le script
                json.put("city_user_G5s6", "PARIS");
                json.put("num_user_c67V", "");
                json.put("loisirs_4yt2", "");

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(json.toString().getBytes(StandardCharsets.UTF_8));
                }

                int code = conn.getResponseCode();
                // Redirection du résultat vers le thread principal pour l'UI
                new Handler(Looper.getMainLooper()).post(() -> callback.onResult(code == 200));
            } catch (Exception e) {
                new Handler(Looper.getMainLooper()).post(() -> callback.onResult(false));
            }
        }).start();
    }

    /**
     * Compresse et envoie une image au serveur.
     * <p>
     * <b>Note importante :</b> Cette méthode utilise le format <b>x-www-form-urlencoded</b>.
     * C'est le format requis pour que le script PHP puisse peupler la superglobale {@code $_POST}
     * avec les données de l'image Base64.
     * </p>
     * * @param userId ID de l'utilisateur.
     * @param bitmap L'image à envoyer (sera compressée en JPEG à 50%).
     * @param callback Retourne true si le serveur répond "agree: 0".
     */
    public void uploadPhoto(String userId, Bitmap bitmap, UpdateCallback callback) {
        new Thread(() -> {
            try {
                // 1. Préparation de l'image : Compression (JPEG 50%) et Encodage Base64
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                bitmap.compress(Bitmap.CompressFormat.JPEG, 50, baos);
                String base64Image = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);

                URL url = new URL("http://www.nicolas-denis.net/lynkx/Scripts/LY-envoi_photo.php");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setRequestProperty("Authorization", AUTH_HEADER);
                // Formatage type formulaire pour la compatibilité PHP $_POST
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
                // 2. Construction de la chaîne de paramètres encodés URL
                String postData = "id_user_t7B9=" + URLEncoder.encode(userId.trim(), "UTF-8") +
                        "&image_e82U=" + URLEncoder.encode(base64Image, "UTF-8");

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(postData.getBytes(StandardCharsets.UTF_8));
                }

                if (conn.getResponseCode() == 200) {
                    BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line; while ((line = br.readLine()) != null) sb.append(line);
                    // Nettoyage de la réponse (pour ignorer d'éventuels warnings PHP avant le JSON)
                    String raw = sb.toString();
                    int startJson = raw.indexOf("{");
                    if (startJson != -1) {
                        JSONObject res = new JSONObject(raw.substring(startJson));

                        boolean success = res.optString("agree", "1").equals("0");
                        new Handler(Looper.getMainLooper()).post(() -> callback.onResult(success));
                    } else {
                        new Handler(Looper.getMainLooper()).post(() -> callback.onResult(false));
                    }
                } else {
                    new Handler(Looper.getMainLooper()).post(() -> callback.onResult(false));
                }
            } catch (Exception e) {
                Log.e("UPLOAD_PHOTO", "Erreur réseau", e);
                new Handler(Looper.getMainLooper()).post(() -> callback.onResult(false));
            }
        }).start();
    }
}
