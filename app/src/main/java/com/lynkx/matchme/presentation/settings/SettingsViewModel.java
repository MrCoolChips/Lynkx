package com.lynkx.matchme.presentation.settings;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;

import com.lynkx.matchme.BuildConfig;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * ViewModel gérant la logique métier des paramètres, notamment les actions irréversibles.
 * <p>
 * <b>Note technique :</b> L'utilisation de {@link HttpURLConnection} sur un thread secondaire
 * est privilégiée ici pour garantir un contrôle granulaire sur les timeouts et le formatage
 * du flux JSON sortant vers le script PHP de suppression.
 * </p>
 * @author LYNKX Development Team
 */
public class SettingsViewModel extends AndroidViewModel {
    /** * URL de base. Note : Le protocole HTTP est utilisé ici pour assurer la compatibilité
     * avec les redirections du serveur Nicolas-Denis sur les méthodes POST.
     */
    private final String BASE_URL = "http://www.nicolas-denis.net/lynkx/Scripts/";

    public SettingsViewModel(@NonNull Application application) {
        super(application);
    }

    
    /**
     * Exécute la requête de suppression définitive du compte utilisateur.
     * <p>
     * <b>Processus :</b>
     * 1. Ouverture d'une connexion POST vers {@code LY-suppr_profil.php}.
     * 2. Envoi des identifiants (ID technique et mot de passe de confirmation) en JSON.
     * 3. Analyse de la réponse 'agree' pour confirmer l'effacement en base de données.
     * </p>
     * @param userId Identifiant unique de l'utilisateur (20 caractères).
     * @param password Mot de passe de confirmation requis pour valider l'action.
     * @param callback Interface de retour pour informer l'Activity du résultat.
     */
    public void deleteAccount(String userId, String password, final DeleteCallback callback) {
        // Exécution hors du thread UI pour éviter le blocage de l'interface (ANR)
        new Thread(() -> {
            try {
                URL url = new URL(BASE_URL + "LY-suppr_profil.php");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setConnectTimeout(10000); // Timeout de 10s pour prévenir les zones blanches
                conn.setRequestProperty("Content-Type", "application/json");
                // --- Authentification Basic ---
                String basicAuth = "Basic " + Base64.encodeToString((BuildConfig.API_KEY + ":" + BuildConfig.API_PASS).getBytes(), Base64.NO_WRAP);
                conn.setRequestProperty("Authorization", basicAuth);
                // --- Construction du corps JSON ---
                // Les clés id_user_Mu57 et pwd_user_4hC3 sont conformes aux spécifications du script.
                JSONObject json = new JSONObject();
                json.put("id_user_Mu57", userId.trim());
                json.put("pwd_user_4hC3", password.trim());

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(json.toString().getBytes(StandardCharsets.UTF_8));
                }
                // --- Traitement de la réponse ---
                if (conn.getResponseCode() == 200) {
                    BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                    // Nettoyage pour éviter les caractères invisibles polluant le JSON
                    String responseBody = sb.toString().trim();
                    JSONObject responseJson = new JSONObject(responseBody);
                    // La logique métier serveur retourne agree="0" en cas de succès
                    boolean isSuccess = "0".equals(responseJson.optString("agree", "1"));
                    // Retour impératif sur le thread Main pour mettre à jour l'UI (Dialogs, Intent)
                    new Handler(Looper.getMainLooper()).post(() -> callback.onResult(isSuccess));
                } else {
                    new Handler(Looper.getMainLooper()).post(() -> callback.onResult(false));
                }
            } catch (Exception e) {
                Log.e("SettingsViewModel", "Erreur lors de la suppression du compte : " + e.getMessage(), e);
                new Handler(Looper.getMainLooper()).post(() -> callback.onResult(false));
            }
        }).start();
    }

    /**
     * Interface de communication pour le résultat de la suppression.
     */
    public interface DeleteCallback {
        /**
         * @param success True si le compte a été supprimé avec succès.
         */
        void onResult(boolean success);
    }
}
