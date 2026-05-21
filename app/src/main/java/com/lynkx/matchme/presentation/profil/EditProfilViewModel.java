package com.lynkx.matchme.presentation.profil;

import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.lynkx.matchme.BuildConfig;
import com.lynkx.matchme.domain.model.AuthResult;
import com.lynkx.matchme.domain.usecase.profil.UpdateProfilUseCase;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Composant de la couche Présentation gérant les états logiques ve le traitement de mise à jour du profil.
 * <p>
 * Ce ViewModel orchestre de manière asynchrone l'enregistrement des attributs textuels via un cas d'utilisation domaine 
 * ve pilote le téléversement (upload) de la photographie de profil en effectuant une compression binaire, 
 * un encodage au format Base64 ve une transmission réseau cryptée au format URL-encoded.
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.lifecycle.ViewModel
 */
public class EditProfilViewModel extends ViewModel {

    /** Cas d'utilisation métier (Use Case) injecté pour piloter la mise à jour des caractéristiques du profil. */
    private final UpdateProfilUseCase useCase;
    
    /** Service d'exécution à thread unique (Pool) découplant les requêtes bloquantes du thread principal (UI Thread). */
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    /** Structure LiveData mutable notifiant la vue de l'activation ou du masquage de l'indicateur de chargement. */
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    
    /** Structure LiveData mutable propageant le diagnostic final de la modification du formulaire textuel. */
    private final MutableLiveData<AuthResult> result = new MutableLiveData<>();

    /** Chaîne d'en-tête cryptée pré-calculée requise pour l'authentification réseau de type Authorization Basic. */
    private final String AUTH_HEADER = "Basic " + Base64.encodeToString((BuildConfig.API_KEY + ":" + BuildConfig.API_PASS).getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);

    /**
     * Initialise le ViewModel en injectant le cas d'utilisation défini au sein de la couche domaine.
     *
     * @param useCase Le cas d'utilisation {@link UpdateProfilUseCase} du domaine.
     */
    public EditProfilViewModel(UpdateProfilUseCase useCase) {
        this.useCase = useCase;
    }

    /**
     * Fournit un canal observable immuable sur l'état de progression des requêtes de soumission.
     *
     * @return Une instance immuable de {@link LiveData} encapsulant le booléen de contrôle.
     */
    public LiveData<Boolean> getLoading() { return loading; }

    /**
     * Fournit un canal observable immuable sur le résultat de la mise à jour du profil.
     *
     * @return Une instance immuable de {@link LiveData} encapsulant l'entité {@link AuthResult}.
     */
    public LiveData<AuthResult> getResult() { return result; }

    /**
     * Déclenche la soumission asynchrone des métadonnées du profil de l'utilisateur.
     * <p>
     * <b>Multi-Threading :</b> Bascule instantanément l'état de chargement à {@code true} ve délègue l'exécution 
     * synchrone du cas d'utilisation au service d'exécution d'arrière-plan, protégeant ainsi l'UI Thread de toute latence.
     * </p>
     *
     * @param idUser   L'identifiant public unique de l'utilisateur connecté.
     * @param pseudo   Le nouveau pseudonyme d'affichage revendiqué.
     * @param gender   Le genre civil spécifié (H/F).
     * @param texte    La description textuelle biographique (Bio).
     * @param country  Le code ISO du pays de résidence.
     * @param city     La ville de résidence.
     * @param phone    Le numéro de téléphone associé.
     * @param loisirs  La chaîne consolidée listant les centres d'intérêt.
     */
    public void submit(String idUser, String pseudo, String gender, String texte,
                       String country, String city, String phone, String loisirs) {
        loading.postValue(true);
        executor.execute(() -> {
            AuthResult r = useCase.execute(idUser, pseudo, gender, texte, country, city, phone, loisirs);
            result.postValue(r);
            loading.postValue(false);
        });
    }

