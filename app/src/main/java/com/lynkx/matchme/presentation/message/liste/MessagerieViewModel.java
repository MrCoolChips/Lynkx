package com.lynkx.matchme.presentation.message.liste;

import android.app.Application;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.lynkx.matchme.data.local.MessageHistoryStore;
import com.lynkx.matchme.data.remote.ContactApi;
import com.lynkx.matchme.domain.model.Message;
import com.lynkx.matchme.domain.model.MessageDiscussion;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Composant de la couche Présentation orchestrant les états logiques et le traitement des données de la messagerie globale (Inbox).
 * <p>
 * Ce ViewModel pilote la récupération des listes de discussions auprès de la couche réseau externe, implémente 
 * un traitement de désérialisation polymorphe hautement tolérant aux variations de structures JSON, prend en charge 
 * la détection d'erreurs d'infrastructures (masques HTML) et orchestre les demandes de blocage de contacts.
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.lifecycle.AndroidViewModel
 */
public class MessagerieViewModel extends AndroidViewModel {

    public MessagerieViewModel(@NonNull Application application) {
        super(application);
    }

    /** Étiquette textuelle (Tag) standardisée exploitée pour la journalisation des opérations de la messagerie. */
    private static final String TAG = "MessagerieVM";

    /** Structure LiveData mutable encapsulant la liste des conversations triées, observable par la vue. */
    public MutableLiveData<List<MessageDiscussion>> discussionList = new MutableLiveData<>();
    
    /** Structure LiveData mutable diffusant les libellés textuels des anomalies techniques levées. */
    public MutableLiveData<String>                  errorMessage   = new MutableLiveData<>();
    
    /** Structure LiveData mutable notifiant le diagnostic de succès ou d'échec d'une action de blocage. */
    public MutableLiveData<Boolean>                 blockResult    = new MutableLiveData<>();

    /**
     * Déclenche l'extraction asynchrone du jeu de données des discussions rattachées à l'utilisateur.
     * <p>
     * <b>Mécanisme de résilience :</b> Déporte l'appel réseau POST sur un thread secondaire. Si le payload 
     * retourné est vide ou s'il s'agit d'un masque HTML (ex: Erreur 503 HTTP), le système intercepte l'anomalie 
     * et propage une collection vide pour éviter le crash de l'interface par rupture de contrat de parsing.
     * </p>
     *
     * @param idUser L'identifiant public unique de l'utilisateur dont on charge la boîte de réception.
     */
    public void loadDiscussions(String idUser) {
        new Thread(() -> {
            try {
                String json = ContactApi.getContactList(idUser);
                Log.d(TAG, "loadDiscussions raw: " + json);

                if (json == null || json.trim().isEmpty()) {
                    discussionList.postValue(new ArrayList<>());
                    return;
                }

                String trimmed = json.trim();
                // Interception défensive des réponses HTML générées par les pannes de passerelles
                if (trimmed.startsWith("<")) {
                    Log.w(TAG, "Réponse HTML reçue (503 Varnish)");
                    discussionList.postValue(new ArrayList<>());
                    return;
                }

                List<MessageDiscussion> list = parseResponse(trimmed);
                discussionList.postValue(list);

            } catch (Exception e) {
                Log.e(TAG, "loadDiscussions erreur: " + e.getMessage());
                discussionList.postValue(new ArrayList<>());
                errorMessage.postValue("Erreur : " + e.getMessage());
            }
        }).start();
    }

    /**
     * Amorce une directive asynchrone pour soumettre une demande de bannissement d'un interlocuteur.
     *
     * @param idUser     L'identifiant de l'utilisateur à l'origine du blocage.
     * @param idContacte L'identifiant numérique du contact visé par la restriction de relation.
     */
    public void blockContact(String idUser, int idContacte) {
        new Thread(() -> {
            try {
                String json = ContactApi.blockContact(idUser, idContacte);
                if (json == null || json.trim().isEmpty()) { blockResult.postValue(false); return; }
                if (json.trim().startsWith("<"))           { blockResult.postValue(false); return; }
                
                JSONObject res = new JSONObject(json);
                // Validation du succès basée sur la valeur d'accord technique retournée par l'infrastructure Lynkx
                blockResult.postValue(res.optInt("agree", 1) == 0);
            } catch (Exception e) {
                Log.e(TAG, "blockContact erreur: " + e.getMessage());
                blockResult.postValue(false);
            }
        }).start();
    }

    /**
     * Analyse et désérialise le flux textuel brut pour le convertir en une collection ordonnée d'entités métiers.
     * <p>
     * <b>Polymorphisme du modèle de données :</b> Cette méthode prend en charge l'évaluation structurelle bidirectionnelle. 
     * Si le flux débute par un crochet {@code "["}, il est traité comme un {@link JSONArray} natif. Dans le cas contraire, 
     * il est décapsulé comme un {@link JSONObject} racine, avec une résolution dynamique des clés alternatives 
     * {@code "contacts"} ou {@code "liste"}. Trie enfin les éléments par ordre chronologique décroissant.
     * </p>
     *
     * @param json Le flux de caractères brut au format JSON retourné par l'API réseau.
     * @return Une liste triée d'instances de type {@link MessageDiscussion}.
     * @throws Exception Si une anomalie fatale survient durant la phase de construction ou de tri des structures.
     */
    private List<MessageDiscussion> parseResponse(String json) throws Exception {
        List<MessageDiscussion> list = new ArrayList<>();

        if (json.startsWith("[")) {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                MessageDiscussion d = toDiscussion(array.getJSONObject(i));
                if (d != null) list.add(d);
            }
        } else {
            JSONObject root = new JSONObject(json);
            int agree;
            // Algorithme d'évaluation sécurisée et de conversion du type du marqueur d'accord technique
            try {
                agree = root.getInt("agree");
            } catch (Exception e) {
                try {
                    agree = Integer.parseInt(root.optString("agree", "1"));
                } catch (NumberFormatException e2) {
                    agree = 1; // Attribution d'une valeur d'échec par défaut en cas d'incohérence stricte
                }
            }
            if (agree != 0) return list;

            // Résolution dynamique des variations de nommage des conteneurs de listes distantes
            JSONArray array = root.optJSONArray("contacts");
            if (array == null) array = root.optJSONArray("liste");
            if (array == null) return list;

            for (int i = 0; i < array.length(); i++) {
                MessageDiscussion d = toDiscussion(array.getJSONObject(i));
                if (d != null) list.add(d);
            }
        }

