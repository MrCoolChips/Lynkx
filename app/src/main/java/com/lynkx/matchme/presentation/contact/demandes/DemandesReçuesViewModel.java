package com.lynkx.matchme.presentation.contact.demandes;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.lynkx.matchme.domain.model.DemandeContact;
import com.lynkx.matchme.domain.model.StatutDemande;
import com.lynkx.matchme.domain.model.Utilisateur;
import com.lynkx.matchme.domain.repository.ContactRepository;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

/**
 * Composant de la couche Présentation orchestrant les états logiques et les données des demandes de contact reçues (entrantes).
 * <p>
 * Ce ViewModel collabore avec le référentiel domaine conformément au patron d'architecture MVVM.
 * Il prend en charge le chargement asynchrone des requêtes, le nettoyage défensif des payloads JSON,
 * ainsi que la mise à jour optimisée de l'interface utilisateur (Optimistic UI) lors des décisions d'acceptation ou de refus.
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.lifecycle.ViewModel
 */
public class DemandesReçuesViewModel extends ViewModel {

    /** Contrat d'abstraction injecté pour interagir avec les fonctionnalités de gestion des contacts. */
    private final ContactRepository repository;
    
    /** Structure de données LiveData encapsulant la liste des demandes de contact reçues observables par la vue. */
    public MutableLiveData<List<DemandeContact>> demandesList = new MutableLiveData<>();
    
    /** Structure de données LiveData propageant les messages textuels d'anomalies ou d'erreurs techniques. */
    public MutableLiveData<String> errorMessage = new MutableLiveData<>();

    /**
     * Initialise le ViewModel en injectant l'implémentation requise du référentiel de données.
     *
     * @param repository Le {@link ContactRepository} formalisant l'accès aux interactions sociale.
     */
    public DemandesReçuesViewModel(ContactRepository repository) {
        this.repository = repository;
    }

    /**
     * Déclenche un processus asynchrone en arrière-plan pour extraire, filtrer et formater les demandes de contact reçues.
     * <p>
     * <b>Programmation défensive :</b> Évalue l'intégrité de chaque objet {@link JSONObject}. Si les pivots techniques 
     * essentiels (identifiant ou pseudonyme) sont absents ou invalides, le nœud défaillant est ignoré (skip) 
     * pour prémunir l'application contre les anomalies de parsing.
     * </p>
     *
     * @param idUser L'identifiant public unique de l'utilisateur destinataire des invitations.
     */
    public void loadDemandes(String idUser) {
        new Thread(() -> {
            try {
                List<JSONObject> rawList = repository.getContactRequests(idUser);
                List<DemandeContact> result = new ArrayList<>();

                for (JSONObject obj : rawList) {
                    int    idDemandeur = obj.optInt("id_demandeur", 0);
                    String pseudo      = obj.optString("pseudo", "").trim();
                    String idContact   = obj.optString("id_contact", "").trim();

                    // Validation stricte de la non-vacuité des données distantes
                    if (idDemandeur <= 0 || pseudo.isEmpty() || idContact.isEmpty()) {
                        continue;
                    }

                    Utilisateur expediteur = new Utilisateur(
                            idDemandeur,
                            pseudo,
                            "",
                            obj.optString("sexe", ""),
                            obj.optString("dateAnniversaire", ""),
                            obj.optString("ville", ""),
                            obj.optString("pays", ""),
                            "", "", ""
                    );

                    result.add(new DemandeContact(
                            idContact,
                            expediteur,
                            null, // Le destinataire est par définition l'utilisateur connecté
                            obj.optString("texte", ""),
                            StatutDemande.EN_ATTENTE
                    ));
                }
                demandesList.postValue(result);
            } catch (Exception e) {
                errorMessage.postValue("Erreur : " + e.getMessage());
                demandesList.postValue(new ArrayList<>());
            }
        }).start();
    }

    /**
     * Valide positivement une demande de contact en appliquant une mise à jour optimisée de l'interface.
     * <p>
     * <b>Mise à jour optimisée (Optimistic UI) :</b> Retire immédiatement l'élément de la liste visible 
     * pour offrir une réactivité instantanée à l'utilisateur, puis déporte la requête réseau de confirmation 
     * sur un thread secondaire.
     * </p>
     *
     * @param idUser  L'identifiant de l'utilisateur qui accepte l'invitation.
     * @param demande L'entité {@link DemandeContact} approuvée.
     */
    public void accepterDemande(String idUser, DemandeContact demande) {
        removeFromList(demande);
        new Thread(() -> {
            try {
                int idDemandeur = demande.getExpediteur().getId();
                repository.respondToRequest(idUser, idDemandeur, true);
            } catch (Exception e) {
                errorMessage.postValue("Erreur acceptation");
            }
        }).start();
    }

    /**
     * Rejette formellement une demande de contact en appliquant une mise à jour optimisée de l'interface.
     *
     * @param idUser  L'identifiant de l'utilisateur qui décline l'invitation.
     * @param demande L'entité {@link DemandeContact} rejetée.
     */
    public void refuserDemande(String idUser, DemandeContact demande) {
        removeFromList(demande);
        new Thread(() -> {
            try {
                int idDemandeur = demande.getExpediteur().getId();
                repository.respondToRequest(idUser, idDemandeur, false);
            } catch (Exception e) {
                errorMessage.postValue("Erreur refus");
            }
        }).start();
    }

    /**
     * Exécute une purge sécurisée de l'élément spécifié au sein du conteneur LiveData.
     * <p>
     * <b>Thread-Safety :</b> Pour éviter toute exception de type {@code ConcurrentModificationException}, 
     * la méthode duplique la collection existante dans une nouvelle structure indépendante, applique un prédicat 
     * d'égalité sur l'identifiant de l'expéditeur, puis propage la nouvelle liste via {@code postValue()}.
     * </p>
     *
     * @param demande L'entité {@link DemandeContact} à soustraire de l'affichage.
     */
    private void removeFromList(DemandeContact demande) {
        List<DemandeContact> current = demandesList.getValue();
        if (current == null) return;
        
        List<DemandeContact> updated = new ArrayList<>(current);
        updated.removeIf(d ->
                d.getExpediteur() != null
                && demande.getExpediteur() != null
                && d.getExpediteur().getId() == demande.getExpediteur().getId()
        );
        demandesList.postValue(updated);
    }
}