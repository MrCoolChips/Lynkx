package com.lynkx.matchme.domain.model;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Modèle de domaine représentant un profil de correspondance éligible (Match) au sein de l'application Lynkx.
 * Cette classe encapsule l'identité publique, les attributs physiques, géographiques ainsi que la présentation 
 * textuelle d'un utilisateur sélectionné par les algorithmes de mise en relation.
 * <p>
 * Elle intègre une logique métier permettant de calculer dynamiquement l'âge d'un profil à partir de sa date 
 * de naissance sérialisée, évitant ainsi le stockage d'une valeur d'âge statique sujette à obsolescence.
 * </p>
 *
 * @author LYNKX Development Team
 */
public class Match {
    private String id_utilisateur;
    private String pseudo;
    private String photo;
    private String dateAnniversaire;
    private String sexe;
    private String pays;
    private String ville;
    private String texte;

    /**
     * Constructeur global initialisant les attributs d'un profil de correspondance.
     * Applique des mécanismes de sécurisation contre les valeurs {@code null} pour garantir la stabilité de l'affichage.
     *
     * @param id_utilisateur   L'identifiant public unique du profil (Match).
     * @param pseudo           Le pseudonyme d'affichage de l'utilisateur.
     * @param photo            La chaîne de caractères représentant l'encodage ou la référence de la photo de profil.
     * @param dateAnniversaire La date de naissance formattée selon la norme ISO {@code AAAA-MM-JJ}.
     * @param sexe             Le genre du profil (Valeurs attendues : M, F ou X).
     * @param pays             Le code pays de résidence sur 2 caractères (norme ISO 3166).
     * @param ville            Le nom de la ville de résidence.
     * @param texte            Le texte de présentation personnelle (biographie).
     */
    public Match(String id_utilisateur, String pseudo, String photo, String dateAnniversaire,
                 String sexe, String pays, String ville, String texte) {
        this.id_utilisateur   = id_utilisateur;
        this.pseudo           = pseudo;
        this.photo            = photo;
        this.dateAnniversaire = dateAnniversaire;
        this.sexe             = sexe != null ? sexe : "";
        this.pays             = pays != null ? pays : "";
        this.ville            = ville != null ? ville : "";
        this.texte            = texte != null ? texte : "";
    }

    /** @return L'identifiant public de l'utilisateur. */
    public String getId_utilisateur()  { return id_utilisateur; }

    /** @return Le pseudonyme de l'utilisateur. */
    public String getPseudo()          { return pseudo; }

    /** @return La référence ou le flux textuel de la photo. */
    public String getPhoto()           { return photo; }

    /** @return La date de naissance brute au format {@code AAAA-MM-JJ}. */
    public String getDateAnniversaire(){ return dateAnniversaire; }

    /** @return Le genre ou sexe du profil. */
    public String getSexe()            { return sexe; }

    /** @return Le code pays de l'utilisateur. */
    public String getPays()            { return pays; }

    /** @return La ville de résidence. */
    public String getVille()           { return ville; }

    /** @return La biographie de présentation. */
    public String getTexte()           { return texte; }

    /**
     * Calcule de façon dynamique l'âge exact de l'utilisateur en fonction de sa date de naissance 
     * et de la date système actuelle du périphérique.
     * <p>
     * <b>Algorithme chronologique :</b> La méthode effectue un parsing de la chaîne {@code dateAnniversaire} 
     * au format {@code yyyy-MM-dd}. Elle compare ensuite les composants temporels (année, jour de l'année) 
     * pour déduire l'âge révolu, en soustrayant une unité si l'anniversaire n'a pas encore été atteint 
     * au cours de l'année civile courante.
     * </p>
     *
     * @return L'âge entier de l'utilisateur exprimé en années, ou {@code 0} si la date est manquante, 
     * invalide ou impossible à analyser.
     */
    public int getAge() {
        if (dateAnniversaire == null || dateAnniversaire.isEmpty()) return 0;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.FRANCE);
            Date birthDate = sdf.parse(dateAnniversaire);
            if (birthDate == null) return 0;
            Calendar dob   = Calendar.getInstance();
            dob.setTime(birthDate);
            Calendar today = Calendar.getInstance();
            int age = today.get(Calendar.YEAR) - dob.get(Calendar.YEAR);
            if (today.get(Calendar.DAY_OF_YEAR) < dob.get(Calendar.DAY_OF_YEAR)) age--;
            return age;
        } catch (Exception e) {
            return 0;
        }
    }
}