package com.lynkx.matchme.domain.model;

/**
 * Entité du domaine représentant une intention ou une demande de mise en relation entre deux utilisateurs.
 * Cette classe encapsule l'identité de l'émetteur, du destinataire, le message d'introduction initial 
 * ainsi que l'état d'avancement de la requête à travers son cycle de vie (en attente, acceptée, déclinée).
 * <p>
 * Conformément aux principes de l'architecture propre (Clean Architecture), les pivots d'identification 
 * et les participants sont immuables, tandis que le statut opérationnel reste mutable.
 * </p>
 *
 * @author LYNKX Development Team
 */
public class DemandeContact {

    private final String id;
    private final Utilisateur expediteur;
    private final Utilisateur destinataire;
    private final String messageInitial;
    private StatutDemande statut;

    /**
     * Constructeur complet permettant d'instancier une entité de demande de contact avec un état initialisé.
     *
     * @param id             L'identifiant unique et invariant de la demande de contact.
     * @param expediteur     L'entité {@link Utilisateur} représentant l'auteur à l'origine de l'invitation.
     * @param destinataire   L'entité {@link Utilisateur} représentant la cible réceptrice de l'invitation.
     * @param messageInitial Le contenu textuel du message d'accompagnement soumis lors de l'émission.
     * @param statut         L'état sémantique initial de la demande (instance de {@link StatutDemande}).
     */
    public DemandeContact(String id, Utilisateur expediteur, Utilisateur destinataire, String messageInitial, StatutDemande statut) {
        this.id = id;
        this.expediteur = expediteur;
        this.destinataire = destinataire;
        this.messageInitial = messageInitial;
        this.statut = statut;
    }

    /**
     * Accesseur technique retournant l'identifiant de l'entité.
     *
     * @return Une chaîne représentant la clé unique de la demande.
     */
    public String getId() { return id; }

    /**
     * Récupère l'entité de l'utilisateur ayant formulé la demande de contact.
     *
     * @return L'instance {@link Utilisateur} correspondante à l'expéditeur.
     */
    public Utilisateur getExpediteur() { return expediteur; }

    /**
     * Récupère l'entité de l'utilisateur ciblé par la demande de contact.
     *
     * @return L'instance {@link Utilisateur} correspondante au destinataire.
     */
    public Utilisateur getDestinataire() { return destinataire; }

    /**
     * Récupère le corps textuel introductif envoyé par l'expéditeur.
     *
     * @return La chaîne textuelle du message initial.
     */
    public String getMessageInitial() { return messageInitial; }

    /**
     * Consulte l'état de validation actuel de la demande de contact.
     *
     * @return Le {@link StatutDemande} décrivant la position courante dans le workflow métier.
     */
    public StatutDemande getStatut() { return statut; }

    /**
     * Modifie l'état opérationnel de la demande de contact (ex: passage de l'état en attente à accepté).
     * Permet de piloter les transitions d'état du workflow métier depuis les cas d'utilisation (Use Cases).
     *
     * @param statut Le nouveau {@link StatutDemande} à assigner à l'entité.
     */
    public void setStatut(StatutDemande statut) {
        this.statut = statut;
    }
}