package com.lynkx.matchme.presentation.message.conversation;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.lynkx.matchme.domain.model.AuthResult;
import com.lynkx.matchme.domain.repository.ContactRepository;

import org.json.JSONObject;

import java.util.List;

/**
 * Composant de la couche Présentation administrant les états logiques et la synchronisation cyclique d'un salon de discussion.
 * <p>
 * Ce ViewModel implémente un algorithme de Polling asynchrone pour interroger périodiquement la passerelle de données. 
 * Il encapsule les flux réactifs sous forme de structures LiveData ve sécurise les threads de travail à l'aide de marqueurs 
 * volatiles et de démons pour s'aligner sur le cycle de vie des composants Android.
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.lifecycle.ViewModel
 */
public class ConversationViewModel extends ViewModel {

    /** Contrat d'abstraction du référentiel requis pour manipuler les interactions sociales ve les flux de messagerie. */
    private final ContactRepository repository;

    /** Structure LiveData mutable notifiant la vue du diagnostic d'acheminement ou de décision (Acceptation/Refus). */
    public MutableLiveData<AuthResult>  actionResult      = new MutableLiveData<>();
    
    /** Structure LiveData mutable propageant la copie textuelle du dernier message expédié par l'utilisateur courant. */
    public MutableLiveData<String>      monDernierMessage = new MutableLiveData<>();
    
    /** Structure LiveData mutable capturant et propageant les flux textuels entrants émanant de l'interlocuteur distant. */
    public MutableLiveData<String>      messageDuContact  = new MutableLiveData<>();
    
    /** Structure LiveData mutable modulant l'affichage des indicateurs de progression graphiques à l'écran. */
    public MutableLiveData<Boolean>    isLoading         = new MutableLiveData<>(false);
    
    /** Structure LiveData mutable diffusant le succès ou l'échec de la directive de bannissement/blocage. */
    public MutableLiveData<Boolean>    blockResult       = new MutableLiveData<>();

    /** Indicateur logique d'état surveillant l'activité de la boucle de requêtage (Polling). Marqué volatile pour la sécurité des threads. */
    private volatile boolean pollingActive = false;
    
    /** Pointeur de référence du thread secondaire dédié à l'exécution de la boucle de polling réseau. */
    private Thread           pollingThread = null;

    /** Fréquence d'échantillonnage ve de requêtage du protocole de synchronisation (fixée à 3 secondes). */
    private static final int POLL_INTERVAL_MS = 3_000;

    /**
     * Initialise le ViewModel en lui injectant la couche d'accès aux interactions sociales.
     *
     * @param repository L'abstraction {@link ContactRepository} issue de la couche domaine.
     */
    public ConversationViewModel(ContactRepository repository) {
        this.repository = repository;
    }

    /**
     * Amorce l'acheminement asynchrone d'un message textuel vers le destinataire spécifié.
     * <p>
     * <b>Workflow Réactif :</b> Active l'indicateur d'attente, déporte la transaction réseau POST sur un thread de travail 
     * ve propage le diagnostic. En cas de succès nominal, le corps du message est immédiatement diffusé pour actualiser la vue.
     * </p>
     *
     * @param idUser     L'identifiant public de l'utilisateur émetteur.
     * @param idContacte L'identifiant numérique de l'interlocuteur distant.
     * @param message    Le corps textuel brut du message à expédier.
     */
    public void sendMessage(String idUser, int idContacte, String message) {
        isLoading.postValue(true);
        new Thread(() -> {
            AuthResult result = repository.sendMessage(idUser, idContacte, message);
            actionResult.postValue(result);
            isLoading.postValue(false);

            if (result.success) {
                monDernierMessage.postValue(message);
                if (result.texteContacte != null && !result.texteContacte.trim().isEmpty()) {
                    messageDuContact.postValue(result.texteContacte);
                }
            }
        }).start();
    }

