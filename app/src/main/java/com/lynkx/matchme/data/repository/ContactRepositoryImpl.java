package com.lynkx.matchme.data.repository;

import android.util.Log;

import com.lynkx.matchme.data.remote.ContactApi;
import com.lynkx.matchme.domain.model.AuthResult;
import com.lynkx.matchme.domain.repository.ContactRepository;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Implémentation concrète du référentiel des interactions sociales basée sur le pattern <b>Repository</b>.
 * Cette classe centralise le traitement des flux d'échange, de messagerie, de blocage et de récupération 
 * des listes de contacts en convertissant les payloads JSON de bas niveau en structures exploitables par le domaine.
 * <p>
 * Elle intègre des algorithmes de sécurité avancés pour intercepter les réponses HTML invalides et 
 * prend en charge de manière polymorphe les variations structurelles des réponses du serveur.
 * </p>
 *
 * @author LYNKX Development Team
 */
public class ContactRepositoryImpl implements ContactRepository {

    /** Identifiant de traçabilité pour les journaux d'exécution Android (Logcat). */
    private static final String TAG = "ContactRepo";

    /**
     * Traite un échange générique (message ou décision d'invitation) et interprète le code d'état serveur.
     *
     * @param idUser        Identifiant unique de l'utilisateur émetteur.
     * @param idContacte    Identifiant numérique de l'interlocuteur ciblé.
     * @param message       Le contenu textuel du message associé.
     * @param accordContact Indicateur d'approbation (0 pour acceptation/envoi, 1 pour refus).
     * @return Un objet {@link AuthResult} qualifiant sémantiquement le succès ou la nature précise de l'échec métier.
     */
    @Override
    public AuthResult handleExchange(String idUser, int idContacte, String message, int accordContact) {
        try {
            String json = ContactApi.handleExchange(idUser, idContacte, message, accordContact);
            Log.d(TAG, "handleExchange raw: " + json);

            if (json == null || json.trim().isEmpty()) {
                return AuthResult.fail("Réponse serveur vide");
            }
            if (json.trim().startsWith("<")) {
                Log.w(TAG, "handleExchange: réponse HTML reçue");
                return AuthResult.fail("Erreur serveur (réponse HTML)");
            }

            JSONObject res = new JSONObject(json);
            int agree = res.optInt("agree", 3);

            switch (agree) {
                case 0: return AuthResult.ok(idUser);
                case 1: return AuthResult.fail("Action non active");
                case 2: return AuthResult.fail("Vous êtes bloqué par cet utilisateur.");
                case 4: return AuthResult.fail("Votre compte a été désactivé.");
                default: return AuthResult.fail("Erreur serveur (code " + agree + ")");
            }

        } catch (Exception e) {
            e.printStackTrace();
            return AuthResult.fail("Erreur de connexion : " + e.getMessage());
        }
    }

    /**
     * Permet de répondre formellement à une demande de contact entrante.
     *
     * @param idUser     Identifiant unique de l'utilisateur répondeur.
     * @param idContacte Identifiant numérique du demandeur.
     * @param accept     {@code true} pour accepter l'invitation, {@code false} pour la rejeter.
     * @return Le résultat de l'opération sous forme d'{@link AuthResult}.
     */
    @Override
    public AuthResult respondToRequest(String idUser, int idContacte, boolean accept) {
        int accordValue = accept ? 0 : 1;
        return handleExchange(idUser, idContacte, "", accordValue);
    }

    /**
     * Expédie un message textuel à un contact et capture l'éventuelle réponse ou l'état de synchronisation.
     *
     * @param idUser     Identifiant unique de l'utilisateur émetteur.
     * @param idContacte Identifiant numérique du destinataire.
     * @param message    Le corps du message.
     * @return Un {@link AuthResult} enrichi du dernier texte reçu en cas de succès.
     */
    @Override
    public AuthResult sendMessage(String idUser, int idContacte, String message) {
        try {
            String json = ContactApi.handleExchange(idUser, idContacte, message, 0);
            Log.d(TAG, "sendMessage raw: " + json);

            if (json == null || json.trim().isEmpty()) {
                return AuthResult.fail("Réponse serveur vide");
            }
            if (json.trim().startsWith("<")) {
                Log.w(TAG, "sendMessage: réponse HTML reçue");
                return AuthResult.fail("Erreur serveur (réponse HTML)");
            }

            JSONObject res = new JSONObject(json);
            int agree = res.optInt("agree", 3);

            String texteContacte = res.optString("texte_contacte", "");

            switch (agree) {
                case 0:
                    return AuthResult.okSend(idUser, texteContacte);
                case 3:
                    Log.d(TAG, "sendMessage: agree=3 (doublon/rate-limit), texte_contacte=" + texteContacte);
                    return AuthResult.okSend(idUser, texteContacte);
                case 1: return AuthResult.fail("Action non active");
                case 2: return AuthResult.fail("Vous êtes bloqué par cet utilisateur.");
                case 4: return AuthResult.fail("Votre compte a été désactivé.");
                default: return AuthResult.fail("Erreur serveur (code " + agree + ")");
            }
        } catch (Exception e) {
            e.printStackTrace();
            return AuthResult.fail("Erreur de connexion : " + e.getMessage());
        }
    }

