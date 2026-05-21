package com.lynkx.matchme.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Gestionnaire de stockage local pour la persistance des profils d'utilisateurs refusés.
 * Cette classe implémente le pattern <b>Singleton</b> et s'appuie sur {@link SharedPreferences}
 * pour mémoriser les identifiants exclus, évitant ainsi de réafficher les mêmes profils 
 * lors des sessions de correspondance (matching) ultérieures.
 * <p>
 * Les données sont cloisonnées par identifiant utilisateur afin de supporter le multi-compte 
 * de manière isolée et sécurisée sur le même appareil.
 * </p>
 *
 * @author LYNKX Development Team
 * @version 1.0
 * @since 2026-05
 */
public class RefusedContactStore {

    private static final String PREFS_NAME = "refused_contacts_prefs";
    private static final String KEY_PREFIX = "refused_";

    private static RefusedContactStore instance;
    private final SharedPreferences prefs;

    /**
     * Constructeur privé initialisant le fichier de préférences partagées Android.
     * Utilise le contexte global de l'application ({@code getApplicationContext()}) 
     * afin de prévenir les fuites de mémoire potentielles liées au cycle de vie des Activités.
     *
     * @param ctx Le contexte Android permettant d'accéder au stockage persistant.
     */
    private RefusedContactStore(Context ctx) {
        prefs = ctx.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Fournit l'accès à l'instance unique et synchronisée (thread-safe) du gestionnaire de refus.
     *
     * @param ctx Le contexte Android requis pour l'initialisation initiale.
     * @return L'instance unique de {@link RefusedContactStore}.
     */
    public static synchronized RefusedContactStore getInstance(Context ctx) {
        if (instance == null) instance = new RefusedContactStore(ctx);
        return instance;
    }

    /**
     * Génère dynamiquement une clé de hachage unique pour le stockage SharedPreferences
     * basée sur l'identifiant de l'utilisateur connecté.
     * En l'absence d'identifiant, une clé de repli nominale {@code "anon"} est attribuée.
     *
     * @param myUserId L'identifiant unique de l'utilisateur actuellement connecté.
     * @return La chaîne de caractères représentant la clé technique de stockage.
     */
    private String key(String myUserId) {
        return KEY_PREFIX + (myUserId != null ? myUserId : "anon");
    }

    /**
     * Ajoute un nouvel identifiant de contact à la liste d'exclusion de l'utilisateur connecté.
     * Cette opération duplique l'ensemble existant pour éviter de muter directement le conteneur asynchrone.
     *
     * @param myUserId  L'identifiant unique de l'utilisateur courant.
     * @param refusedId L'identifiant du contact à exclure définitivement des suggestions.
     */
    public void add(String myUserId, String refusedId) {
        Set<String> set = new HashSet<>(getAll(myUserId));
        set.add(refusedId);
        prefs.edit().putStringSet(key(myUserId), set).apply();
    }

    /**
     * Retire un identifiant de contact de la liste d'exclusion, le rendant à nouveau éligible 
     * pour les algorithmes de correspondance.
     *
     * @param myUserId  L'identifiant unique de l'utilisateur courant.
     * @param contactId L'identifiant du contact à réhabiliter.
     */
    public void remove(String myUserId, String contactId) {
        Set<String> set = new HashSet<>(getAll(myUserId));
        set.remove(contactId);
        prefs.edit().putStringSet(key(myUserId), set).apply();
    }

    /**
     * Détermine si un contact spécifique a été refusé par l'utilisateur connecté.
     *
     * @param myUserId  L'identifiant unique de l'utilisateur courant.
     * @param contactId L'identifiant du contact à vérifier.
     * @return {@code true} si le contact est présent dans la liste noire locale, {@code false} sinon.
     */
    public boolean isRefused(String myUserId, String contactId) {
        return getAll(myUserId).contains(contactId);
    }

    /**
     * Extrait l'intégralité des identifiants exclus pour un utilisateur donné.
     * Garantit le renvoi d'une collection modifiable ou d'un ensemble immuable vide pour sécuriser les appels en aval.
     *
     * @param myUserId L'identifiant unique de l'utilisateur concerné.
     * @return Un {@link Set} de chaînes contenant tous les identifiants de contacts refusés.
     */
    public Set<String> getAll(String myUserId) {
        Set<String> raw = prefs.getStringSet(key(myUserId), null);
        return raw != null ? new HashSet<>(raw) : Collections.emptySet();
    }
}