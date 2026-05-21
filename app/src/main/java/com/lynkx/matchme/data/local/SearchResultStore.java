package com.lynkx.matchme.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashSet;

/**
 * Gestionnaire de persistance locale pour les résultats de recherche et leurs métadonnées.
 * Cette classe permet de mettre en cache les correspondances (matches) retournées par le serveur
 * et de maintenir un historique local des recherches pour un accès hors-ligne rapide.
 *
 * @author LYNKX Development Team
 */
public class SearchResultStore {

    private static final String PREFS        = "lynkx_search_results";
    private static final String JSON_PREFIX  = "json_";
    private static final String COUNT_PREFIX = "count_";
    private static final String META_LIST    = "local_meta_list";

    private final SharedPreferences prefs;

    /**
     * Initialise le magasin de stockage avec le contexte global de l'application.
     * L'utilisation de {@code getApplicationContext()} prémunit contre les fuites de mémoire.
     *
     * @param context Le contexte Android requis pour instancier les SharedPreferences.
     */
    public SearchResultStore(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /**
     * Sauvegarde le flux JSON brut des correspondances trouvées pour une recherche spécifique.
     * Calcule automatiquement le nombre total d'éléments présents dans le tableau JSON avant stockage.
     *
     * @param idRecherche Identifiant unique de la recherche.
     * @param jsonMatches Chaîne de caractères représentant le tableau JSON des résultats.
     */
    public void save(int idRecherche, String jsonMatches) {
        if (idRecherche <= 0 || jsonMatches == null) return;
        int count = 0;
        try { count = new JSONArray(jsonMatches).length(); } catch (Exception ignored) {}
        prefs.edit()
                .putString(JSON_PREFIX  + idRecherche, jsonMatches)
                .putInt   (COUNT_PREFIX + idRecherche, count)
                .apply();
    }

    /**
     * Enregistre les métadonnées d'une recherche finalisée pour l'intégrer à l'historique local.
     * Cette méthode garantit l'unicité des entrées en vérifiant l'absence de doublons
     * avant d'insérer le nouvel objet dans la liste sérialisée.
     *
     * @param idRecherche Identifiant unique technique de la recherche.
     * @param label       Libellé ou critères textuels caractérisant la recherche.
     * @param date        Date d'exécution formattée de la recherche.
     */
    public void saveSearchMeta(int idRecherche, String label, String date) {
        if (idRecherche <= 0) return;
        try {
            String raw = prefs.getString(META_LIST, "[]");
            JSONArray arr = new JSONArray(raw);

            // Met à jour ou ignore si l'entrée est déjà persistée
            for (int i = 0; i < arr.length(); i++) {
                if (arr.getJSONObject(i).optInt("id") == idRecherche) {
                    return; 
                }
            }

            JSONObject obj = new JSONObject();
            obj.put("id",    idRecherche);
            obj.put("label", label);
            obj.put("date",  date);
            arr.put(obj);

            prefs.edit().putString(META_LIST, arr.toString()).apply();
        } catch (Exception ignored) {}
    }

    /**
     * Supprime définitivement les métadonnées d'une recherche spécifique de l'historique local.
     * Procède par filtrage et reconstruction du tableau JSON interne.
     *
     * @param idRecherche Identifiant de la recherche à révoquer.
     */
    public void removeSearchMeta(int idRecherche) {
        try {
            String raw = prefs.getString(META_LIST, "[]");
            JSONArray arr = new JSONArray(raw);
            JSONArray updated = new JSONArray();
            for (int i = 0; i < arr.length(); i++) {
                if (arr.getJSONObject(i).optInt("id") != idRecherche) {
                    updated.put(arr.getJSONObject(i));
                }
            }
            prefs.edit().putString(META_LIST, updated.toString()).apply();
        } catch (Exception ignored) {}
    }

    /**
     * Récupère l'intégralité des métadonnées de recherche stockées localement.
     *
     * @return Un {@link JSONArray} contenant les objets de métadonnées (id, label, date).
     *         Retourne un tableau vide en cas d'absence de données ou d'erreur de lecture.
     */
    public JSONArray getAllLocalMeta() {
        try {
            return new JSONArray(prefs.getString(META_LIST, "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    /**
     * Purge l'intégralité du cache des résultats de recherche.
     * Recommandé lors de la déconnexion de l'utilisateur ou d'un changement de compte.
     */
    public void clearAll() {
        prefs.edit().clear().apply();
    }

    /**
     * Extrait le flux JSON des correspondances associées à une recherche.
     *
     * @param idRecherche Identifiant de la recherche cible.
     * @return La chaîne JSON des résultats, ou {@code null} si aucune donnée n'est indexée.
     */
    public String getJson(int idRecherche) {
        return prefs.getString(JSON_PREFIX + idRecherche, null);
    }

    /**
     * Récupère le nombre de résultats (matches) comptabilisés pour une recherche donnée.
     *
     * @param idRecherche Identifiant de la recherche cible.
     * @return Le nombre entier de correspondances, ou {@code -1} si aucun résultat n'a encore été mis en cache.
     */
    public int getCount(int idRecherche) {
        return prefs.getInt(COUNT_PREFIX + idRecherche, -1);
    }

    /**
     * Vérifie si un ensemble de correspondances identiques (même ensemble d'identifiants utilisateurs)
     * est déjà présent dans le cache local, afin d'éviter les doublons dans l'historique.
     *
     * @param newMatchJson Chaîne JSON représentant le nouveau tableau de correspondances à tester.
     * @return {@code true} si un enregistrement avec exactement les mêmes identifiants existe déjà.
     */
    public boolean hasIdenticalMatches(String newMatchJson) {
        try {
            JSONArray newMatches = new JSONArray(newMatchJson);
            HashSet<String> newIds = new HashSet<>();
            for (int i = 0; i < newMatches.length(); i++) {
                newIds.add(newMatches.getJSONObject(i).optString("id_utilisateur", ""));
            }
            newIds.remove("");
            if (newIds.isEmpty()) return false;
            JSONArray meta = getAllLocalMeta();
            for (int i = 0; i < meta.length(); i++) {
                int id = meta.getJSONObject(i).optInt("id", 0);
                String existingJson = getJson(id);
                if (existingJson == null) continue;
                JSONArray existingMatches = new JSONArray(existingJson);
                HashSet<String> existingIds = new HashSet<>();
                for (int j = 0; j < existingMatches.length(); j++) {
                    existingIds.add(existingMatches.getJSONObject(j).optString("id_utilisateur", ""));
                }
                existingIds.remove("");
                if (existingIds.equals(newIds)) return true;
            }
        } catch (Exception ignored) {}
        return false;
    }
}