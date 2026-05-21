package com.lynkx.matchme.domain.repository;

import com.lynkx.matchme.domain.model.AuthResult;

/**
 * Interface de référentiel définissant le contrat d'abstraction pour la gestion et la modification du profil.
 * Conformément aux principes de l'architecture propre (Clean Architecture), ce composant découple 
 * les cas d'utilisation (Use Cases) métier des détails d'implémentation liés à l'infrastructure réseau ou au stockage.
 *
 * @author LYNKX Development Team
 */
public interface ProfilRepository {

    /**
     * Formule le contrat métier requis pour mettre à jour l'intégralité des informations d'un profil utilisateur.
     * <p>
     * L'implémentation concrète de cette méthode aura la charge de valider les contraintes de format, 
     * de transmettre les structures de données à la couche d'accès réseau et de sémantiser le retour du serveur.
     * </p>
     *
     * @param idUser   L'identifiant public unique de l'utilisateur concerné.
     * @param pseudo   Le nouveau pseudonyme d'affichage choisi.
     * @param gender   Le genre ou sexe configuré (valeurs attendues : H, F ou X).
     * @param texte    Le texte de présentation personnelle ou biographie révisée.
     * @param country  Le code ISO du pays de résidence sur 2 caractères.
     * @param city     Le nom de la ville de résidence principale.
     * @param phone    Le numéro de téléphone mis à jour.
     * @param loisirs  La chaîne formatée représentant les codes des centres d'intérêt sérialisés.
     * @return Un objet {@link AuthResult} qualifiant sémantiquement le succès nominal de la mise à jour ou l'échec métier.
     */
    AuthResult updateProfile(String idUser, String pseudo, String gender, String texte, String country, String city, String phone, String loisirs);
}