    /**
     * Transmet une requête de bannissement/blocage local visant un utilisateur spécifique.
     *
     * @param idUser     L'identifiant de l'utilisateur ordonnant le blocage.
     * @param idContacte L'identifiant du contact à restreindre.
     * @return Un {@link AuthResult} validant la prise en compte du blocage.
     */
    @Override
    public AuthResult blockContact(String idUser, int idContacte) {
        try {
            String json = ContactApi.blockContact(idUser, idContacte);
            Log.d(TAG, "blockContact raw: " + json);
            if (json == null || json.trim().isEmpty()) return AuthResult.fail("Réponse serveur vide");
            if (json.trim().startsWith("<")) return AuthResult.fail("Erreur serveur (réponse HTML)");
            JSONObject res = new JSONObject(json);
            int agree = res.optInt("agree", 3);
            return agree == 0 ? AuthResult.ok(idUser) : AuthResult.fail("Erreur (code " + agree + ")");
        } catch (Exception e) {
            e.printStackTrace();
            return AuthResult.fail("Erreur de connexion : " + e.getMessage());
        }
    }

    /**
     * Récupère, analyse et valide de façon tolérante la liste des demandes de contact en attente.
     * <p>
     * <b>Analyse polymorphe :</b> Le décodeur accepte les flux JSON se présentant soit directement 
     * sous forme de tableau racine, soit encapsulés dans un objet contenant les nœuds alternatifs 
     * {@code contacts}, {@code demandes} ou {@code liste}, garantissant la stabilité du parsing.
     * </p>
     *
     * @param idUser L'identifiant unique de l'utilisateur destinataire.
     * @return Une {@link List} d'objets {@link JSONObject} qualifiés et validés syntaxiquement.
     */
    @Override
    public List<JSONObject> getContactRequests(String idUser) {
        List<JSONObject> result = new ArrayList<>();
        try {
            String json = ContactApi.getContactRequests(idUser);
            Log.d(TAG, "getContactRequests raw: " + json);
            if (json == null || json.trim().isEmpty()) return result;

            String trimmed = json.trim();

            if (trimmed.startsWith("<")) {
                Log.w(TAG, "getContactRequests: réponse HTML reçue");
                return result;
            }

            if (trimmed.startsWith("[")) {
                JSONArray array = new JSONArray(trimmed);
                for (int i = 0; i < array.length(); i++) {
                    JSONObject obj = array.getJSONObject(i);
                    if (isValidRequest(obj)) result.add(obj);
                }
                return result;
            }

            JSONObject res = new JSONObject(trimmed);
            int agree = res.optInt("agree", 1);
            if (agree != 0) return result;

            JSONArray array = res.optJSONArray("contacts");
            if (array == null) array = res.optJSONArray("demandes");
            if (array == null) array = res.optJSONArray("liste");
            if (array == null) return result;

            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                if (isValidRequest(obj)) result.add(obj);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return result;
    }

    /**
     * Filtre et valide la présence des attributs atomiques indispensables d'une requête de contact.
     *
     * @param obj Le nœud JSON à inspecter.
     * @return {@code true} si les contraintes structurelles minimales sont satisfaites, {@code false} sinon.
     */
    private boolean isValidRequest(JSONObject obj) {
        if (obj == null) return false;
        int    idDemandeur = obj.optInt("id_demandeur", 0);
        String pseudo      = obj.optString("pseudo", "").trim();
        String idContact   = obj.optString("id_contact", "").trim();
        return idDemandeur > 0 && !pseudo.isEmpty() && !idContact.isEmpty();
    }

    /**
     * Récupère et extrait la liste ordonnée des relations de contact confirmées de l'utilisateur.
     * Applique la même stratégie de désérialisation polymorphe que pour les requêtes entrantes.
     *
     * @param idUser L'identifiant unique de l'utilisateur demandeur.
     * @return Une {@link List} imbriquant les instances de profils {@link JSONObject} connectés.
     */
    @Override
    public List<JSONObject> getContactList(String idUser) {
        List<JSONObject> result = new ArrayList<>();
        try {
            String json = ContactApi.getContactList(idUser);
            Log.d(TAG, "getContactList raw: " + json);
            if (json == null || json.trim().isEmpty()) return result;

            String trimmed = json.trim();

            if (trimmed.startsWith("<")) {
                Log.w(TAG, "getContactList: réponse HTML reçue");
                return result;
            }

            if (trimmed.startsWith("[")) {
                JSONArray array = new JSONArray(trimmed);
                for (int i = 0; i < array.length(); i++) {
                    result.add(array.getJSONObject(i));
                }
                return result;
            }

            JSONObject res = new JSONObject(trimmed);
            int agree = res.optInt("agree", 1);
            if (agree != 0) return result;

            JSONArray array = res.optJSONArray("contacts");
            if (array == null) array = res.optJSONArray("liste");
            if (array == null) return result;

            for (int i = 0; i < array.length(); i++) {
                result.add(array.getJSONObject(i));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return result;
    }
}