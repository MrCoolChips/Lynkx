package com.lynkx.matchme.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Gestionnaire de persistance locale pour le suivi des demandes de contact envoyées.
 * Cette classe s'appuie sur {@link SharedPreferences} et orchestre la sérialisation
 * d'objets complexes en chaînes JSON afin de mémoriser l'historique des invitations émises.
 * <p>
 * Les flux de données sont cloisonnés par identifiant d'utilisateur connecté pour garantir
 * l'étanchéité des données en contexte multi-compte.
 * </p>
 *
 * @author LYNKX Development Team
 */
public class SentRequestStore {

    private static final String PREFS_NAME = "sent_requests_prefs";

    private static SentRequestStore instance;
    private final SharedPreferences prefs;

    /**
     * Constructeur privé initialisant l'accès au stockage persistant Android.
     * Reçoit le contexte global pour s'immuniser contre les fuites de mémoire d'activité.
     *
     * @param ctx Le contexte Android sous-jacent.
     */
    private SentRequestStore(Context ctx) {
        prefs = ctx.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Fournit l'accès à l'instance unique du magasin (Pattern Singleton).
     * Note : Bien que non synchronisée, cette méthode garantit l'accès centralisé sur le thread principal.
     *
     * @param ctx Le contexte Android requis pour l'initialisation.
     * @return L'instance unique de {@link SentRequestStore}.
     */
    public static SentRequestStore getInstance(Context ctx) {
        if (instance == null) instance = new SentRequestStore(ctx);
        return instance;
    }

    /**
     * Génère une clé technique d'indexation SharedPreferences propre à l'utilisateur courant.
     * Attribue la valeur de repli {@code "anon"} si aucun identifiant n'est actif.
     *
     * @param userId Identifiant unique de l'utilisateur authentifié.
     * @return La chaîne représentant la clé de stockage.
     */
    private String key(String userId) {
        return "sent_list_" + (userId != null ? userId : "anon");
    }

    /**
     * Enregistre localement une nouvelle demande de contact émise.
     * Cette méthode applique un algorithme anti-doublon et insère la nouvelle entrée 
     * à l'index {@code 0} pour maintenir un ordre chronologique inverse (la plus récente en premier).
     *
     * @param userId   Identifiant de l'utilisateur émetteur.
     * @param targetId Identifiant unique du destinataire ciblé.
     * @param pseudo   Pseudonyme du destinataire à afficher dans l'interface.
     * @param message  Message d'introduction facultatif accompagnant l'invitation.
     */
    public void add(String userId, String targetId, String pseudo, String message) {
        List<SentRequest> list = getAll(userId);
        for (SentRequest r : list) {
            if (r.targetId.equals(targetId)) return; // Protection contre la duplication
        }
        list.add(0, new SentRequest(targetId, pseudo, message));
        save(userId, list);
    }

    /**
     * Supprime une demande de l'historique local (par exemple, si elle est acceptée ou annulée).
     *
     * @param userId   Identifiant de l'utilisateur émetteur.
     * @param targetId Identifiant unique du destinataire à révoquer.
     */
    public void remove(String userId, String targetId) {
        List<SentRequest> list = getAll(userId);
        list.removeIf(r -> r.targetId.equals(targetId));
        save(userId, list);
    }

    /**
     * Extrait et désérialise la liste complète des demandes envoyées par un utilisateur donné.
     *
     * @param userId Identifiant unique de l'utilisateur concerné.
     * @return Une {@link List} d'instances de {@link SentRequest} ; retourne une liste vide en cas d'erreur ou d'absence de données.
     */
    public List<SentRequest> getAll(String userId) {
        List<SentRequest> result = new ArrayList<>();
        try {
            String raw = prefs.getString(key(userId), "[]");
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                result.add(new SentRequest(
                        o.getString("targetId"),
                        o.getString("pseudo"),
                        o.getString("message")));
            }
        } catch (Exception ignored) {}
        return result;
    }

    /**
     * Sérialise la liste des demandes de contact en tableau JSON et applique les modifications de manière asynchrone.
     *
     * @param userId Identifiant unique de l'utilisateur concerné.
     * @param list   La liste d'objets {@link SentRequest} à persister.
     */
    private void save(String userId, List<SentRequest> list) {
        try {
            JSONArray arr = new JSONArray();
            for (SentRequest r : list) {
                JSONObject o = new JSONObject();
                o.put("targetId", r.targetId);
                o.put("pseudo",   r.pseudo);
                o.put("message",  r.message);
                arr.put(o);
            }
            prefs.edit().putString(key(userId), arr.toString()).apply();
        } catch (Exception ignored) {}
    }

    /**
     * Structure de données encapsulant les détails atomiques d'une invitation émise.
     */
    public static class SentRequest {
        /**
         * Identifiant unique de la cible (destinataire).
         */
        public final String targetId;

        /**
         * Pseudonyme d'affichage de la cible.
         */
        public final String pseudo;

        /**
         * Corps du message d'accompagnement envoyé.
         */
        public final String message;

        /**
         * Constructeur de package pour instancier une structure de données de demande.
         */
        SentRequest(String targetId, String pseudo, String message) {
            this.targetId = targetId;
            this.pseudo   = pseudo;
            this.message  = message;
        }
    }
}