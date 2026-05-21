package com.lynkx.matchme.data.local;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Gestionnaire centralisé de la session utilisateur et des données de profil pour l'application Lynkx.
 * Cette classe encapsule l'accès aux {@link SharedPreferences} afin de stocker, modifier 
 * et purger l'état d'authentification ainsi que les préférences personnelles de l'utilisateur connecté.
 * <p>
 * Elle fournit des mécanismes de lecture/écriture synchronisés et asynchrones (via {@code apply()})
 * pour garantir la réactivité de l'interface utilisateur.
 * </p>
 *
 * @author LYNKX Development Team
 * @version 1.0
 * @since 2026-05
 */
public class SessionManager {

    /** Nom du fichier de préférences partagées. */
    public static final String PREFS = "prefs";

    /** Clé technique pour l'identifiant de l'utilisateur. */
    public static final String KEY_ID_USER = "id_user";

    /** Clé technique pour l'adresse email de l'utilisateur. */
    public static final String KEY_EMAIL = "email";

    /** Clé technique pour le pseudonyme de l'utilisateur. */
    public static final String KEY_PSEUDO = "pseudo_user";

    /** Clé technique pour le genre de l'utilisateur. */
    public static final String KEY_GENDER = "gender";

    /** Clé technique pour la ville de résidence. */
    public static final String KEY_CITY = "city";

    /** Clé technique pour le pays de résidence. */
    public static final String KEY_COUNTRY = "country";

    /** Clé technique pour la date de naissance. */
    public static final String KEY_BIRTHDAY = "birthday";

    /** --- AJOUTS RÉCENTS SELON DOC TECHNIQUE --- */
    /** Clé technique pour la description textuelle du profil (biographie). */
    public static final String KEY_TEXTE = "texte";

    /** Clé technique pour les loisirs et centres d'intérêt sérialisés. */
    public static final String KEY_LOISIRS = "loisirs";

    /** Clé technique pour le numéro de téléphone. */
    public static final String KEY_PHONE = "phone";

    /** Instance interne des SharedPreferences Android. */
    public final SharedPreferences prefs;

