package com.lynkx.matchme.domain.model;

/**
 * Énumération définissant les différents états possibles d'une demande de contact au sein du système Lynkx.
 * Cet enum sert de machine d'état (State Machine) simplifiée pour réguler et valider les transitions
 * du workflow métier lors des interactions entre utilisateurs.
 *
 * @author LYNKX Development Team
 */
public enum StatutDemande {

    /**
     * La demande de contact a été émise par l'expéditeur mais n'a pas encore reçu 
     * de réponse de la part du destinataire. L'état est en attente de modération ou de décision.
     */
    EN_ATTENTE,

    /**
     * La demande de contact a été explicitement approuvée par le destinataire. 
     * Cet état déclenche l'ouverture du canal de discussion bilatéral et convertit les profils en contacts.
     */
    ACCEPTEE,

    /**
     * La demande de contact a été déclinée ou rejetée par le destinataire. 
     * Cet état archive ou clôture la requête, empêchant l'établissement de la liaison.
     */
    REFUSEE
}