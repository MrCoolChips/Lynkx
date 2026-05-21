package com.lynkx.matchme.presentation.contact.liste;

import android.app.Application;
import android.util.Base64;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.lynkx.matchme.BuildConfig;
import com.lynkx.matchme.data.local.BlockedContactsManager;
import com.lynkx.matchme.domain.model.ContactBloque;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.HashMap;
import java.util.Map;

/**
 * ViewModel pilotant la logique métier de la liste de contacts principale.
 * <p>
 * <b>Architecture :</b> Communique avec l'API LYNKX via des requêtes {@link JsonObjectRequest}.
 * Cette classe expose trois flux de données observables :
 * <ul>
 * <li>{@link #contactsResponse} : Pour l'affichage de la liste.</li>
 * <li>{@link #deleteSuccess} : Pour notifier l'état des demandes de suppression.</li>
 * <li>{@link #blockSuccess} : Pour notifier l'état des demandes de blocage.</li>
 * </ul>
 * </p>
 * <p>
 * <b>Gestion du blocage :</b> En l'absence de script API retournant la liste des contacts
 * bloqués, le blocage est persisté localement via {@link BlockedContactsManager}
 * en complément de l'appel serveur {@code LY-echanges.php}.
 * </p>
 *
 * @author LYNKX Development Team
 */
public class ContactsViewModel extends AndroidViewModel {
    /** File d'attente Volley pour les requêtes asynchrones */
    private final RequestQueue requestQueue;
    /** Gestionnaire de persistance locale de la liste noire */
    private final BlockedContactsManager blockedContactsManager;
    /** Point d'accès pour la récupération de la liste */
    private final String URL_LISTE = "http://www.nicolas-denis.net/lynkx/Scripts/LY-rech_liste_contacts.php";
    /** Point d'accès pour les interactions de relation*/
    private final String URL_ECHANGES = "http://www.nicolas-denis.net/lynkx/Scripts/LY-echanges.php";
    /** Observable contenant la réponse brute du serveur pour la liste de contacts */
    public MutableLiveData<JSONObject> contactsResponse = new MutableLiveData<>();
    /** Observable d'état permettant de confirmer la réussite d'une suppression */
    public MutableLiveData<Boolean> deleteSuccess = new MutableLiveData<>();
    /** Observable d'état permettant de confirmer la réussite d'un blocage */
    public MutableLiveData<Boolean> blockSuccess = new MutableLiveData<>();
    /**
     * @param application Contexte requis pour initialiser la file Volley et le stockage local.
     */
    public ContactsViewModel(@NonNull Application application) {
        super(application);
        requestQueue = Volley.newRequestQueue(application);
        blockedContactsManager = new BlockedContactsManager(application);
    }

    /**
     * Déclenche le chargement des contacts associés à l'utilisateur.
     * <p>
     * <b>Payload :</b> Envoie un objet JSON contenant {@code id_user_b62W}.
     * En cas de succès, met à jour {@link #contactsResponse}.
     * </p>
     *
     * @param idUser Identifiant technique de l'utilisateur connecté.
     */
    public void loadContacts(String idUser) {
        try {
            JSONObject jsonBody = new JSONObject();
            jsonBody.put("id_user_b62W", idUser);

            JsonObjectRequest request = new JsonObjectRequest(
                    Request.Method.POST, URL_LISTE, jsonBody,
                    response -> contactsResponse.postValue(response),
                    error -> contactsResponse.postValue(null)) {
                @Override
                public Map<String, String> getHeaders() {
                    return getHeadersAuth();
                }
            };
            requestQueue.add(request);
        } catch (JSONException e) {
            Log.e("API_CONTACTS", "Erreur JSON loadContacts : " + e.getMessage());
            contactsResponse.postValue(null);
        }
    }

