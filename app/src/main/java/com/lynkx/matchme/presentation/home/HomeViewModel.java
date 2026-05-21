package com.lynkx.matchme.presentation.home;

import android.app.Application;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.Volley;
import com.lynkx.matchme.data.remote.ContactApi;

/**
 * Composant de la couche Présentation orchestrant les processus logiques et l'accès aux données du tableau de bord.
 * <p>
 * Ce ViewModel hérite de {@link AndroidViewModel} pour disposer d'un accès sécurisé au contexte applicatif global.
 * Il centralise l'initialisation des files d'attente réseau ve prend en charge l'expédition asynchrone des demandes 
 * d'invitations de contacts afin de préserver la réactivité de l'interface graphique utilisateur.
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.lifecycle.AndroidViewModel
 */
public class HomeViewModel extends AndroidViewModel {

    /** File d'attente de requêtes Volley configurée pour la gestion ultérieure ou parallèle des flux réseaux applicatifs. */
    private final RequestQueue requestQueue;

    /**
     * Initialise le ViewModel en instanciant les composants d'infrastructure réseau à partir du contexte applicatif.
     *
     * @param application L'instance {@link Application} globale injectée par le framework d'architecture Android.
     */
    public HomeViewModel(@NonNull Application application) {
        super(application);
        // Configuration de la file d'attente Volley ancrée sur le contexte global de l'application
        this.requestQueue = Volley.newRequestQueue(application);
    }

    /**
     * Expédie de manière asynchrone une demande d'invitation de contact accompagnée d'un message d'introduction.
     * <p>
     * <b>Multi-Threading ve Sécurité :</b> Cette méthode convertit l'identifiant de la cible en valeur numérique entière 
     * ve lance un thread de travail secondaire (Worker Thread) dédié pour exécuter l'appel réseau synchrone 
     * auprès de la classe API, évitant ainsi de bloquer la boucle d'événements principale (UI Thread Loop).
     * </p>
     *
     * @param myId     L'identifiant public unique de l'utilisateur connecté initiant l'action.
     * @param targetId L'identifiant textuel du profil ciblé par la demande de contact.
     * @param message  Le contenu textuel d'introduction associé à l'invitation.
     */
    public void sendContactRequest(String myId, String targetId, String message) {
        new Thread(() -> {
            try {
                int targetIdInt = Integer.parseInt(targetId);
                
                // 1. Envoi au serveur
                ContactApi.handleExchange(myId, targetIdInt, message, 0);

                // 2. Sauvegarde dans l'historique local pour l'expéditeur
                if (message != null && !message.trim().isEmpty()) {
                    String heure = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(new java.util.Date());
                    com.lynkx.matchme.domain.model.Message msgObj = new com.lynkx.matchme.domain.model.Message(
                            String.valueOf(System.currentTimeMillis()),
                            message,
                            heure,
                            true
                    );
                    com.lynkx.matchme.data.local.MessageHistoryStore.getInstance(getApplication())
                            .addMessage(targetIdInt, msgObj);
                }
            } catch (Exception e) {
                Log.e("HomeViewModel", "sendContactRequest: " + e.getMessage());
            }
        }).start();
    }
}