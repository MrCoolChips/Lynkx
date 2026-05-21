package com.lynkx.matchme.domain.usecase.auth;

import com.lynkx.matchme.domain.model.AuthResult;
import com.lynkx.matchme.domain.repository.AuthRepository;

/**
 * Cas d'utilisation (Use Case / Interactor) représentant le scénario métier de création de compte.
 * Cette classe orchestre la logique métier indispensable pour inscrire un nouvel utilisateur 
 * au sein de l'application Lynkx en sollicitant la couche d'abstraction des données.
 * <p>
 * Conformément aux préceptes de la Clean Architecture, ce composant est purement orienté métier, 
 * indépendant de tout framework, et s'appuie sur l'injection de dépendances pour interagir 
 * avec les couches externes.
 * </p>
 *
 * @author LYNKX Development Team
 */
public class RegisterUseCase {

    /**
     * Le contrat de référentiel injecté pour exécuter les opérations d'authentification.
     */
    private final AuthRepository repo;

    /**
     * Initialise le cas d'utilisation en injectant l'implémentation du référentiel requis.
     *
     * @param repo Le {@link AuthRepository} encapsulant l'accès aux données d'authentification.
     */
    public RegisterUseCase(AuthRepository repo) {
        this.repo = repo;
    }

    /**
     * Déclenche l'exécution séquentielle du scénario métier d'inscription.
     * <p>
     * Bu méthode valide l'intention d'inscription en transmettant les paramètres requis au référentiel 
     * et retourne directement le résultat sémantisé sous forme d'objet domaine.
     * </p>
     *
     * @param email    L'adresse de courrier électronique soumise par le candidat.
     * @param pass     Le mot de passe brute choisi pour sécuriser l'accès.
     * @param birthday La date de naissance au format textuel standard de l'application.
     * @param langue   Le code ISO représentant la langue locale détectée sur le périphérique.
     * @param pseudo   Le pseudonyme d'affichage public revendiqué par l'utilisateur.
     * @return Un objet {@link AuthResult} formalisant la réussite de l'enregistrement ou la nature de l'échec métier.
     */
    public AuthResult execute(String email, String pass, String birthday, String langue, String pseudo) {
        return repo.register(email, pass, birthday, langue, pseudo);
    }
}