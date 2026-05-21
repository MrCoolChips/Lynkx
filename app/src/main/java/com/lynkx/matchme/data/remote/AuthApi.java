package com.lynkx.matchme.data.remote;

import org.json.JSONObject;

/**
 * Composant de la couche réseau (Remote) gérant l'authentification et l'inscription des utilisateurs.
 * Cette classe hérite de {@link HttpClient} et encapsule les appels HTTP vers les scripts PHP du serveur Lynkx.
 * <p>
 * Elle formule les requêtes sous forme de requêtes POST contenant des objets JSON structurés
 * conformément aux spécifications techniques de l'API Lynkx (Version du 19 mars 2026).
 * </p>
 *
 * @author LYNKX Development Team
 * @see HttpClient
 */
public class AuthApi extends HttpClient {

    /**
     * Effectue une requête d'authentification auprès du serveur.
     * Envoie les identifiants de l'utilisateur au script distant {@code LY-connexion.php}.
     *
     * @param email    L'adresse de courrier électronique de l'utilisateur (Chaîne de 60 caractères max).
     * @param password Le mot de passe associé au compte (Longueur comprise entre 8 et 20 caractères).
     * @return La réponse brute du serveur sous forme de chaîne JSON contenant l'état du succès ({@code agree}) 
     * et les données de profil associées si la connexion est établie.
     * @throws Exception Si une erreur réseau survient ou si la sérialisation JSON échoue.
     * @see <a href="https://www.nicolas-denis.net/lynkx/Scripts/LY-connexion.php">LY-connexion.php</a>
     */
    public static String login(String email, String password) throws Exception {
        String url = BASE + "LY-connexion.php";

        JSONObject body = new JSONObject();
        body.put("mail_user_4Wb3", email);
        body.put("pwd_user_x5X8", password);

        return postJson(url, body);
    }

    /**
     * Soumet une demande de création de compte au système distant.
     * Transmet les données d'inscription standardisées au script {@code LY-inscription3.php}.
     * <p>
     * <b>Attention :</b> Une fois l'inscription validée par le serveur, un e-mail de confirmation 
     * est automatiquement expédié à l'adresse fournie par l'utilisateur.
     * </p>
     *
     * @param email             L'adresse email unique de l'utilisateur (Max. 60 caractères).
     * @param password          Le mot de passe choisi (Max. 20 caractères).
     * @param birthday_ddmmyyyy La date de naissance formattée textuellement en {@code jj/mm/aaaa}.
     * @param langue2           Le code ISO de la langue de l'application sur 2 caractères (ex: {@code "fr"}). 
     * Utilisé pour localiser les communications serveurs.
     * @param pseudo            Le pseudonyme d'affichage choisi par l'utilisateur (Max. 10 caractères).
     * @return La réponse JSON du serveur indiquant si l'inscription a été acceptée ({@code agree = 0}) 
     * ou rejetée en cas d'email déjà existant ({@code agree = 1}), accompagnée de l'identifiant public unique.
     * @throws Exception Si le protocole HTTP échoue ou si le traitement des données est interrompu.
     * @see <a href="https://www.nicolas-denis.net/lynkx/Scripts/LY-inscription3.php">LY-inscription3.php</a>
     */
    public static String register(String email, String password, String birthday_ddmmyyyy, String langue2, String pseudo) throws Exception {

        String url = BASE + "LY-inscription3.php";

        JSONObject body = new JSONObject();
        body.put("mail_user_6T4e", email);
        body.put("pwd_user_55tF", password);
        body.put("birthday_user_Fj39", birthday_ddmmyyyy);
        body.put("langue_b35Q", langue2);
        body.put("pseudo_user_5vC7", pseudo);

        return postJson(url, body);
    }
}