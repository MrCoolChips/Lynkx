package com.lynkx.matchme.domain.model;

/**
 * Modèle de domaine représentant une unité atomique de message textuel au sein de l'application Lynkx.
 * Cette classe immuable encapsule le contenu textuel, l'identifiant unique, le repère temporel 
 * ainsi que l'indicateur de direction (origine de l'émission) pour un échange donné.
 * <p>
 * L'état de cette structure est figé dès son instanciation (attributs {@code private final}) 
 * afin de garantir la non-repudiation et la sécurité des données lors de leur traitement 
 * par la couche de présentation ou de stockage.
 * </p>
 *
 * @author LYNKX Development Team
 */
public class Message {
    private final String id;
    private final String contenu;
    private final String date;
    private final boolean envoyerParMoi; 

    /**
     * Constructeur complet permettant d'instancier un objet de domaine de message immuable.
     *
     * @param id            L'identifiant unique et invariant du message.
     * @param contenu       Le corps textuel ou contenu du message échangé.
     * @param date          Le repère temporel de l'envoi formatté sous forme de chaîne de caractères.
     * @param envoyerParMoi Indicateur logique déterminant si l'utilisateur connecté est l'auteur du message 
     * ({code true} si émis par l'utilisateur courant, {@code false} si reçu).
     */
    public Message(String id, String contenu, String date, boolean envoyerParMoi) {
        this.id = id;
        this.contenu = contenu;
        this.date = date;
        this.envoyerParMoi = envoyerParMoi;
    }

    /**
     * Récupère l'identifiant unique du message.
     *
     * @return La chaîne représentant l'identifiant technique invariant.
     */
    public String getId() { return id; }

    /**
     * Récupère le corps textuel du message.
     *
     * @return La chaîne contenant le texte de la discussion.
     */
    public String getContenu() { return contenu; }

    /**
     * Récupère la date et l'heure de traitement ou de réception du message.
     *
     * @return La chaîne de caractères représentant le timestamp.
     */
    public String getDate() { return date; }

    /**
     * Détermine la paternité de l'émission du message pour adapter le comportement graphique.
     * <p>
     * <b>Adaptation UI :</b> Cet attribut booléen permet à la couche d'interface utilisateur 
     * d'orienter dynamiquement la bulle de discussion (alignement à droite pour l'utilisateur émetteur, 
     * alignement à gauche pour l'interlocuteur destinataire).
     * </p>
     *
     * @return {@code true} si le message a été expédié par l'utilisateur courant, {@code false} sinon.
     */
    public boolean isEnvoyerParMoi() { return envoyerParMoi; }
}