        // Tri à bulle chronologique comparatif basé sur les dates textuelles des structures
        list.sort((a, b) -> {
            String dateA = a.getDate() != null ? a.getDate() : "";
            String dateB = b.getDate() != null ? b.getDate() : "";
            return dateB.compareTo(dateA); // Classement décroissant (les plus récents en premier)
        });

        return list;
    }

    /**
     * Transforme et cartographie un nœud de données JSON individuel vers l'objet d'échange du domaine.
     * <p>
     * <b>Contrôle d'intégrité :</b> Évalue si le nœud embarque une clé d'approbation restrictive. 
     * Si l'attribut technique présente un code d'erreur ou d'exclusion, l'élément est rejeté et 
     * exclu de l'arborescence finale.
     * </p>
     *
     * @param obj Le conteneur {@link JSONObject} unitaire à analyser.
     * @return Une instance mappée de type {@link MessageDiscussion}, ou {@code null} si le profil doit être écarté.
     */
    private MessageDiscussion toDiscussion(JSONObject obj) {
        if (obj == null) return null;

        if (obj.has("agree")) {
            int agree;
            try {
                agree = obj.getInt("agree");
            } catch (Exception e) {
                try {
                    agree = Integer.parseInt(obj.optString("agree", "1"));
                } catch (NumberFormatException e2) {
                    agree = 1;
                }
            }
            if (agree != 0) {
                Log.d(TAG, "toDiscussion: contact ignoré (agree=" + agree + ", pseudo=" + obj.optString("pseudo") + ")");
                return null; // Interruption préventive pour rejeter l'intégration du contact
            }
        }

        String pseudo = obj.optString("pseudo", "");
        String texte = obj.optString("texte", "");
        String date = obj.optString("dateDemande", "");
        String idContacteStr = obj.optString("id_contacte", "");

        // Récupération des métadonnées de profil avec résilience multi-clés
        String sexe = obj.optString("sexe", "");
        String dateAnniv = obj.optString("dateAnniversaire", "");
        String pays = obj.optString("pays", "");
        String ville = obj.optString("ville", "");
        
        // Déclaration et initialisation systématique de la bio
        String bio = obj.optString("bio", "");
        if (bio.isEmpty() || bio.equalsIgnoreCase("null")) bio = obj.optString("description", "");
        if (bio.isEmpty() || bio.equalsIgnoreCase("null")) bio = obj.optString("texte", "");
        
        // Exploration profonde de l'objet id_contacte (pour les endpoints avec wrapper)
        JSONObject contactObj = obj.optJSONObject("id_contacte");
        if (contactObj != null) {
            // Si l'ID est dans l'objet imbriqué
            if (idContacteStr.isEmpty() || idContacteStr.startsWith("{")) {
                idContacteStr = contactObj.optString("id", idContacteStr);
            }

            if (sexe.isEmpty() || sexe.equalsIgnoreCase("null")) sexe = contactObj.optString("sexe", "");
            if (dateAnniv.isEmpty() || dateAnniv.equalsIgnoreCase("null")) dateAnniv = contactObj.optString("date_de_naissance", "");
            if (dateAnniv.isEmpty() || dateAnniv.equalsIgnoreCase("null")) dateAnniv = contactObj.optString("dateAnniversaire", "");
            if (pays.isEmpty() || pays.equalsIgnoreCase("null")) pays = contactObj.optString("pays", "");
            if (ville.isEmpty() || ville.equalsIgnoreCase("null")) ville = contactObj.optString("ville", "");
            
            if (bio.isEmpty() || bio.equalsIgnoreCase("null")) {
                bio = contactObj.optString("bio", "");
                if (bio.isEmpty() || bio.equalsIgnoreCase("null")) bio = contactObj.optString("description", "");
                if (bio.isEmpty() || bio.equalsIgnoreCase("null")) bio = contactObj.optString("texte", "");
            }
        }

        // Correction pour l'expéditeur : si le message serveur est un espace (acceptation),
        // on récupère le vrai message dans l'historique local.
        if (texte.equals(" ") && !idContacteStr.isEmpty()) {
            try {
                int idContacte = Integer.parseInt(idContacteStr);
                List<Message> localMsgs = MessageHistoryStore.getInstance(getApplication()).getMessages(idContacte);
                if (!localMsgs.isEmpty()) {
                    Message lastLocal = localMsgs.get(localMsgs.size() - 1);
                    texte = lastLocal.getContenu();
                    if (lastLocal.getDate() != null && !lastLocal.getDate().isEmpty()) {
                        date = lastLocal.getDate();
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "Erreur lecture historique local: " + e.getMessage());
            }
        }

        return new MessageDiscussion(
                pseudo,
                texte,
                date,
                idContacteStr,
                false,
                sexe,
                dateAnniv,
                pays,
                ville,
                bio
        );
    }
}