    /**
     * Initialise le gestionnaire de session en mode privé.
     * Les données persistées ne seront accessibles que par l'application appelante.
     *
     * @param ctx Le contexte Android permettant d'ouvrir les préférences partagées.
     */
    public SessionManager(Context ctx) {
        prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /**
     * Enregistre l'intégralité des informations de session et de profil lors d'une connexion complète.
     *
     * @param id       L'identifiant unique de l'utilisateur.
     * @param email    L'adresse électronique.
     * @param pseudo   Le pseudonyme d'affichage.
     * @param gender   Le genre.
     * @param city     La ville.
     * @param country  Le pays.
     * @param birthday La date de naissance.
     * @param texte    La biographie.
     * @param loisirs  Les centres d'intérêt.
     * @param phone    Le numéro de téléphone.
     */
    public void saveFullSession(String id, String email, String pseudo, String gender,
                                String city, String country, String birthday,
                                String texte, String loisirs, String phone) {
        prefs.edit()
                .putString(KEY_ID_USER, id)
                .putString(KEY_EMAIL, email)
                .putString(KEY_PSEUDO, pseudo)
                .putString(KEY_GENDER, gender)
                .putString(KEY_CITY, city)
                .putString(KEY_COUNTRY, country)
                .putString(KEY_BIRTHDAY, birthday)
                .putString(KEY_TEXTE, texte)
                .putString(KEY_LOISIRS, loisirs)
                .putString(KEY_PHONE, phone)
                .apply();
    }

    /**
     * Persiste une session restreinte contenant uniquement les jetons d'identification de base.
     *
     * @param idUser L'identifiant de l'utilisateur.
     * @param email  L'adresse email de l'utilisateur.
     */
    public void saveSession(String idUser, String email) {
        prefs.edit()
                .putString(KEY_ID_USER, idUser)
                .putString(KEY_EMAIL, email)
                .apply();
    }

    /**
     * Met à jour l'identifiant de l'utilisateur connecté.
     * @param idUser Le nouvel identifiant.
     */
    public void saveIdUser(String idUser) {
        prefs.edit().putString(KEY_ID_USER, idUser).apply();
    }

    /**
     * Met à jour l'adresse email de l'utilisateur.
     * @param email La nouvelle adresse de courrier électronique.
     */
    public void saveEmail(String email) {
        prefs.edit().putString(KEY_EMAIL, email).apply();
    }

    /**
     * Récupère l'identifiant unique de l'utilisateur actuellement authentifié.
     *
     * @return L'identifiant stocké, ou {@code null} si aucune session n'est active.
     */
    public String getIdUser() {
        return prefs.getString(KEY_ID_USER, null);
    }

    /**
     * Récupère l'adresse email de l'utilisateur de la session courante.
     *
     * @return L'adresse email, ou {@code null} si elle n'a pas été renseignée.
     */
    public String getEmail() {
        return prefs.getString(KEY_EMAIL, null);
    }

    /**
     * Enregistre le pseudonyme de l'utilisateur.
     * @param pseudo Le pseudonyme à persister.
     */
    public void savePseudo(String pseudo) {
        prefs.edit().putString(KEY_PSEUDO, pseudo).apply();
    }

    /**
     * Récupère le pseudonyme de l'utilisateur.
     *
     * @return Le pseudonyme stocké, ou la valeur par défaut {@code "User"}.
     */
    public String getPseudo() {
        return prefs.getString(KEY_PSEUDO, "User");
    }

    /** @return Le genre de l'utilisateur ou {@code "H"} par défaut. */
    public String getGender() { return prefs.getString(KEY_GENDER, "H"); }

    /** @return La ville de l'utilisateur ou une chaîne vide par défaut. */
    public String getCity() { return prefs.getString(KEY_CITY, ""); }

    /** @return Le code pays de l'utilisateur ou {@code "FR"} par défaut. */
    public String getCountry() { return prefs.getString(KEY_COUNTRY, "FR"); }

    /** @return La date de naissance configurée. */
    public String getBirthday() { return prefs.getString(KEY_BIRTHDAY, ""); }

    /** @return La description textuelle du profil (biographie). */
    public String getTexte() { return prefs.getString(KEY_TEXTE, ""); }

    /** @return La chaîne représentant les loisirs de l'utilisateur. */
    public String getLoisirs() { return prefs.getString(KEY_LOISIRS, ""); }

    /** @return Le numéro de téléphone de l'utilisateur. */
    public String getPhone() { return prefs.getString(KEY_PHONE, ""); }

    public void saveGender(String gender) { prefs.edit().putString(KEY_GENDER, gender).apply(); }
    public void saveCity(String city) { prefs.edit().putString(KEY_CITY, city).apply(); }
    public void saveCountry(String country) { prefs.edit().putString(KEY_COUNTRY, country).apply(); }
    public void saveBirthday(String birthday) { prefs.edit().putString(KEY_BIRTHDAY, birthday).apply(); }
    public void saveTexte(String texte) { prefs.edit().putString(KEY_TEXTE, texte).apply(); }
    public void saveLoisirs(String loisirs) { prefs.edit().putString(KEY_LOISIRS, loisirs).apply(); }

    /**
     * Met à jour de façon groupée les informations publiques du profil utilisateur.
     * Applique une protection contre les valeurs {@code null} en les remplaçant par des chaînes vides.
     *
     * @param gender  Le genre ou sexe de l'utilisateur.
     * @param country Le pays de résidence.
     * @param city    La ville de résidence.
     * @param texte   Le texte de présentation (biographie).
     * @param loisirs Les centres d'intérêt.
     */
    public void saveProfileData(String gender, String country, String city,
                                String texte, String loisirs) {
        prefs.edit()
                .putString(KEY_GENDER,  gender  != null ? gender  : "")
                .putString(KEY_COUNTRY, country != null ? country : "")
                .putString(KEY_CITY,    city    != null ? city    : "")
                .putString(KEY_TEXTE,   texte   != null ? texte   : "")
                .putString(KEY_LOISIRS, loisirs != null ? loisirs : "")
                .apply();
    }

    /**
     * Purge complètement l'intégralité des données du fichier SharedPreferences.
     * Généralement invoqué lors de la déconnexion de l'utilisateur (Logout) pour invalider l'état global.
     */
    public void clear() {
        prefs.edit().clear().apply();
    }
}