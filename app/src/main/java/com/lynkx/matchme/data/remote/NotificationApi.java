package com.lynkx.matchme.data.remote;

import org.json.JSONObject;

/**
 * Composant de la couche réseau dédié à la récupération des notifications de l'utilisateur.
 * Cette classe hérite de HttpClient et interagit avec le système de synchronisation d'état
 * à distance pour informer l'application des nouveaux événements en attente.
 *
 * @author LYNKX Development Team
 */
public class NotificationApi extends HttpClient {

    /**
     * Récupère la liste des notifications actives associées à l'utilisateur connecté.
     * Interroge directement le script serveur LY-rech_notifications.php.
     * <p>
     * <b>Règle de gestion critique :</b> Après leur récupération réussie par l'application, 
     * les notifications sont immédiatement et définitivement supprimées du serveur. Il incombe 
     * donc à la couche applicative client de les traiter et de les persister localement de manière sécurisée.
     * </p>
     *
     * @param idUser Identifiant public unique de l'utilisateur concerné (Chaîne de 20 caractères max).
     * @return La réponse brute du serveur au format JSON contenant le code de validation (agree : 0 si des notifications 
     * sont présentes, 1 sinon) et le tableau des notifications indexées par type (ex: 2 pour un nouveau message, 
     * 6 pour une nouvelle demande de contact).
     * @throws Exception Si un incident réseau survient ou si la construction de l'objet JSON échoue.
     */
    public static String getNotifications(String idUser) throws Exception {
        String url = BASE + "LY-rech_notifications.php";
        JSONObject body = new JSONObject();
        body.put("id_user_22yA", idUser);
        return postJson(url, body);
    }
}