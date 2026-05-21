package com.lynkx.matchme.data.repository;

import org.json.JSONObject;

import com.lynkx.matchme.data.remote.ProfilApi;
import com.lynkx.matchme.domain.model.AuthResult;
import com.lynkx.matchme.domain.repository.ProfilRepository;

/**
 * Implémentation concrète du référentiel dédié à la gestion du profil utilisateur basée sur le pattern <b>Repository</b>.
 * Cette classe assure la liaison entre la couche réseau (Remote API) et la couche métier (Domain), 
 * en convertissant les réponses du serveur liées aux modifications de profil en objets de domaine unifiés.
 *
 * @author LYNKX Development Team
 */
public class ProfilRepositoryImpl implements ProfilRepository {

    /**
     * Transmet les données de profil modifiées à la couche réseau et encapsule le résultat métier de l'opération.
     * <p>
     * <b>Programmation défensive :</b> Cette méthode vérifie rigoureusement la validité structurelle de la réponse 
     * réseau afin d'intercepter les chaînes vides, corrompues ou retournant textuellement la valeur {@code "null"} 
     * avant d'initier le processus de parsing JSON.
     * </p>
     *
     * @param idUser   Identifiant public unique de l'utilisateur connecté.
     * @param pseudo   Pseudonyme d'affichage mis à jour.
     * @param gender   Sexe ou genre configuré.
     * @param texte    Texte de présentation personnelle (biographie).
     * @param country  Code pays de résidence.
     * @param city     Nom de la ville de résidence.
     * @param phone    Numéro de téléphone.
     * @param loisirs  Chaîne formatée regroupant les centres d'intérêt.
     * @return Un objet {@link AuthResult} spécifiant le succès nominal ou l'échec de la mise à jour côté serveur.
     */
    @Override
    public AuthResult updateProfile(String idUser, String pseudo, String gender, String texte,
                                    String country, String city, String phone, String loisirs) {
        try {
            String json = ProfilApi.updateProfile(idUser, pseudo, gender, texte, country, city, phone, loisirs);

            // Validation de sécurité contre les réponses serveurs instables ou nulles
            if (json == null || json.trim().isEmpty() || json.trim().equalsIgnoreCase("null")) {
                return AuthResult.fail("Réponse serveur vide");
            }

            JSONObject res = new JSONObject(json);
            int agree = res.optInt("agree", 1);

            if (agree == 0) return AuthResult.ok(idUser);
            return AuthResult.fail("Échec mise à jour (agree=1)");

        } catch (Exception e) {
            e.printStackTrace();
            return AuthResult.fail("Erreur: " + e.getMessage());
        }
    }
}