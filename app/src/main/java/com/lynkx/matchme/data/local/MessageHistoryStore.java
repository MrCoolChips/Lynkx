package com.lynkx.matchme.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import com.lynkx.matchme.domain.model.Message;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Gestionnaire de stockage local pour l'historique des messages de l'application Lynkx.
 * Implémente le pattern <b>Singleton</b> pour centraliser les accès et utilise {@link SharedPreferences}
 * combiné avec une sérialisation JSON pour persister les données de manière asynchrone.
 * Contient un système de cache en mémoire pour optimiser les performances de lecture.
 *
 * @author LYNKX Development Team
 */
public class MessageHistoryStore {

    private static final String PREFS_NAME          = "lynkx_msg_history";
    private static final String KEY_PREFIX          = "hist_";
    private static final String SUPP_PREFIX         = "supp_";
    private static final String CONV_CLEAR_PREFIX   = "conv_cleared_";
    private static final String LOCAL_CLEAR_PREFIX  = "local_cleared_";
    
    /**
     * Limite maximale de messages conservés en mémoire locale par contact pour éviter la saturation du stockage.
     */
    private static final int    MAX_MSG_PER_CONTACT = 200;

    private static MessageHistoryStore instance;
    private SharedPreferences prefs;
    private String currentUserId = "";
    
    /**
     * Cache temporaire en mémoire associant l'identifiant d'un contact à sa liste de messages.
     */
    private final Map<Integer, List<Message>> cache = new HashMap<>();

    /**
     * Constructeur privé pour empêcher l'instanciation directe de la classe extérieure (Pattern Singleton).
     */
    private MessageHistoryStore() {}

    /**
     * Retourne l'instance unique du gestionnaire d'historique.
     * Initialise ou met à jour les préférences de l'utilisateur de manière synchronisée.
     *
     * @param context Le contexte Android utilisé pour accéder aux SharedPreferences.
     * @return L'instance unique de {@link MessageHistoryStore}.
     */
    public static synchronized MessageHistoryStore getInstance(Context context) {
        if (instance == null) instance = new MessageHistoryStore();
        instance.initPrefs(context.getApplicationContext());
        return instance;
    }

    /**
     * Initialise le fichier d'historique local et vérifie la cohérence de la session utilisateur.
     * Si l'utilisateur connecté change, le cache en mémoire est automatiquement vidé.
     *
     * @param appContext Le contexte de l'application globale.
     */
    private void initPrefs(Context appContext) {
        if (prefs == null) {
            prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        }

        String newId = new SessionManager(appContext).getIdUser();
        if (newId == null) newId = "";

        if (!newId.equals(currentUserId)) {
            cache.clear();
            currentUserId = newId;
        }
    }

    /**
     * Génère la clé unique de stockage pour l'historique des messages avec un contact donné.
     *
     * @param contactId Identifiant unique du contact.
     * @return Une chaîne représentant la clé dans les SharedPreferences.
     */
    private String getKey(int contactId) {
        return KEY_PREFIX + currentUserId + "_" + contactId;
    }

    private String getSuppKey(int contactId) {
        return SUPP_PREFIX + currentUserId + "_" + contactId;
    }

    private String getConvClearKey(int contactId) {
        return CONV_CLEAR_PREFIX + currentUserId + "_" + contactId;
    }

    private String getLocalClearKey(int contactId) {
        return LOCAL_CLEAR_PREFIX + currentUserId + "_" + contactId;
    }

    /**
     * Marque une conversation comme ayant été effacée localement par l'utilisateur.
     *
     * @param contactId Identifiant unique du contact concerné.
     */
    public void markLocallyCleared(int contactId) {
        if (prefs == null) return;
        prefs.edit().putBoolean(getLocalClearKey(contactId), true).apply();
    }

    /**
     * Vérifie si la conversation a été effacée localement.
     *
     * @param contactId Identifiant unique du contact concerné.
     * @return {@code true} si la conversation a été supprimée localement, {@code false} sinon.
     */
    public boolean isLocallyCleared(int contactId) {
        if (prefs == null) return false;
        return prefs.getBoolean(getLocalClearKey(contactId), false);
    }

    /**
     * Récupère la liste complète des messages échangés avec un contact spécifique.
     * Charge les données depuis le stockage persistant si elles ne sont pas présentes dans le cache.
     *
     * @param contactId Identifiant unique du destinataire/expéditeur.
     * @return Une nouvelle liste contenant les objets {@link Message}.
     */
    public List<Message> getMessages(int contactId) {
        if (!cache.containsKey(contactId)) {
            cache.put(contactId, loadFromPrefs(contactId));
        }
        return new ArrayList<>(cache.get(contactId));
    }