    /**
     * Envoie une requête de retrait de contact.
     * <p>
     * <b>Logique métier :</b> Selon le script {@code LY-echanges.php}, le paramètre
     * {@code supprimeContact_n9J9} réglé sur <b>0</b> déclenche la suppression.
     * </p>
     *
     * @param myId      Identifiant de l'utilisateur demandeur.
     * @param contactId Identifiant du contact à retirer.
     */
    public void deleteContact(String myId, String contactId) {
        try {
            JSONObject jsonBody = new JSONObject();
            jsonBody.put("id_user_b5X6", myId);
            jsonBody.put("id_contacte_5Jv3", contactId);
            jsonBody.put("supprimeContact_n9J9", 0); // Action : Suppression

            JsonObjectRequest request = new JsonObjectRequest(
                    Request.Method.POST, URL_ECHANGES, jsonBody,
                    response -> {
                        // Validation du succès métier via la clé 'agree' (0 = OK)
                        if (response.optInt("agree") == 0) {
                            deleteSuccess.postValue(true);
                        } else {
                            deleteSuccess.postValue(false);
                        }
                    },
                    error -> deleteSuccess.postValue(false)) {
                @Override
                public Map<String, String> getHeaders() {
                    return getHeadersAuth();
                }
            };
            requestQueue.add(request);
        } catch (JSONException e) {
            Log.e("API_CONTACTS", "Erreur JSON deleteContact : " + e.getMessage());
            deleteSuccess.postValue(false);
        }
    }

    /**
     * Envoie une requête de blocage de contact et persiste l'entrée localement.
     * <p>
     * <b>Logique métier :</b> Selon le script {@code LY-echanges.php}, le paramètre
     * {@code blocage_69Dv} réglé sur <b>0</b> déclenche le blocage côté serveur.
     * En complément, le contact est ajouté à la liste noire locale via
     * {@link BlockedContactsManager#addBlockedContact(String, ContactBloque)}
     * afin de pallier l'absence de script API de récupération des bloqués.
     * </p>
     *
     * @param myId      Identifiant de l'utilisateur demandeur.
     * @param contactId Identifiant du contact à bloquer.
     * @param pseudo    Pseudo du contact, nécessaire pour la persistance locale.
     */
    public void blockContact(String myId, String contactId, String pseudo) {
        try {
            JSONObject jsonBody = new JSONObject();
            jsonBody.put("id_user_b5X6", myId);
            jsonBody.put("id_contacte_5Jv3", contactId);
            jsonBody.put("blocage_69Dv", 0); // Action : Blocage

            JsonObjectRequest request = new JsonObjectRequest(
                    Request.Method.POST, URL_ECHANGES, jsonBody,
                    response -> {
                        if (response.optInt("agree") == 0) {
                            // Persistance locale du blocage pour récupération ultérieure
                            blockedContactsManager.addBlockedContact(
                                    myId,
                                    new ContactBloque(contactId, pseudo, "")
                            );
                            blockSuccess.postValue(true);
                        } else {
                            blockSuccess.postValue(false);
                        }
                    },
                    error -> blockSuccess.postValue(false)) {
                @Override
                public Map<String, String> getHeaders() {
                    return getHeadersAuth();
                }
            };
            requestQueue.add(request);
        } catch (JSONException e) {
            Log.e("API_CONTACTS", "Erreur JSON blockContact : " + e.getMessage());
            blockSuccess.postValue(false);
        }
    }

    /**
     * Génère les en-têtes requis pour l'authentification et le format de données.
     * <p>Inclut l'Authorization Basic et le Content-Type application/json.</p>
     *
     * @return Map contenant les headers HTTP.
     */
    private Map<String, String> getHeadersAuth() {
        Map<String, String> headers = new HashMap<>();
        // Encodage Base64 des identifiants API (Login:Pass)
        String auth = "Basic " + Base64.encodeToString(
                (BuildConfig.API_KEY + ":" + BuildConfig.API_PASS).getBytes(), Base64.NO_WRAP);
        headers.put("Authorization", auth);
        headers.put("Content-Type", "application/json");
        return headers;
    }
}
