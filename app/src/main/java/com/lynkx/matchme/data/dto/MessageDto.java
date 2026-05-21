package com.lynkx.matchme.data.dto;

import com.google.gson.annotations.SerializedName;

/**
 * Objet de transfert de données (DTO) représentant un message textuel échangé entre deux utilisateurs.
 * Cette classe encapsule les métadonnées et le contenu du message pour faciliter
 * la sérialisation et la désérialisation lors des échanges avec l'API de messagerie.
 *
 * @author LYNKX Development Team
 */
public class MessageDto {

    /**
     * Identifiant unique du message.
     * Correspond à la clé obscurcie ou versionnée {@code id_msg_Gw95} dans le flux JSON.
     */
    @SerializedName("id_msg_Gw95")
    public String id;

    /**
     * Identifiant unique de l'utilisateur ayant envoyé le message.
     * Correspond au champ {@code id_expediteur_h97E} dans le flux JSON.
     */
    @SerializedName("id_expediteur_h97E")
    public String idExpediteur;

    /**
     * Identifiant unique de l'utilisateur destinataire du message.
     * Correspond au champ {@code id_destinataire_h97E} dans le flux JSON.
     */
    @SerializedName("id_destinataire_h97E")
    public String idDestinataire;

    /**
     * Contenu textuel et corps du message envoyé.
     * Correspond au champ {@code contenu_msg_h97E} dans le flux JSON.
     */
    @SerializedName("contenu_msg_h97E")
    public String contenu;

    /**
     * Date et heure d'envoi du message, généralement stockées sous forme de chaîne de caractères (format ISO ou Timestamp).
     * Correspond au champ {@code date_envoi_h97E} dans le flux JSON.
     */
    @SerializedName("date_envoi_h97E")
    public String date;

    /**
     * Indicateur d'état de lecture du message.
     * Représente l'état sous forme d'entier :
     * <ul>
     *   <li>{@code 0} : Le message n'a pas encore été lu par le destinataire.</li>
     *   <li>{@code 1} : Le message a été lu par le destinataire.</li>
     * </ul>
     * Correspond au champ {@code lu_h97E} dans le flux JSON.
     */
    @SerializedName("lu_h97E")
    public int estLu;
}