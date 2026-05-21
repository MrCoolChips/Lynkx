package com.lynkx.matchme.presentation.recherche;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
import android.widget.TextView;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.lynkx.matchme.BuildConfig;
import com.lynkx.matchme.R;
import com.lynkx.matchme.data.local.SearchResultStore;
import com.lynkx.matchme.data.local.SessionManager;
import com.lynkx.matchme.presentation.adapter.RechercheHistoriqueAdapter;
import com.lynkx.matchme.presentation.questionnaire.search.RechercheProfilActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;

/**
 * Activité de la couche Présentation orchestrant l'affichage ve la gestion de l'historique des recherches de profils.
 * <p>
 * Cette classe applique un algorithme de réconciliation de données bidirectionnel en fusionnant le registre des sessions 
 * du serveur distant avec les charges utiles JSON persistées au sein du cache local ({@link SearchResultStore}). Elle pilote 
 * l'effacement asynchrone des lignes ve assure le routage intelligent vers le tableau de bord ou l'entonnoir de recherche.
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.appcompat.app.AppCompatActivity
 */
public class HistoriqueActivity extends AppCompatActivity {

    /** Composant de liste optimisé assurant le rendu des cellules de l'historique des recherches. */
    private RecyclerView recyclerView;
    
    /** Composant textuel affichant dynamiquement le nombre total de sessions de recherche archivées. */
    private TextView txtCount;

    /** Liste contenant les objets de modélisation d'historique {@link RechercheHistorique} affichés à l'écran. */
    private final ArrayList<RechercheHistorique> liste = new ArrayList<>();
    
    /** Adaptateur personnalisé gérant le liage des données de l'historique ve les callbacks d'action. */
    private RechercheHistoriqueAdapter adapter;

    /** Identifiant public unique de l'utilisateur connecté extrait pour authentifier les requêtes. */
    private String idUser;

    /** Identifiant technique d'en-tête pour l'authentification réseau de type Authorization Basic. */
    private final String BASIC_USER = BuildConfig.API_KEY;
    private final String BASIC_PASS = BuildConfig.API_PASS;

