package com.lynkx.matchme.domain.usecase.message;

import com.lynkx.matchme.domain.repository.ContactRepository;

/**
 * Cas d'utilisation (Use Case / Interactor) représentant le scénario métier d'envoi d'un message textuel.
 * Cette classe orchestre la logique métier nécessaire pour acheminer un message entre deux utilisateurs 
 * au sein de l'application Lynkx en sollicitant la couche d'abstraction des interactions sociales.
 * <p>
 * Conformément aux principes de la Clean Architecture, ce composant isole le déclenchement de l'action 
 * de toute contrainte technique d'infrastructure et s'appuie sur l'injection de dépendances.
 * </p>
 *
 * @author LYNKX Development Team
 */
public class SendMessageUseCase {

    /**
     * Le contrat de référentiel injecté pour gérer les interactions et les échanges de contacts.
     */
    private final ContactRepository repository;

    /**
     * Initialise le cas d'utilisation en injectant l'implémentation du référentiel requis.
     *
     * @param repository Le {@link ContactRepository} encapsulant l'accès aux opérations d'échange.
     */
    public SendMessageUseCase(ContactRepository repository) {
        this.repository = repository;
    }

    /**
     * Déclenche l'exécution du scénario métier d'envoi de message.
     * <p>
     * <b>Règle de protocole backend :</b> Cette méthode force la valeur de l'accord à {@code 0} 
     * lors de la sollicitation du référentiel afin de notifier formellement l'infrastructure d'un échange 
     * nominal de messagerie (envoi de texte standard).
     * </p>
     *
     * @param idUser     L'identifiant public unique de l'utilisateur émetteur du message.
     * @param idContacte L'identifiant numérique de l'utilisateur destinataire.
     * @param message    Le contenu textuel brut du message à expédier (longueur max. de 200 caractères).
     */
    public void execute(String idUser, int idContacte, String message) {
        repository.handleExchange(idUser, idContacte, message, 0);
    }
}