package com.lynkx.matchme.domain.model;

/**
 * Modèle de domaine représentant un aperçu textuel et structurel d'une conversation (Discussion) 
 * au sein de la liste globale des messageries de l'application Lynkx.
 * Cette classe immuable encapsule les métadonnées de l'interlocuteur, le résumé du dernier échange 
 * ainsi que l'état de lecture synchrone pour piloter les notifications visuelles de l'interface graphique.
 * <p>
 * Sa structure figée (attributs {@code private final}) sécurise l'affichage au sein des adaptateurs
 * de listes (Adapters/RecyclerViews) en empêchant toute altération collatérale des données.
 * </p>
 *
 * @author LYNKX Development Team
 */
public class MessageDiscussion {
    private final String  pseudo;
    private final String  dernierMessage;
    private final String  date;
    private final String  idContacte;
    private final boolean hasUnread;
    private final String  sexe;
    private final String  dateAnniversaire;
    private final String  pays;
    private final String  ville;
    private final String  bio;

    /**
     * Constructeur secondaire d'arité réduite, instanciant un aperçu de discussion marqué
     * par défaut comme lu ({@code false}). Recommandé lors du chargement initial ou nominal de l'historique.
     *
     * @param pseudo         Le pseudonyme d'affichage du contact distant.
     * @param dernierMessage Le corps textuel ou extrait du tout dernier message échangé.
     * @param date           Le repère temporel formaté du dernier échange.
     * @param idContacte     L'identifiant public unique du contact associé.
     */
    public MessageDiscussion(String pseudo, String dernierMessage,
                             String date, String idContacte) {
        this(pseudo, dernierMessage, date, idContacte, false, null, null, null, null, null);
    }

    /**
     * Constructeur maître permettant d'instancier un aperçu complet de discussion
     * en spécifiant explicitement l'état de lecture et les métadonnées de profil.
     *
     * @param pseudo         Le pseudonyme d'affichage du contact distant.
     * @param dernierMessage Le corps textuel ou extrait du tout dernier message échangé.
     * @param date           Le repère temporel formaté du dernier échange.
     * @param idContacte     L'identifiant public unique du contact associé.
     * @param hasUnread      Indicateur logique de présence de messages non lus.
     * @param sexe           Le code genre du contact.
     * @param dateAnniv      La date de naissance ISO du contact.
     * @param pays           Le pays de résidence.
     * @param ville          La ville de résidence.
     * @param bio            La description ou biographie du contact.
     */
    public MessageDiscussion(String pseudo, String dernierMessage,
                             String date, String idContacte, boolean hasUnread,
                             String sexe, String dateAnniv, String pays, String ville, String bio) {
        this.pseudo           = pseudo;
        this.dernierMessage   = dernierMessage;
        this.date             = date;
        this.idContacte       = idContacte;
        this.hasUnread        = hasUnread;
        this.sexe             = sexe;
        this.dateAnniversaire = dateAnniv;
        this.pays             = pays;
        this.ville            = ville;
        this.bio              = bio;
    }

    /**
     * Récupère le pseudonyme de l'interlocuteur de la discussion.
     *
     * @return La chaîne contenant le nom d'affichage.
     */
    public String  getPseudo() {
         return pseudo;
    }

    /**
     * Récupère le contenu textuel ou le résumé du dernier message de la conversation.
     *
     * @return L'extrait textuel du dernier message.
     */
    public String  getDernierMessage() {
        return dernierMessage;
    }

    /**
     * Récupère le repère temporel (date/heure) caractérisant le dernier événement de la discussion.
     *
     * @return La chaîne représentant le timestamp d'échange.
     */
    public String  getDate() {
        return date;
    }

    /**
     * Récupère l'identifiant public unique de l'interlocuteur ciblé.
     *
     * @return La chaîne technique représentant la clé du contact.
     */
    public String  getIdContacte() {
        return idContacte;
    }

    /**
     * Évalue si la discussion contient des éléments entrants non lus par l'utilisateur connecté.
     * <p>
     * <b>Indicateur UI :</b> Cet attribut permet à la couche graphique de conditionner
     * l'affichage d'un témoin visuel (tel qu'un point de notification rouge) sur l'élément de liste
     * pour attirer l'attention de l'utilisateur.
     * </p>
     *
     * @return {@code true} si la conversation présente un état non lu, {@code false} s'il est entièrement consulté.
     */
    public boolean hasUnread() {
        return hasUnread;
    }

    public String getSexe() { return sexe; }
    public String getDateAnniversaire() { return dateAnniversaire; }
    public String getPays() { return pays; }
    public String getVille() { return ville; }
    public String getBio() { return bio; }
}