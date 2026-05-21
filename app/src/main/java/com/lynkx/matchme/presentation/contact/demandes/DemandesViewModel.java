package com.lynkx.matchme.presentation.contact.demandes;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.lynkx.matchme.domain.model.AuthResult;
import com.lynkx.matchme.domain.model.DemandeContact;
import com.lynkx.matchme.domain.model.StatutDemande;
import com.lynkx.matchme.domain.model.Utilisateur;
import com.lynkx.matchme.domain.repository.ContactRepository;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Composant de la couche Présentation centralisant la logique et les états des demandes de contact.
 * <p>
 * Ce ViewModel orchestre de manière bidirectionnelle la récupération des invitations reçues, 
 * le suivi des requêtes émises, ainsi que l'envoi de nouvelles invitations de mise en relation 
 * tout en assurant la fluidité de l'interface graphique grâce à l'usage de processus asynchrones.
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.lifecycle.ViewModel
 */
public class DemandesViewModel extends ViewModel {

    /** Contrat d'abstraction injecté pour interagir avec les fonctionnalités de gestion des contacts ve interactions. */
    private final ContactRepository repository;

    /** Structure LiveData encapsulant la liste des demandes de contact entrantes reçues par l'utilisateur. */
    public MutableLiveData<List<DemandeContact>> demandesList  = new MutableLiveData<>();

    /** Structure LiveData encapsulant la liste des demandes de contact sortantes émises par l'utilisateur. */
    public MutableLiveData<List<DemandeContact>> envoyeesList  = new MutableLiveData<>();
    
    /** Structure LiveData propageant les messages textuels d'anomalies ou d'erreurs de chargement réseau. */
    public MutableLiveData<String>               errorMessage  = new MutableLiveData<>();

    /** Structure LiveData notifiant la vue du diagnostic final (Succès/Échec) suite à une tentative d'envoi d'invitation. */
    public MutableLiveData<AuthResult>           sendResult    = new MutableLiveData<>();

    /**
     * Initialise le ViewModel en injectant l'implémentation requise du référentiel de données.
     *
     * @param repository Le {@link ContactRepository} formalisant l'accès aux interactions sociales.
     */
    public DemandesViewModel(ContactRepository repository) {
        this.repository = repository;
    }

    /**
     * Déclenche un processus asynchrone en arrière-plan pour extraire ve formater les demandes de contact reçues.
     * <p>
     * <b>Mécanisme de Mapping :</b> Extrait la liste brute semi-structurée depuis la couche d'accès aux données,
     * convertit chaque nœud JSON en entité du domaine {@link Utilisateur} (Expéditeur), et transmet la collection 
     * triée à l'interface via {@code postValue()}.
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
                    String idContact = obj.optString("id_contact", "");
                    int    idDemandeur = obj.optInt("id_demandeur", 0);
                    String pseudo    = obj.optString("pseudo",           "");
                    String texte     = obj.optString("texte",            "");
                    String sexe      = obj.optString("sexe",             "");
                    String dateNaiss = obj.optString("dateAnniversaire", "");
                    String pays      = obj.optString("pays",             "");
                    String ville     = obj.optString("ville",            "");

                    Utilisateur expediteur = new Utilisateur(
                            idDemandeur,
                            pseudo,
                            "",
                            sexe,
                            dateNaiss,
                            ville,
                            pays,
                            "",
                            "",
                            ""
                    );

                    result.add(new DemandeContact(
                            idContact,
                            expediteur,
                            null, // Le destinataire est par définition l'utilisateur connecté de la session
                            texte,
                            StatutDemande.EN_ATTENTE
                    ));
                }

                demandesList.postValue(result);

            } catch (Exception e) {
                e.printStackTrace();
                demandesList.postValue(new ArrayList<>());
                errorMessage.postValue("Erreur chargement demandes : " + e.getMessage());
            }
        }).start();
    }

    /**
     * Déclenche un processus asynchrone en arrière-plan pour récupérer l'historique des invitations émises.
     *
     * @param idUser L'identifiant public unique de l'utilisateur émetteur.
     */
    public void loadEnvoyees(String idUser) {
        new Thread(() -> {
            try {
                List<JSONObject> rawList = repository.getContactList(idUser);

                if (rawList.isEmpty()) return;

                List<DemandeContact> result = new ArrayList<>();

                for (JSONObject obj : rawList) {
                    String idContact    = obj.optString("id_contact",   "");
                    int    idContacte   = obj.optInt("id_contacte",     0);
                    String pseudo       = obj.optString("pseudo",       "");
                    String texte        = obj.optString("texte",        "");
                    String sexe         = obj.optString("sexe",         "");
                    String dateNaiss    = obj.optString("dateAnniversaire", "");
                    String pays         = obj.optString("pays",         "");
                    String ville        = obj.optString("ville",        "");

                    Utilisateur destinataire = new Utilisateur(
                            idContacte, pseudo, "", sexe, dateNaiss, ville, pays, "", "", "");

                    result.add(new DemandeContact(
                            idContact,
                            null, // L'expéditeur est l'utilisateur de la session courante
                            destinataire,
                            texte,
                            StatutDemande.EN_ATTENTE
                    ));
                }

                envoyeesList.postValue(result);

            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    /**
     * Amorce l'envoi d'une nouvelle invitation de contact accompagnée d'un message d'introduction.
     * <p>
     * <b>Mise à jour réactive de la liste :</b> En cas de validation positive par le serveur, la méthode forge 
     * instantanément un objet de remplacement {@link DemandeContact} et l'insère en tête de la liste des demandes 
     * envoyées (index {@code 0}) pour offrir un feedback visuel immédiat avant toute resynchronisation globale.
     * </p>
     *
     * @param idUser     L'identifiant unique de l'utilisateur émetteur.
     * @param idContacte L'identifiant numérique du profil bénéficiaire.
     * @param message    Le contenu textuel d'introduction initiant l'échange.
     */
    public void sendDemande(String idUser, int idContacte, String message) {
        new Thread(() -> {
            AuthResult result = repository.sendMessage(idUser, idContacte, message);
            sendResult.postValue(result);

            if (result.success) {
                // Construction d'une entité utilisateur temporaire pour le mapping de l'interface
                Utilisateur dest = new Utilisateur(
                        idContacte,
                        "Contact #" + idContacte,
                        "", "", "", "", "", "", "", "");

                DemandeContact demande = new DemandeContact(
                        "",
                        null,
                        dest,
                        message,
                        StatutDemande.EN_ATTENTE);

                List<DemandeContact> current = envoyeesList.getValue();
                List<DemandeContact> updated = current != null
                        ? new ArrayList<>(current)
                        : new ArrayList<>();

                // Algorithme préventif de contrôle des doublons au sein de la liste active
                boolean alreadyPresent = false;
                for (DemandeContact d : updated) {
                    if (d.getDestinataire() != null && d.getDestinataire().getId() == idContacte) {
                        alreadyPresent = true;
                        break;
                    }
                }
                
                // Insertion prioritaire en tête de liste si l'élément n'est pas déjà référencé
                if (!alreadyPresent) {
                    updated.add(0, demande);
                }
                envoyeesList.postValue(updated);
            }
        }).start();
    }
}