    /**
     * Ajoute un nouveau message à l'historique d'une conversation.
     * Cette méthode applique un algorithme anti-duplication pour les messages entrants,
     * réinitialise les indicateurs de suppression et maintient la taille de l'historique sous le seuil maximal.
     *
     * @param contactId Identifiant du contact associé à la conversation.
     * @param message   L'objet {@link Message} à insérer.
     * @return {@code true} si le message a été ajouté avec succès, {@code false} s'il s'agit d'un doublon détecté.
     */
    public boolean addMessage(int contactId, Message message) {
        if (!cache.containsKey(contactId)) {
            cache.put(contactId, loadFromPrefs(contactId));
        }
        List<Message> list = cache.get(contactId);

        if (!message.isEnvoyerParMoi()) {
            for (int i = list.size() - 1; i >= 0; i--) {
                if (!list.get(i).isEnvoyerParMoi()
                        && list.get(i).getContenu().equals(message.getContenu())) {
                    return false;
                }
            }

            if (prefs != null) {
                prefs.edit()
                        .remove(getSuppKey(contactId))
                        .remove(getConvClearKey(contactId))
                        .remove(getLocalClearKey(contactId))
                        .apply();
            }
        } else {
            if (prefs != null) {
                prefs.edit()
                        .remove(getConvClearKey(contactId))
                        .remove(getLocalClearKey(contactId))
                        .apply();
            }
        }

        list.add(message);

        while (list.size() > MAX_MSG_PER_CONTACT) {
            list.remove(0);
        }

        saveToPrefs(contactId, list);
        return true;
    }

    /**
     * Supprime un message spécifique de la file d'attente locale d'un contact à partir de son identifiant.
     *
     * @param contactId Identifiant du contact associé.
     * @param messageId Identifiant unique du message à supprimer.
     * @return {@code true} si le message a été trouvé et retiré, {@code false} sinon.
     */
    public boolean removeMessage(int contactId, String messageId) {
        if (!cache.containsKey(contactId)) {
            cache.put(contactId, loadFromPrefs(contactId));
        }
        List<Message> list = cache.get(contactId);
        boolean removed = list.removeIf(m -> m.getId().equals(messageId));
        if (removed) saveToPrefs(contactId, list);
        return removed;
    }

    /**
     * Vide complètement le cache mémoire et les données persistantes liées à un contact.
     *
     * @param contactId Identifiant du contact.
     */
    public void clear(int contactId) {
        cache.remove(contactId);
        if (prefs != null) {
            prefs.edit().remove(getKey(contactId)).apply();
        }
    }

    /**
     * Enregistre une directive de suppression de message provenant du serveur pour synchronisation.
     *
     * @param contactId Identifiant du contact.
     * @param serverMsg Le contenu ou jeton du message serveur à supprimer.
     */
    public void suppressServerMessage(int contactId, String serverMsg) {
        if (prefs == null || serverMsg == null || serverMsg.trim().isEmpty()) return;
        prefs.edit()
                .putString(getSuppKey(contactId), serverMsg.trim())
                .remove(getLocalClearKey(contactId))
                .apply();
    }

    /**
     * Récupère le dernier message système ou de synchronisation serveur marqué pour suppression.
     *
     * @param contactId Identifiant du contact.
     * @return Le message de suppression ou {@code null} si aucun n'existe.
     */
    public String getSuppressedMessage(int contactId) {
        if (prefs == null) return null;
        return prefs.getString(getSuppKey(contactId), null);
    }

    /**
     * Marque graphiquement ou logiquement la conversation globale comme nettoyée.
     *
     * @param contactId Identifiant du contact.
     */
    public void markClearedFromConversation(int contactId) {
        if (prefs == null) return;
        prefs.edit().putBoolean(getConvClearKey(contactId), true).apply();
    }

    /**
     * Vérifie si la conversation globale a été marquée comme nettoyée.
     *
     * @param contactId Identifiant du contact.
     * @return {@code true} si l'indicateur est actif, {@code false} sinon.
     */
    public boolean isClearedFromConversation(int contactId) {
        if (prefs == null) return false;
        return prefs.getBoolean(getConvClearKey(contactId), false);
    }

    /**
     * Désérialise l'historique des messages stocké au format JSON dans les préférences locales.
     * Gère automatiquement la migration si une ancienne clé (legacy) sans ID utilisateur est trouvée.
     *
     * @param contactId Identifiant du contact concerné.
     * @return Une liste d'objets {@link Message} restaurés.
     */
    private List<Message> loadFromPrefs(int contactId) {
        List<Message> list = new ArrayList<>();
        if (prefs == null) return list;

        String newKey    = getKey(contactId);
        String legacyKey = KEY_PREFIX + contactId;

        String json = prefs.getString(newKey, null);

        if (json == null) {
            json = prefs.getString(legacyKey, null);
            if (json != null) {
                prefs.edit()
                        .putString(newKey, json)
                        .remove(legacyKey)
                        .apply();
            }
        }

        if (json == null) return list;
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                list.add(new Message(
                        obj.optString("id",             ""),
                        obj.optString("contenu",        ""),
                        obj.optString("date",           ""),
                        obj.optBoolean("envoyerParMoi", false)
                ));
            }
        } catch (Exception ignored) {}
        return list;
    }

    /**
     * Sérialise la liste de messages en un tableau JSON et la sauvegarde de façon persistante.
     *
     * @param contactId Identifiant du contact associé.
     * @param list      La liste des instances de {@link Message} à sauvegarder.
     */
    private void saveToPrefs(int contactId, List<Message> list) {
        if (prefs == null) return;
        try {
            JSONArray arr = new JSONArray();
            for (Message m : list) {
                JSONObject obj = new JSONObject();
                obj.put("id",             m.getId());
                obj.put("contenu",        m.getContenu());
                obj.put("date",           m.getDate());
                obj.put("envoyerParMoi",  m.isEnvoyerParMoi());
                arr.put(obj);
            }
            prefs.edit()
                    .putString(getKey(contactId), arr.toString())
                    .apply();
        } catch (Exception ignored) {}
    }
}