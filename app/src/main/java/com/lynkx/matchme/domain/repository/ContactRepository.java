package com.lynkx.matchme.domain.repository;

import com.lynkx.matchme.domain.model.AuthResult;

import org.json.JSONObject;

import java.util.List;

/**
 * Interface de référentiel définissant le contrat d'abstraction pour la gestion des contacts et des échanges.
 * Selon les principes de la Clean Architecture, ce composant formule les exigences métier liées 
 * à la messagerie, aux invitations, aux blocages et à la récupération des listes relationnelles, 
 * en découplant totalement le domaine des infrastructures techniques de stockage ou de réseau.
 *
 * @author LYNKX Development Team
 */
public interface ContactRepository {

    /**
     * Traite un échange générique d'interaction entre deux utilisateurs (message ou décision).
     *
     * @param idUser     L'identifiant unique de l'utilisateur émetteur.
     * @param idContacte L'identifiant numérique de l'interlocuteur cible.
     * @param message    Le contenu textuel du message associé à l'action.
     * @param accord     Le code d'approbation ou de statut de la liaison.
     * @return Un objet {@link AuthResult} qualifiant sémantiquement le succès ou l'échec de l'action.
     */
    AuthResult handleExchange(String idUser, int idContacte, String message, int accord);

    /**
     * Enregistre la réponse formelle (acceptation ou refus) à una demande de contact entrante.
     *
     * @param idUser     L'identifiant unique de l'utilisateur qui répond à l'invitation.
     * @param idContacte L'identifiant numérique du demandeur initial.
     * @param accept     {@code true} pour accepter et valider la relation, {@code false} pour la rejeter.
     * @return Le résultat de la transition d'état sous forme d'{@link AuthResult}.
     */
    AuthResult respondToRequest(String idUser, int idContacte, boolean accept);

    /**
     * Récupère la liste exhaustive des contacts confirmés et mutuellement validés pour un utilisateur donné.
     *
     * @param idUser L'identifiant unique de l'utilisateur demandeur.
     * @return Une {@link List} d'objets {@link JSONObject} représentant les profils des contacts connectés.
     */
    public List<JSONObject> getContactList(String idUser);

    /**
     * Récupère la liste des demandes de contact entrantes actuellement en attente d'approbation.
     *
     * @param idUser L'identifiant unique de l'utilisateur destinataire des invitations.
     * @return Une {@link List} d'objets {@link JSONObject} encapsulant les requêtes pendantes et le profil des émetteurs.
     */
    public List<JSONObject> getContactRequests(String idUser);

    /**
     * Expédie un message textuel individuel au sein d'un canal de discussion bilatéral actif.
     *
     * @param idUser     L'identifiant unique de l'utilisateur émetteur.
     * @param idContacte L'identifiant numérique du destinataire.
     * @param message    Le corps textuel du message à acheminer.
     * @return Un {@link AuthResult} confirmant la transmission et la synchronisation de l'échange.
     */
    public AuthResult sendMessage(String idUser, int idContacte, String message);

    /**
     * Applique une restriction ou un blocage définitif à l'encontre d'un utilisateur tiers.
     *
     * @param idUser     L'identifiant de l'utilisateur qui initie le blocage.
     * @param idContacte L'identifiant du contact à restreindre ou bannir des flux.
     * @return Un {@link AuthResult} spécifiant la validation de la directive de blocage.
     */
    public AuthResult blockContact(String idUser, int idContacte);
}