package com.lynkx.matchme.domain.model;

/**
 * Modèle de domaine représentant le résultat encapsulé d'une opération système ou réseau (Pattern Result Wrapper).
 * Cette classe immuable centralise le statut de succès, les identifiants générés, les messages d'erreur 
 * métier, ainsi que les éventuelles données de synchronisation textuelle retournées par l'infrastructure.
 * <p>
 * L'immuabilité absolue de ses attributs ({@code public final}) garantit l'intégrité des données 
 * lors de leur transit à travers les différentes couches architecturales de l'application.
 * </p>
 *
 * @author LYNKX Development Team
 */
public class AuthResult {

    /**
     * Indicateur de réussite logique de l'opération ({@code true} si l'action a réussi, {@code false} sinon).
     */
    public final boolean success;

    /**
     * Identifiant public unique de l'utilisateur associé à l'opération. 
     * Retourne une chaîne vide en cas d'échec.
     */
    public final String  idUser;

    /**
     * Message d'information ou libellé de l'erreur explicite destiné à être interprété par la vue.
     */
    public final String  message;

    /**
     * Dernier contenu textuel synchronisé provenant de l'interlocuteur (spécifique aux flux de messagerie).
     * Garanti sans valeur {@code null}.
     */
    public final String  texteContacte;

    /**
     * Constructeur maître initialisant l'intégralité des attributs de l'état du résultat.
     * Applique une politique de sécurité de substitution pour interdire l'affectation de valeurs {@code null}.
     *
     * @param success       Le statut de succès.
     * @param idUser        L'identifiant de l'utilisateur.
     * @param message       Le message ou code d'erreur associé.
     * @param texteContacte Le texte de l'échange synchronisé.
     */
    public AuthResult(boolean success, String idUser, String message, String texteContacte) {
        this.success       = success;
        this.idUser        = idUser;
        this.message       = message;
        this.texteContacte = texteContacte != null ? texteContacte : "";
    }

    /**
     * Constructeur secondaire d'arité réduite, redirigeant vers le constructeur maître 
     * avec une initialisation à vide pour le texte de contact.
     *
     * @param success Le statut de succès.
     * @param idUser  L'identifiant de l'utilisateur.
     * @param message Le message associé.
     */
    public AuthResult(boolean success, String idUser, String message) {
        this(success, idUser, message, "");
    }

    /**
     * Méthode de fabrique statique (Static Factory Method) pour instancier un résultat 
     * de succès standard sans payload textuel additionnel.
     *
     * @param idUser L'identifiant de l'utilisateur authentifié ou traité.
     * @return Une instance immuable de {@link AuthResult} qualifiant un succès opérationnel.
     */
    public static AuthResult ok(String idUser) {
        return new AuthResult(true, idUser, "OK", "");
    }

    /**
     * Méthode de fabrique statique pour instancier un résultat de succès spécifiquement 
     * lié à l'envoi d'un message, incluant le texte de synchronisation retourné.
     *
     * @param idUser        L'identifiant unique de l'utilisateur.
     * @param texteContacte Le dernier message retourné par le destinataire (ex: champ texte_contacte de l'API).
     * @return Une instance immuable de {@link AuthResult} contenant la charge utile de messagerie.
     */
    public static AuthResult okSend(String idUser, String texteContacte) {
        return new AuthResult(true, idUser, "OK", texteContacte);
    }

    /**
     * Méthode de fabrique statique pour formaliser un échec applicatif ou une interruption réseau.
     *
     * @param msg Le message d'erreur décrivant l'anomalie rencontrée.
     * @return Une instance immuable de {@link AuthResult} configurée à l'état d'échec.
     */
    public static AuthResult fail(String msg) {
        return new AuthResult(false, "", msg, "");
    }
}