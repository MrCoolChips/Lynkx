package com.lynkx.matchme.domain.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Entité maîtresse du domaine représentant un utilisateur au sein de l'écosystème Lynkx.
 * Cette classe encapsule l'identité numérique, les données d'authentification, les informations 
 * de contact ainsi que les préférences personnelles et centres d'intérêt de l'utilisateur connecté.
 * <p>
 * Elle fait office de pivot central pour les règles métier de mise en relation et de gestion de session.
 * </p>
 *
 * @author LYNKX Development Team
 */
public class Utilisateur {
    private int id;
    private String pseudo;
    private String email;
    private String sexe;
    private String dateAnniversaire;
    private String ville;
    private String pays;
    private String textePresentation;
    private String telephone;
    private List<String> loisirs;

    /**
     * Constructeur global permettant d'instancier une entité utilisateur complète.
     * Procède à la désérialisation immédiate des chaînes de caractères complexes lors de l'initialisation.
     *
     * @param id                L'identifiant numérique unique de l'utilisateur (Clé primaire système).
     * @param pseudo            Le pseudonyme d'affichage choisi.
     * @param email             L'adresse électronique de messagerie.
     * @param sexe              Le genre ou sexe configuré (H, F ou X).
     * @param dateAnniversaire  La date de naissance formatée.
     * @param ville             La ville de résidence.
     * @param pays              Le code pays au format ISO sur 2 caractères.
     * @param textePresentation La description personnelle ou biographie du profil.
     * @param telephone         Le numéro de téléphone associé au compte.
     * @param loisirsRaw        La chaîne de caractères brute des codes de loisirs, sérialisée par des points-virgules.
     */
    public Utilisateur(int id, String pseudo, String email, String sexe,
                       String dateAnniversaire, String ville, String pays,
                       String textePresentation, String telephone, String loisirsRaw) {
        this.id = id;
        this.pseudo = pseudo;
        this.email = email;
        this.sexe = sexe;
        this.dateAnniversaire = dateAnniversaire;
        this.ville = ville;
        this.pays = pays;
        this.textePresentation = textePresentation;
        this.telephone = telephone;
        this.loisirs = parseLoisirs(loisirsRaw);
    }

    /**
     * Analyse et convertit la chaîne de caractères brute des loisirs en une liste segmentée.
     * <p>
     * <b>Mécanisme de parsing :</b> Conformément aux spécifications techniques de l'infrastructure Lynkx, 
     * cette méthode découpe la chaîne en exploitant le délimiteur point-virgule ({@code ";"}), 
     * puis applique un nettoyage des espaces superflus (trimming) sur chaque jeton extrait.
     * </p>
     *
     * @param raw La chaîne brute contenant les codes ou libellés séparés par des ({@code ";"}).
     * @return Une {@link List} contenant les éléments individuels extraits, ou une liste vide si la source est invalide.
     */
    private List<String> parseLoisirs(String raw) {
        List<String> list = new ArrayList<>();
        if (raw != null && !raw.isEmpty()) {
            String[] parts = raw.split(";");
            for (String part : parts) {
                list.add(part.trim());
            }
        }
        return list;
    }

    /** @return L'identifiant numérique unique de l'utilisateur. */
    public int getId() { return id; }

    /** @return Le pseudonyme d'affichage. */
    public String getPseudo() { return pseudo; }

    /** @return L'adresse de courrier électronique. */
    public String getEmail() { return email; }

    /** @return Le genre ou sexe déclaré. */
    public String getSexe() { return sexe; }

    /** @return La date d'anniversaire de naissance. */
    public String getDateAnniversaire() { return dateAnniversaire; }

    /** @return La ville de résidence principale. */
    public String getVille() { return ville; }

    /** @return Le code pays ISO de résidence. */
    public String getPays() { return pays; }

    /** @return Le texte de présentation personnelle (biographie). */
    public String getTextePresentation() { return textePresentation; }

    /** @return Le numéro de téléphone de contact. */
    public String getTelephone() { return telephone; }

    /**
     * Récupère la liste structurée des loisirs de l'utilisateur.
     *
     * @return Une {@link List} de chaînes représentant les centres d'intérêt isolés.
     */
    public List<String> getLoisirs() { return loisirs; }
}