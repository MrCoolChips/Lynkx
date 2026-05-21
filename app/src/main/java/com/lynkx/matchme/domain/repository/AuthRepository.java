package com.lynkx.matchme.domain.repository;

import com.lynkx.matchme.domain.model.AuthResult;

/**
 * Interface de référentiel définissant le contrat d'abstraction pour les opérations d'authentification.
 * Selon les principes de l'architecture propre (Clean Architecture), cette interface isole la logique métier
 * des détails techniques de l'implémentation des sources de données (couche Data/Remote).
 *
 * @author LYNKX Development Team
 */
public interface AuthRepository {

    /**
     * Formule le contrat métier pour l'inscription d'un nouvel utilisateur dans le système.
     * l'implémentation concrète de cette méthode sera chargée de transmettre ces paramètres à l'infrastructure 
     * réseau et de formater la réponse sous forme d'un résultat standardisé.
     *
     * @param email              L'adresse de courrier électronique unique de l'utilisateur.
     * @param password           Le mot de passe choisi pour sécuriser le compte.
     * @param birthdayDdMmYyyy   La date de naissance de l'utilisateur formatée en jj/mm/aaaa.
     * @param langue             Le code ISO de la langue de l'application sur 2 caractères.
     * @param pseudo             Le pseudonyme d'affichage choisi par l'utilisateur.
     * @return Un objet {@link AuthResult} encapsulant le succès de la création de compte ou l'échec métier associé.
     */
    AuthResult register(String email, String password, String birthdayDdMmYyyy, String langue, String pseudo);
}