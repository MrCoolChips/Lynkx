package com.lynkx.matchme.domain.usecase.profil;

import com.lynkx.matchme.domain.model.AuthResult;
import com.lynkx.matchme.domain.repository.ProfilRepository;

/**
 * Cas d'utilisation (Use Case / Interactor) représentant le scénario métier de mise à jour du profil utilisateur.
 * Cette classe orchestre la logique métier nécessaire pour modifier les informations personnelles, logistiques 
 * et les préférences d'un utilisateur au sein de l'application Lynkx en sollicitant la couche d'abstraction des données.
 * <p>
 * Conformément aux principes de la Clean Architecture, ce composant isole l'exécution de la modification 
 * de toute contrainte technique liée à l'infrastructure et s'appuie sur l'injection de dépendances.
 * </p>
 *
 * @author LYNKX Development Team
 */
public class UpdateProfilUseCase {

    /**
     * Le contrat de référentiel injecté pour gérer les modifications de profil.
     */
    private final ProfilRepository repo;

    /**
     * Initialise le cas d'utilisation en injectant l'implémentation du référentiel requis.
     *
     * @param repo Le {@link ProfilRepository} encapsulant l'accès aux opérations de profil.
     */
    public UpdateProfilUseCase(ProfilRepository repo) {
        this.repo = repo;
    }

    /**
     * Déclenche l'exécution séquentielle du scénario métier de mise à jour du profil.
     * <p>
     * <b>Règle de persistance globale :</b> Cette méthode regroupe l'ensemble des attributs du profil 
     * afin de respecter la contrainte technique du serveur exigeant le renvoi systématique de toutes 
     * les valeurs non obligatoires lors d'une modification.
     * </p>
     *
     * @param idUser   L'identifiant public unique de l'utilisateur effectuant la modification.
     * @param pseudo   Le pseudonyme d'affichage mis à jour (longueur max. de 10 caractères).
     * @param gender   Le genre ou sexe configuré (Valeurs acceptées : H, F ou X).
     * @param texte    Le texte de présentation personnelle ou biographie (longueur max. de 200 caractères).
     * @param country  Le code ISO du pays de résidence sur 2 caractères.
     * @param city     Le nom de la ville de résidence (longueur max. de 30 caractères, format [A-Z]+espace).
     * @param phone    Le numéro de téléphone mis à jour (longueur max. de 20 caractères).
     * @param loisirs  La chaîne formatée regroupant les codes de centres d'intérêt séparés par des points-virgules.
     * @return Un objet {@link AuthResult} formalisant la réussite nominale de la mise à jour ou la nature de l'échec métier.
     */
    public AuthResult execute(String idUser, String pseudo, String gender, String texte, String country, String city, String phone, String loisirs) {
        return repo.updateProfile(idUser, pseudo, gender, texte, country, city, phone, loisirs);
    }
}