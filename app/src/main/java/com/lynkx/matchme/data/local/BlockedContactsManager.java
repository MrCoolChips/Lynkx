package com.lynkx.matchme.data.local;

import android.content.Context;
import android.content.SharedPreferences;
import com.lynkx.matchme.domain.model.ContactBloque;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

/**
 * Gestionnaire de persistance locale des contacts bloqués via {@link SharedPreferences}.
 * <p>
 * Cette couche de stockage locale compense l'absence de script API dédié à la récupération
 * des contacts bloqués. Elle est le point d'entrée unique pour toutes les opérations
 * de lecture et d'écriture sur la liste noire de l'utilisateur.
 * </p>
 * <p>
 * <b>Format de stockage :</b> La liste est sérialisée en JSON sous la clé
 * {@code blocked_contacts_<idUser>}, permettant l'isolation des données
 * entre plusieurs comptes sur le même appareil.
 * </p>
 *
 * @author LYNKX Development Team
 */
public class BlockedContactsManager {

    /** Nom du fichier SharedPreferences dédié à la liste noire */
    private static final String PREFS_NAME = "lynkx_blocked_contacts";

    /** Préfixe de clé permettant l'isolation des données par utilisateur */
    private static final String KEY_PREFIX = "blocked_contacts_";

    private final SharedPreferences prefs;

    /**
     * @param context Contexte Android requis pour accéder aux SharedPreferences.
     */
    public BlockedContactsManager(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Ajoute un contact à la liste noire locale de l'utilisateur.
     * <p>
     * Si le contact est déjà présent (même {@code id}), l'opération est ignorée
     * afin d'éviter les doublons.
     * </p>
     *
     * @param myId    Identifiant de l'utilisateur propriétaire de la liste.
     * @param contact Le modèle {@link ContactBloque} à persister.
     */
    public void addBlockedContact(String myId, ContactBloque contact) {
        List<ContactBloque> list = getBlockedContacts(myId);
        // Contrôle de doublon avant insertion
        for (ContactBloque c : list) {
            if (c.getId().equals(contact.getId())) return;
        }

        list.add(contact);
        saveList(myId, list);
    }

    /**
     * Supprime un contact de la liste noire locale (opération de déblocage).
     *
     * @param myId     Identifiant de l'utilisateur propriétaire de la liste.
     * @param targetId Identifiant du contact à retirer de la liste noire.
     */
    public void removeBlockedContact(String myId, String targetId) {
        List<ContactBloque> list = getBlockedContacts(myId);
        list.removeIf(c -> c.getId().equals(targetId));
        saveList(myId, list);
    }

    /**
     * Retourne la liste complète des contacts bloqués pour un utilisateur donné.
     * <p>
     * Désérialise le JSON stocké en une liste de {@link ContactBloque}.
     * Retourne une liste vide en cas d'absence de données ou d'erreur de parsing.
     * </p>
     *
     * @param myId Identifiant de l'utilisateur propriétaire de la liste.
     * @return Liste des contacts bloqués, jamais {@code null}.
     */
    public List<ContactBloque> getBlockedContacts(String myId) {
        List<ContactBloque> list = new ArrayList<>();
        String json = prefs.getString(KEY_PREFIX + myId, null);
        if (json == null) return list;

        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.getJSONObject(i);
                list.add(new ContactBloque(
                        o.getString("id"),
                        o.getString("pseudo"),
                        o.optString("photo", "")
                ));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    /**
     * Sérialise et persiste la liste complète des contacts bloqués.
     *
     * @param myId Identifiant de l'utilisateur propriétaire de la liste.
     * @param list Liste à sauvegarder.
     */
    private void saveList(String myId, List<ContactBloque> list) {
        try {
            JSONArray array = new JSONArray();
            for (ContactBloque c : list) {
                JSONObject o = new JSONObject();
                o.put("id", c.getId());
                o.put("pseudo", c.getPseudo());
                o.put("photo", c.getPhoto());
                array.put(o);
            }
            prefs.edit().putString(KEY_PREFIX + myId, array.toString()).apply();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