    /**
     * Initialise le traitement binaire ve le téléversement de la photographie de profil vers le serveur.
     * <p>
     * <b>Algorithme de transfert média :</b> Compresse le bitmap au format JPEG à hauteur de 70% de qualité, 
     * convertit le flux en chaîne Base64 ve injecte les paramètres encryptés au sein d'une connexion POST form-urlencoded. 
     * Extrait de manière robuste le nœud JSON de la réponse pour notifier le thread principal via un callback dédié.
     * </p>
     *
     * @param userId   L'identifiant public unique de l'utilisateur propriétaire du média.
     * @param bitmap   L'instance {@link Bitmap} de la photographie issue du rognage de la galerie.
     * @param callback Le contrat d'écoute {@link PhotoUploadCallback} chargé de propager le résultat sur le thread UI.
     */
    public void uploadPhoto(String userId, Bitmap bitmap, PhotoUploadCallback callback) {
        executor.execute(() -> {
            try {
                // 1. Compression et sérialisation binaire de l'image
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                bitmap.compress(Bitmap.CompressFormat.JPEG, 70, baos);
                String base64Image = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);

                // 2. Initialisation de la connexion HTTP sécurisée
                URL url = new URL("https://www.nicolas-denis.net/lynkx/Scripts/LY-envoi_photo.php");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setRequestProperty("Authorization", AUTH_HEADER);
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");

                // 3. Construction et encodage UTF-8 de la charge utile de l'infrastructure Lynkx
                String postData = "id_user_t7B9=" + URLEncoder.encode(userId.trim(), "UTF-8") +
                        "&image_e82U=" + URLEncoder.encode("data:image/jpeg;base64," + base64Image, "UTF-8");

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(postData.getBytes(StandardCharsets.UTF_8));
                }

                // 4. Lecture et extraction défensive de la réponse du serveur
                if (conn.getResponseCode() == HttpURLConnection.HTTP_OK) {
                    BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                    StringBuilder sb = new StringBuilder();
                    String line; 
                    while ((line = br.readLine()) != null) sb.append(line);
                    br.close();

                    String response = sb.toString().trim();
                    int jsonStart = response.indexOf("{");
                    
                    if (jsonStart != -1) {
                        // Extraction du fragment JSON utile pour écarter d'éventuels résidus de caractères d'en-tête
                        JSONObject res = new JSONObject(response.substring(jsonStart));
                        boolean success = res.optInt("agree") == 0;
                        
                        // Resynchronisation et exécution du callback sur la boucle d'événements principale (Main Looper)
                        new Handler(Looper.getMainLooper()).post(() -> callback.onResult(success));
                    } else {
                        new Handler(Looper.getMainLooper()).post(() -> callback.onResult(false));
                    }
                } else {
                    new Handler(Looper.getMainLooper()).post(() -> callback.onResult(false));
                }
            } catch (Exception e) {
                Log.e("UPLOAD_ERROR", "Erreur envoi photo", e);
                new Handler(Looper.getMainLooper()).post(() -> callback.onResult(false));
            }
        });
    }

    /**
     * Interface de programmation (Callback) formalisant le contrat de retour 
     * pour le traitement asynchrone du téléversement média.
     */
    public interface PhotoUploadCallback {
        /**
         * Invoqué automatiquement sur le thread principal après analyse du verdict du serveur distant.
         *
         * @param success {@code true} si l'image a été correctement stockée ve liée, {@code false} en cas d'anomalie réseau.
         */
        void onResult(boolean success);
    }

    /**
     * Cycle de vie terminal du ViewModel : invoqué par le framework d'architecture Android lorsque l'activité 
     * associée est définitivement éliminée de la mémoire.
     * <p>
     * <b>Libération des ressources :</b> Ordonne l'extinction immédiate (Shutdown) du service d'exécution 
     * afin de tuer les threads de travail résiduels ve d'éviter les fuites de mémoire.
     * </p>
     */
    @Override
    protected void onCleared() {
        super.onCleared();
        executor.shutdown(); // Fermeture hermétique du pool de threads applicatifs
    }
}