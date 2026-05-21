package com.lynkx.matchme.data.repository;

import org.json.JSONObject;
import com.lynkx.matchme.data.remote.AuthApi;
import com.lynkx.matchme.domain.model.AuthResult;
import com.lynkx.matchme.domain.repository.AuthRepository;

/**
 * Implémentation concrète du référentiel d'authentification basée sur le pattern <b>Repository</b>.
 * Cette classe fait le pont entre la couche réseau de données (Remote API) et la couche métier (Domain).
 * Elle orchestre la conversion et le reformatage des flux bruts du serveur en objets de domaine métier.
 *
 * @author LYNKX Development Team
 */
public class AuthRepositoryImpl implements AuthRepository {

    /**
     * Traite l'inscription d'un nouvel utilisateur en sollicitant l'API distante et en convertissant la réponse.
     * <p>
     * <b>Algorithme d'extraction :</b> Pour pallier les éventuels résidus de logs ou de balises HTML injectés 
     * par le serveur, cette méthode isole dynamiquement la chaîne JSON en extrayant strictement les caractères 
     * compris entre la première accolade ouvrante et la dernière accolade fermante.
     * </p>
     *
     * @param email    L'adresse de courrier électronique de l'utilisateur.
     * @param pass     Le mot de passe associé au compte.
     * @param birthday La date de naissance au format textuel standard.
     * @param langue   Le code de la langue de l'application sur 2 caractères.
     * @param pseudo   Le pseudonyme d'affichage choisi.
     * @return Une instance de {@link AuthResult} encapsulant le succès de l'opération avec l'identifiant 
     * généré, ou l'échec accompagné d'un message d'erreur explicite rédigé selon les règles métier.
     */
    @Override
    public AuthResult register(String email, String pass, String birthday, String langue, String pseudo) {
        try {
            String response = AuthApi.register(email, pass, birthday, langue, pseudo);
            if (response == null || response.trim().isEmpty()) return AuthResult.fail("Serveur muet");

            // Isolation et extraction du bloc JSON brut sécurisé
            String jsonClean = response.substring(response.indexOf("{"), response.lastIndexOf("}") + 1);
            JSONObject res = new JSONObject(jsonClean);

            int agree = res.optInt("agree", -1);

            if (agree == 0) {
                String idUser = res.optString("id_user");
                return AuthResult.ok(idUser);
            } else if (agree == 1) {
                return AuthResult.fail("Cette adresse mail est déjà utilisée.");
            } else {
                return AuthResult.fail("Échec de l'inscription (Code " + agree + ")");
            }
        } catch (Exception e) {
            return AuthResult.fail("Réponse serveur invalide. Vérifiez si le mail n'existe pas déjà.");
        }
    }
}