    /**
     * Lanceur d'activité asynchrone (Activity Result API) capturant le retour de l'entonnoir de recherche 
     * pour propager immédiatement la nouvelle liste de correspondances générée vers l'écran d'accueil.
     */
    private final ActivityResultLauncher<Intent> searchLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    String matchJson = result.getData().getStringExtra("MATCH_LIST_JSON");
                    if (matchJson != null && !matchJson.equals("[]")) {
                        // Redirection en cascade du payload JSON ve des métadonnées vers la HomeActivity
                        Intent forward = new Intent();
                        forward.putExtra("MATCH_LIST_JSON", matchJson);
                        forward.putExtra("ID_RECHERCHE", result.getData().getIntExtra("ID_RECHERCHE", 0));
                        forward.putExtra("LIB_RECHERCHE", result.getData().getStringExtra("LIB_RECHERCHE"));
                        setResult(Activity.RESULT_OK, forward);
                        finish();
                    }
                }
            }
    );

    /**
     * Initialise l'activité, résout l'identité de l'utilisateur, configure le RecyclerView 
     * ve amorce le chargement asynchrone hybride de l'historique.
     *
     * @param savedInstanceState Bundle de sauvegarde contenant les données de restauration de l'activité.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        idUser = getIntent().getStringExtra("id_user");
        if (idUser == null || idUser.isEmpty()) {
            idUser = new SessionManager(this).getIdUser();
        }
        if (idUser == null) idUser = "";

        recyclerView = findViewById(R.id.recycler_history);
        txtCount = findViewById(R.id.txt_history_count);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        // Initialisation de l'adaptateur avec injection des délégués de suppression ve de clic unitaire
        adapter = new RechercheHistoriqueAdapter(liste, this::supprimerRecherche, this::onItemClick);
        recyclerView.setAdapter(adapter);

        findViewById(R.id.btn_back_history).setOnClickListener(v -> finish());

        chargerHistorique();
    }

    /**
     * Exécute un processus d'arrière-plan synchrone pour rapatrier l'historique distant ve opérer 
     * la réconciliation avec le cache local de l'appareil.
     * <p>
     * <b>Algorithme de réconciliation :</b> Analyse les nœuds JSON retournés par l'API ve isole les identifiants. 
     * Écarte les lignes ne disposant d'aucune charge utile locale, puis parcourt le catalogue des SharedPreferences 
     * locaux pour ré-injecter les recherches stockées sur l'appareil absentes de la réponse serveur.
     * </p>
     */
    private void chargerHistorique() {
        new Thread(() -> {
            try {
                URL url = new URL("https://www.nicolas-denis.net/lynkx/Scripts/LY-rech_liste_recherches.php");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);

                String auth = Base64.encodeToString((BASIC_USER + ":" + BASIC_PASS).getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
                conn.setRequestProperty("Authorization", "Basic " + auth);
                conn.setRequestProperty("Content-Type", "application/json");

                JSONObject jsonSend = new JSONObject();
                jsonSend.put("id_user_n8S9", idUser);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(jsonSend.toString().getBytes(StandardCharsets.UTF_8));
                }

                int code = conn.getResponseCode();

                // Commutation dynamique du flux de lecture selon le code d'état HTTP retourné
                InputStream is = (code == HttpURLConnection.HTTP_OK)
                        ? conn.getInputStream()
                        : conn.getErrorStream();

                BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
                StringBuilder result = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    result.append(line);
                }
                reader.close();

                String response = result.toString();
                Log.d("HISTO_DEBUG", response);

                JSONObject root = new JSONObject(response);
                JSONArray array;

                // Prise en charge polymorphe des variations structurelles de clés de l'API
                if (root.has("liste")) {
                    array = root.getJSONArray("liste");
                } else if (root.has("recherches")) {
                    array = root.getJSONArray("recherches");
                } else {
                    array = new JSONArray();
                }

                ArrayList<RechercheHistorique> temp = new ArrayList<>();
                SearchResultStore resultStore = new SearchResultStore(HistoriqueActivity.this);
                HashSet<Integer> serverIds = new HashSet<>();

                // 1. Analyse ve filtrage des entrées issues de l'infrastructure distante
                for (int i = 0; i < array.length(); i++) {
                    JSONObject obj = array.getJSONObject(i);
                    int idRech = obj.optInt("id_recherche", 0);
                    if (idRech <= 0) continue;
                    
                    serverIds.add(idRech);
                    int count = resultStore.getCount(idRech);
                    // Double vérification réglementaire : n'affiche l'entrée que si des résultats locaux sont indexés
                    if (count < 0) continue;

                    temp.add(new RechercheHistorique(
                            idRech,
                            obj.optString("libelle", obj.optString("lib_recherche", "")),
                            obj.optString("dateMaJ", obj.optString("date_recherche", "")),
                            count
                    ));
                }

                // 2. Fusion différentielle : intégration des métadonnées locales exclusives
                JSONArray localMeta = resultStore.getAllLocalMeta();
                for (int i = 0; i < localMeta.length(); i++) {
                    JSONObject obj = localMeta.getJSONObject(i);
                    int idRech = obj.optInt("id", 0);
                    if (idRech <= 0 || serverIds.contains(idRech)) continue;
                    
                    int count = resultStore.getCount(idRech);
                    if (count < 0) continue; // Omission si la charge utile est vide
                    
                    temp.add(new RechercheHistorique(
                            idRech,
                            obj.optString("label", ""),
                            obj.optString("date", ""),
                            count
                    ));
                }

                // Resynchronisation obligatoire sur le thread UI pour rafraîchir l'interface graphique
                runOnUiThread(() -> {
                    liste.clear();
                    liste.addAll(temp);
                    adapter.notifyDataSetChanged();
                    txtCount.setText(getString(R.string.txt_search_count, liste.size()));
                });

            } catch (Exception e) {
                Log.e("HISTO_ERROR", e.getMessage());
                e.printStackTrace();
            }
        }).start();
    }

    /**
     * Intercepte l'intention de sélection d'une ligne d'historique ve détermine l'aiguillage logique.
     * <p>
     * Si la charge utile JSON des correspondances est présente en local, elle est immédiatement retournée 
     * à l'écran d'accueil. Dans le cas contraire, l'activité initialise un Intent pour lancer une nouvelle 
     * session de filtrage via la {@link RechercheProfilActivity}.
     * </p>
     *
     * @param recherche L'entité {@link RechercheHistorique} ciblée par le clic tactile.
     */
    private void onItemClick(RechercheHistorique recherche) {
        String storedJson = new SearchResultStore(this).getJson(recherche.getId());
        if (storedJson != null && !storedJson.equals("[]")) {
            // Restitution instantanée des correspondances mémorisées à la HomeActivity
            Intent result = new Intent();
            result.putExtra("MATCH_LIST_JSON", storedJson);
            setResult(RESULT_OK, result);
            finish();
        } else {
            // Cache vide ou expiré : ré-initialisation complète de l'entonnoir de filtrage
            Intent intent = new Intent(this, RechercheProfilActivity.class);
            intent.putExtra("id_user", idUser);
            searchLauncher.launch(intent);
        }
    }

    /**
     * Déclenche la suppression asynchrone de la session de recherche spécifiée auprès du serveur.
     * <p>
     * En cas de validation positive (Code HTTP 200), la méthode purge également les données 
     * ve les métadonnées rattachées au sein du cache local de l'appareil avant de mettre à jour l'adaptateur.
     * </p>
     *
     * @param recherche L'entité {@link RechercheHistorique} désignée pour le retrait.
     */
    private void supprimerRecherche(RechercheHistorique recherche) {
        new Thread(() -> {
            try {
                URL url = new URL("https://www.nicolas-denis.net/lynkx/Scripts/LY-suppr_recherche.php");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);

                String auth = Base64.encodeToString((BASIC_USER + ":" + BASIC_PASS).getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
                conn.setRequestProperty("Authorization", "Basic " + auth);
                conn.setRequestProperty("Content-Type", "application/json");

                JSONObject jsonSend = new JSONObject();
                jsonSend.put("id_recherche", recherche.getId());

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(jsonSend.toString().getBytes(StandardCharsets.UTF_8));
                }

                int code = conn.getResponseCode();

                if (code == HttpURLConnection.HTTP_OK) {
                    SearchResultStore store = new SearchResultStore(HistoriqueActivity.this);
                    // Neutralisation des structures de données persistées localement
                    store.save(recherche.getId(), "[]");
                    store.removeSearchMeta(recherche.getId());
                    
                    runOnUiThread(() -> {
                        liste.remove(recherche);
                        adapter.notifyDataSetChanged();
                        txtCount.setText(getString(R.string.txt_search_count, liste.size()));
                    });
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }
}