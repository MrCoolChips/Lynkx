package com.lynkx.matchme.data.dto;

import com.google.gson.annotations.SerializedName;

/**
 * Objet de transfert de données (DTO) représentant une demande de contact entre deux utilisateurs.
 * Cette classe est utilisée pour sérialiser et désérialiser les requêtes réseau,
 * notamment lors de la récupération des invitations ou des messages d'initialisation.
 *
 * @author LYNKX Development Team
 */
public class DemandeContactDto {

    /**
     * Identifiant unique de la demande de contact.
     */
    public String idDemande;

    /**
     * Identifiant unique de l'utilisateur qui a envoyé la demande.
     * Correspond au champ {@code id_expediteur} dans le flux de données JSON.
     */
    @SerializedName("id_expediteur")
    public String idExpediteur;

    /**
     * Pseudonyme affichable de l'expéditeur de la demande.
     * Correspond au champ {@code pseudo_expediteur} dans le flux de données JSON.
     */
    @SerializedName("pseudo_expediteur")
    public String pseudoExpediteur;

    /**
     * Contenu textuel du message d'accompagnement envoyé avec la demande.
     * Correspond au champ {@code msg_content} dans le flux de données JSON.
     */
    @SerializedName("msg_content")
    public String message;

    /**
     * Code d'état représentant le statut actuel de la demande (ex: en attente, acceptée, refusée).
     * Correspond au champ {@code status_code} dans le flux de données JSON.
     */
    @SerializedName("status_code")
    public int statusCode;
}