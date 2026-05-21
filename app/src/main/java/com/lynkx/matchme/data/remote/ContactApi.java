package com.lynkx.matchme.data.remote;

import org.json.JSONObject;

/**
 * Composant réseau gérant l'ensemble des interactions et des flux d'échanges entre les utilisateurs.
 * Cette classe fournit les méthodes nécessaires pour communiquer avec les scripts PHP distants
 * de l'écosystème Lynkx, notamment pour la messagerie, la gestion des contacts et le traitement des invitations.
 * <p>
 * Les spécifications intègrent les contraintes techniques du protocole réseau Lynkx (Version du 19 mars 2026).
 * </p>
 *
 * @author LYNKX Development Team
 * @version 1.0
 * @since 2026-05
 * @see HttpClient
 */
public class ContactApi extends HttpClient {

    /**
     * Gère l'envoi d'un message textuel ou la validation d'une prise de contact (acceptation ou refus).
     * Communique directement avec le script central {@code LY-echanges.php}.
     *
     * @param idUser        Identifiant public unique de l'utilisateur émetteur A (Chaîne de 20 c. max).
     * @param idContacte    Identifiant numérique de l'utilisateur ciblé B.
     * @param message       Contenu textuel du message à transmettre (Longueur maximale de 200 caractères).
     * @param accordContact Indicateur d'accord pour la prise de contact : {@code 0} pour un accord (accepter/envoyer), {@code 1} pour un désaccord (refuser).
     * @return La réponse brute du serveur au format JSON contenant les statuts d'approbation ({@code agree}) et les derniers messages synchronisés.
     * @throws Exception Si une défaillance réseau survient ou si l'encapsulation JSON est interrompue.
     * @see <a href="https://www.nicolas-denis.net/lynkx/Scripts/LY-echanges.php">LY-echanges.php</a>
     */
    public static String handleExchange(String idUser,
                                        int idContacte,
                                        String message,
                                        int accordContact) throws Exception {
        String url = BASE + "LY-echanges.php";

        JSONObject body = new JSONObject();
        body.put("id_user_b5X6",         idUser);
        body.put("id_contacte_5Jv3",     idContacte);
        body.put("texte_6eB8",           message);
        body.put("accordContact_5g6T",   accordContact); 
        body.put("proposIncorrects_5Wq7", 1);            // 1 = État nominal, pas de signalement de contenu incorrect 
        body.put("blocage_69Dv",          1);            // 1 = État nominal, pas de demande de blocage 
        body.put("supprimeContact_n9J9",  1);            // 1 = État nominal, pas de demande de suppression 

        return postJson(url, body);
    }

    /**
     * Récupère la liste exhaustive des contacts confirmés (validés mutuellement) de l'utilisateur connecté.
     * Interroge le script serveur {@code LY-rech_liste_contacts.php}.
     *
     * @param idUser Identifiant unique de l'utilisateur demandeur (Chaîne de 20 c. max).
     * @return Une chaîne JSON structurée contenant le code de retour ({@code agree}) et un tableau d'objets contacts 
     * incluant les métadonnées (pseudo, sexe, dernier texte reçu, localisation).
     * @throws Exception En cas d'erreur de communication HTTP.
     * @see <a href="https://www.nicolas-denis.net/lynkx/Scripts/LY-rech_liste_contacts.php">LY-rech_liste_contacts.php</a>
     */
    public static String getContactList(String idUser) throws Exception {
        String url = BASE + "LY-rech_liste_contacts.php";

        JSONObject body = new JSONObject();
        body.put("id_user_b62W", idUser);
        return postJson(url, body);
    }

    /**
     * Récupère la liste des demandes de contact entrantes qui sont actuellement en attente d'approbation.
     * Interroge le script serveur {@code LY-rech_liste_dem_contact.php}.
     *
     * @param idUser Identifiant unique de l'utilisateur destinataire des demandes.
     * @return Un flux de données JSON contenant le tableau des requêtes pendantes, le profil des demandeurs 
     * (pseudo, âge calculable via la date d'anniversaire, ville, pays).
     * @throws Exception Si la passerelle réseau échoue.
     * @see <a href="https://www.nicolas-denis.net/lynkx/Scripts/LY-rech_liste_dem_contact.php">LY-rech_liste_dem_contact.php</a>
     */
    public static String getContactRequests(String idUser) throws Exception {
        String url = BASE + "LY-rech_liste_dem_contact.php";

        JSONObject body = new JSONObject();
        body.put("id_user_gC23", idUser);
        return postJson(url, body);
    }

    /**
     * Émet une directive de blocage définitif à l'encontre d'un utilisateur tiers.
     * Cette action modifie les droits d'accès mutuels via le script {@code LY-echanges.php}.
     *
     * @param idUser     L'identifiant de l'utilisateur initiant le blocage (A).
     * @param idContacte L'identifiant de l'utilisateur à bloquer (B).
     * @return La réponse JSON du serveur validant l'application du filtre de blocage.
     * @throws Exception Si la transmission de la requête échoue.
     */
    public static String blockContact(String idUser, int idContacte) throws Exception {
        String url = BASE + "LY-echanges.php";

        JSONObject body = new JSONObject();
        body.put("id_user_b5X6",          idUser);
        body.put("id_contacte_5Jv3",      idContacte);
        body.put("texte_6eB8",            "");
        body.put("accordContact_5g6T",    0);
        body.put("proposIncorrects_5Wq7", 1);
        body.put("blocage_69Dv",          0);            // 0 = Demande explicite de blocage de l'interlocuteur 
        body.put("supprimeContact_n9J9",  1);
        return postJson(url, body);
    }

    /**
     * Annule ou révoque une relation de contact existante ou une demande émise par l'utilisateur.
     * Force la rupture de la liaison dans la base de données via {@code LY-echanges.php}.
     *
     * @param idUser     L'identifiant de l'utilisateur qui révoque la relation.
     * @param idContacte L'identifiant de l'utilisateur à dissocier.
     * @return La chaîne JSON confirmant la désolidarisation des deux profils.
     * @throws Exception Si l'appel réseau est interrompu.
     */
    public static String withdrawRequest(String idUser, int idContacte) throws Exception {
        String url = BASE + "LY-echanges.php";

        JSONObject body = new JSONObject();
        body.put("id_user_b5X6",          idUser);
        body.put("id_contacte_5Jv3",      idContacte);
        body.put("texte_6eB8",            "");
        body.put("accordContact_5g6T",    0);
        body.put("proposIncorrects_5Wq7", 1);
        body.put("blocage_69Dv",          1);
        body.put("supprimeContact_n9J9",  0);            // 0 = Demande explicite de suppression du contact 
        return postJson(url, body);
    }
}