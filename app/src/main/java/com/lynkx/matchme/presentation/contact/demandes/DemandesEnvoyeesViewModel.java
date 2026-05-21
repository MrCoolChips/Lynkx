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
 * Composant de la couche Présentation orchestrant les états logiques et les données des demandes de contact envoyées.
 * <p>
 * Ce ViewModel collabore avec le référentiel domaine conformément au modèle architectural MVVM. 
 * Il pilote la récupération asynchrone des flux bruts, prend en charge le requalibrage des objets JSON 
 * vers les modèles du domaine, et expose des structures observables pour notifier l'interface utilisateur.
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.lifecycle.ViewModel
 */
public class DemandesEnvoyeesViewModel extends ViewModel {

    /** Contrat d'abstraction injecté pour interagir avec les fonctionnalités de gestion des contacts. */
    private final ContactRepository repository;
    
    /** Structure de données LiveData encapsulant la liste des demandes de contact émises observables par la vue. */
    public MutableLiveData<List<DemandeContact>> envoyeesList = new MutableLiveData<>();
    
    /** Structure de données LiveData propageant les messages textuels d'anomalies ou d'erreurs techniques. */
    public MutableLiveData<String> errorMessage = new MutableLiveData<>();

    /**
     * Initialise le ViewModel en injectant l'implémentation requise du référentiel de données.
     *
     * @param repository Le {@link ContactRepository} formalisant l'accès aux interactions sociales.
     */
    public DemandesEnvoyeesViewModel(ContactRepository repository) {
        this.repository = repository;
    }

    /**
     * Déclenche un processus asynchrone en arrière-plan pour extraire et formater les demandes de contact émises.
     * <p>
     * <b>Mécanisme de Mapping :</b> Cette méthode instancie un thread de travail secondaire pour interroger 
     * le référentiel. Elle parcourt ensuite la collection brute de structures {@link JSONObject}, extrait les métadonnées 
     * pour matérialiser une entité {@link Utilisateur} (Destinataire), et consolide le tout au sein d'un modèle 
     * {@link DemandeContact} marqué à l'état initial en attente.
     * </p>
     *
     * @param idUser L'identifiant public unique de l'utilisateur émetteur dont l'historique doit être chargé.
     */
    public void loadEnvoyees(String idUser) {
        new Thread(() -> {
            try {
                // Extraction de la liste brute semi-structurée depuis la couche d'accès aux données
                List<JSONObject> rawList = repository.getContactList(idUser);
                List<DemandeContact> result = new ArrayList<>();

                // Cycle de conversion et de désérialisation vers le modèle métier du domaine
                for (JSONObject obj : rawList) {
                    Utilisateur destinataire = new Utilisateur(
                            obj.optInt("id_contacte", 0),
                            obj.optString("pseudo", ""),
                            "", // L'adresse email reste anonymisée lors de l'affichage de l'historique
                            obj.optString("sexe", ""),
                            obj.optString("dateAnniversaire", ""),
                            obj.optString("ville", ""),
                            obj.optString("pays", ""),
                            "", "", "" // Initialisation à vide des attributs secondaires non requis graphiquement
                    );

                    result.add(new DemandeContact(
                            obj.optString("id_contact", ""),
                            null, // L'expéditeur est par définition l'utilisateur courant de la session
                            destinataire,
                            obj.optString("texte", ""),
                            StatutDemande.EN_ATTENTE
                    ));
                }
                // Transmission sécurisée de la collection vers le thread d'interface utilisateur (UI Thread)
                envoyeesList.postValue(result);
            } catch (Exception e) {
                // Capture et propagation asynchrone des exceptions applicatives
                errorMessage.postValue("Erreur : " + e.getMessage());
                envoyeesList.postValue(new ArrayList<>());
            }
        }).start();
    }
}