package com.lynkx.matchme.data.remote;

import org.json.JSONObject;

/**
 * Component réseau dédié à la mise à jour et à la gestion des informations de profil utilisateur.
 * Cette classe hérite de HttpClient et interagit avec les scripts de modification de données
 * de l'infrastructure backend Lynkx.
 *
 * @author LYNKX Development Team
 */
public class ProfilApi extends HttpClient {

    /**
     * Transmet les modifications des données du profil utilisateur au serveur distant.
     * Communique directement avec le script LY-maj_profil4.php.
     * <p>
     * <b>Règle de gestion backend :</b> Hormis l'adresse e-mail et le mot de passe, toutes les autres 
     * valeurs non obligatoires doivent être renvoyées systématiquement à chaque appel pour éviter 
     * toute réinitialisation involontaire côté serveur.
     * </p>
     *
     * @param idUser   Identifiant public unique de l'utilisateur (Chaîne de 20 caractères max).
     * @param pseudo   Pseudonyme d'affichage choisi (Chaîne de 10 caractères max).
     * @param gender   Sexe de l'utilisateur sur 1 caractère (Valeurs acceptées : H, F ou X).
     * @param texte    Texte de présentation ou biographie personnelle (Longueur max. de 200 caractères).
     * @param country2 Code ISO du pays de résidence sur 2 caractères.
     * @param city     Nom de la ville de résidence (Chaîne de 30 caractères max, format attendu : [A-Z]+espace).
     * @param phone    Numéro de téléphone de l'utilisateur (Chaîne de 20 caractères max).
     * @param loisirs  Liste des centres d'intérêt (Jusqu'à 3 codes de loisirs maximum, séparés par des points-virgules ";").
     * @return La réponse brute du serveur au format JSON indiquant le succès (agree = 0) ou l'échec (agree = 1) de l'opération.
     * @throws Exception Si une défaillance réseau survient ou si la sérialisation de l'objet JSON échoue.
     */
    public static String updateProfile(
            String idUser,
            String pseudo,
            String gender,
            String texte,
            String country2,
            String city,
            String phone,
            String loisirs
    ) throws Exception {

        String url = BASE + "LY-maj_profil4.php";

        JSONObject body = new JSONObject();
        body.put("id_user_Yd39", idUser);
        body.put("pseudo_user_AFJQ", pseudo);
        body.put("gender_user_57Tu", gender);
        body.put("texte_iZ55", texte);
        body.put("country_user_7T2p", country2);
        body.put("city_user_G5s6", city);
        body.put("num_user_c67V", phone);
        body.put("loisirs_4yt2", loisirs);

        return postJson(url, body);
    }
}