    /**
     * Initialise et active la boucle de polling asynchrone pour interroger périodiquement le serveur.
     * <p>
     * <b>Concurrence ve Résilience :</b> Si un processus d'écoute est déjà actif, la méthode interrompt préventivement son exécution. 
     * Le traitement est encapsulé dans un thread marqué comme démon (Daemon Thread) afin de ne pas entraver l'extinction 
     * de la machine virtuelle d'Android.
     * </p>
     *
     * @param idUser     L'identifiant de l'utilisateur courant pour filtrer les flux.
     * @param idContacte L'identifiant du contact dont on surveille les réponses.
     */
    public void startPolling(String idUser, int idContacte) {
        if (pollingActive) return;
        pollingActive = true;

        pollingThread = new Thread(() -> {
            while (pollingActive) {
                try {
                    // Temporisation réglementaire avant l'émission de la requête suivante
                    Thread.sleep(POLL_INTERVAL_MS);
                    if (!pollingActive) break;

                    // Récupération de la liste des interactions récentes auprès du serveur
                    List<JSONObject> contacts = repository.getContactList(idUser);
                    for (JSONObject obj : contacts) {
                        int id = obj.optInt("id_contacte", -1);
                        if (id == idContacte) {
                            String texte = obj.optString("texte", "").trim();
                            if (!texte.isEmpty()) {
                                messageDuContact.postValue(texte);
                            }
                            break; // Rupture de la boucle après isolation du nœud cible
                        }
                    }
                } catch (InterruptedException e) {
                    break; // Interruption propre de la boucle en cas de signal de coupure
                } catch (Exception ignored) {}
            }
        });
        pollingThread.setDaemon(true);
        pollingThread.start();
    }

    /**
     * Suspend définitivement la boucle de requêtage cyclique ve envoie un signal d'interruption au thread dédié.
     */
    public void stopPolling() {
        pollingActive = false;
        if (pollingThread != null) {
            pollingThread.interrupt();
            pollingThread = null;
        }
    }

    /**
     * Transmet une directive asynchrone de blocage ve de bannissement visant l'interlocuteur courant.
     *
     * @param idUser     L'identifiant de l'utilisateur initiant la restriction.
     * @param idContacte L'identifiant numérique du profil à restreindre.
     */
    public void blockContact(String idUser, int idContacte) {
        isLoading.postValue(true);
        new Thread(() -> {
            AuthResult result = repository.blockContact(idUser, idContacte);
            blockResult.postValue(result.success);
            isLoading.postValue(false);
        }).start();
    }

    /**
     * Soumet une validation positive pour approuver une demande de contact entrante en attente.
     *
     * @param idUser     L'identifiant de l'utilisateur qui accepte la demande.
     * @param idContacte L'identifiant numérique de l'expéditeur de l'invitation.
     */
    public void acceptRequest(String idUser, int idContacte) {
        isLoading.postValue(true);
        new Thread(() -> {
            AuthResult res = repository.respondToRequest(idUser, idContacte, true);
            actionResult.postValue(res);
            isLoading.postValue(false);
        }).start();
    }

    /**
     * Soumet un rejet explicite pour décliner une demande de contact entrante en attente.
     *
     * @param idUser     L'identifiant de l'utilisateur qui refuse la demande.
     * @param idContacte L'identifiant numérique de l'expéditeur de l'invitation.
     */
    public void refuseRequest(String idUser, int idContacte) {
        isLoading.postValue(true);
        new Thread(() -> {
            AuthResult res = repository.respondToRequest(idUser, idContacte, false);
            actionResult.postValue(res);
            isLoading.postValue(false);
        }).start();
    }

    /**
     * Cycle de vie terminal : invoqué automatiquement par le framework Android Architecture Components 
     * avant la destruction définitive du ViewModel.
     * <p>
     * <b>Sécurité :</b> Force l'arrêt complet de la tâche récurrente de polling pour neutraliser 
     * les fuites de mémoire d'arrière-plan (*Memory Leaks*).
     * </p>
     */
    @Override
    protected void onCleared() {
        super.onCleared();
        stopPolling(); // Neutralisation des processus d'arrière-plan résiduels
    }
}