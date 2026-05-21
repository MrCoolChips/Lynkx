package com.lynkx.matchme.presentation.home;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.lynkx.matchme.BuildConfig;
import com.lynkx.matchme.R;
import com.lynkx.matchme.data.local.NotificationStore;
import com.lynkx.matchme.data.local.SearchResultStore;
import com.lynkx.matchme.data.local.SessionManager;
import com.lynkx.matchme.data.remote.ContactApi;
import com.lynkx.matchme.data.remote.NotificationApi;
import com.lynkx.matchme.domain.model.Match;
import com.lynkx.matchme.presentation.adapter.MatchAdapter;
import com.lynkx.matchme.presentation.contact.demandes.DemandesReçuesActivity;
import com.lynkx.matchme.presentation.notifications.NotificationsActivity;
import com.lynkx.matchme.presentation.contact.liste.ContactsActivity;
import com.lynkx.matchme.presentation.message.liste.MessagerieActivity;
import com.lynkx.matchme.presentation.profil.ProfilActivity;
import com.lynkx.matchme.presentation.questionnaire.definition.DefProfilActivity;
import com.lynkx.matchme.presentation.questionnaire.search.RechercheProfilActivity;
import com.lynkx.matchme.presentation.recherche.HistoriqueActivity;
import com.lynkx.matchme.presentation.settings.SettingsActivity;
import com.lynkx.matchme.util.DialogHelper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Activité maîtresse de la couche Présentation servant de passerelle de navigation et de tableau de bord principal.
 * <p>
 * Cette classe orchestre l'affichage dynamique des profils recommandés, initialise un service de polling synchrone 
 * pour actualiser en tâche de fond les badges de notifications, intercepte le signal physique de retour de l'appareil 
 * ve assure la persistance d'état lors des phases de destruction transitoire.
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.appcompat.app.AppCompatActivity
 * @see com.lynkx.matchme.presentation.adapter.MatchAdapter.OnMatchActionListener
 */
public class HomeActivity extends AppCompatActivity implements MatchAdapter.OnMatchActionListener {

    /** Instance du ViewModel gérant la logique applicative et l'expédition des requêtes de contact. */
    private HomeViewModel viewModel;
    
    /** Gestionnaire de persistance local utilisé pour administrer les paramètres de session utilisateur. */
    private SessionManager session;
    
    /** Pivots d'identification textuels rattachés à l'utilisateur connecté pour la session courante. */
    private String idUser, pseudoUser;

    /** Composant de liste optimisé affichant la collection des correspondances calculées. */
    private RecyclerView recyclerView;
    
    /** Adaptateur personnalisé pilotant le liage graphique des cellules de correspondances éligibles. */
    private MatchAdapter adapter;
    
    /** Collection en mémoire vive regroupant les structures de type {@link Match} affichées à l'écran. */
    private final List<Match> matchList = new ArrayList<>();
    
    /** Conteneur graphique alternatif (Empty State) affiché en l'absence de correspondances disponibles. */
    private LinearLayout emptyState;

    /** Widgets textuels affichant respectivement le volume de résultats et le pseudonyme de la session. */
    private TextView txtMatchCount, txtUsername;
    
    /** Widget d'affichage de la photographie ou de l'avatar circulaire de l'utilisateur connecté. */
    private ImageView imgUserProfile;
    
    /** Boutons de commande de l'interface assurant le routage vers les fonctionnalités connexes. */
    private ImageButton btnSettings, btnDmRec, btnHistory;
    
    /** Indicateurs numériques (Badges) signalant visuellement le volume de messages ou de requêtes non lus. */
    private TextView badgeChat, badgeDmRec;

    /** Planificateur asynchrone rattaché à la boucle d'événements principale (UI Thread Loop). */
    private final Handler notifHandler = new Handler(Looper.getMainLooper());
    
    /** Fréquence temporelle du cycle de requêtage réseau des notifications (fixée à 30 secondes). */
    private static final int POLL_NOTIF_MS = 30_000;

    /** Identifiant technique d'en-tête pour l'authentification réseau de type Authorization Basic. */
    private final String BASIC_USER = BuildConfig.API_KEY;
    private final String BASIC_PASS = BuildConfig.API_PASS;

    /**
     * Tâche récurrente (Polling Service) interrogeant de façon cyclique la couche réseau 
     * pour mettre à jour l'état des compteurs de notifications applicatives.
     */
    private final Runnable pollNotifRunnable = new Runnable() {
        @Override
        public void run() {
            fetchNotifications();
            // Ré-enclenchement de la tâche après écoulement du délai spécifié
            notifHandler.postDelayed(this, POLL_NOTIF_MS);
        }
    };

    /** Déclencheur réactif réalignant de façon asynchrone l'affichage des badges lors d'une mise à jour du magasin local. */
    private final Runnable badgeUpdater =
            () -> new Handler(Looper.getMainLooper()).post(this::refreshBadges);

    private boolean isNavigating = false;
    private volatile int matchGeneration = 0;

    private final ActivityResultLauncher<Intent> rechercheLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    String jsonMatches = result.getData().getStringExtra("MATCH_LIST_JSON");
                    int idRech = result.getData().getIntExtra("ID_RECHERCHE", 0);
                    String libRech = result.getData().getStringExtra("LIB_RECHERCHE");
                    if (jsonMatches != null) {
                        displayMatches(jsonMatches, true, idRech, libRech);
                    }
                }
            }
    );


    /** Launcher de routage capturant le retour de l'historique des requêtes pour restaurer un état de recherche antérieur. */
    private final ActivityResultLauncher<Intent> historiqueResultLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    String jsonMatches = result.getData().getStringExtra("MATCH_LIST_JSON");
                    int idRech = result.getData().getIntExtra("ID_RECHERCHE", 0);
                    String libRech = result.getData().getStringExtra("LIB_RECHERCHE");
                    if (jsonMatches != null && !jsonMatches.equals("[]")) {
                        // idRech > 0 → nouvelle recherche déclenchée depuis l'historique : mélange ve sauvegarde
                        // idRech == 0 → résultat local déjà sauvegardé : affichage direct sans traitement
                        boolean isNew = idRech > 0;
                        displayMatches(jsonMatches, isNew, idRech, libRech);
                    }
                }
            }
    );

    /**
     * Initialise l'interface graphique de l'activité, configure l'intercepteur de retour physique, 
     * abonne l'écran aux observateurs locaux et restaure le cas échéant l'état des correspondances.
     *
     * @param savedInstanceState Bundle de sauvegarde contenant les données de restauration de l'activité.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        session = new SessionManager(this);
        idUser = getIntent().getStringExtra("id_user");

        if (idUser == null || idUser.trim().isEmpty()) {
            idUser = session.getIdUser();
        }

        initViews();
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        setupNavigation();

        // Algorithme de restauration de l'état graphique lors des changements de configuration
        if (savedInstanceState != null && savedInstanceState.containsKey("MATCH_LIST_JSON")) {
            String saved = savedInstanceState.getString("MATCH_LIST_JSON");
            if (saved != null && !saved.isEmpty() && !saved.equals("[]")) {
                restoreMatchesDirect(saved);
            } else {
                showEmptyState();
            }
        } else {
            showEmptyState();
        }

        // Enregistrement de l'écouteur sur le magasin de notifications centralisé
        NotificationStore.getInstance().addListener(badgeUpdater);

        // Interception du bouton de retour physique Android pour injecter une boîte de confirmation de fermeture
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                DialogHelper.showConfirmation(HomeActivity.this,
                        getString(R.string.dialog_quit_title),
                        getString(R.string.dialog_quit_message),
                        () -> finish());
            }
        });
    }

    /**
     * Phase de réactivation de l'activité : réinitialise le verrou de navigation, 
     * actualise le profil, rafraîchit l'avatar ve réamorce la boucle de polling.
     */
    @Override
    protected void onResume() {
        super.onResume();
        isNavigating = false;

        session = new SessionManager(this);
        pseudoUser = session.getPseudo();

        txtUsername.setText(
                (pseudoUser != null && !pseudoUser.trim().isEmpty())
                        ? pseudoUser
                        : getString(R.string.txt_default_username)
        );

        if (idUser != null) {
            new Thread(() -> loadProfilePhoto(idUser)).start();
        } else {
            setDefaultPhoto();
        }

        // Lancement immédiat de la surveillance asynchrone des notifications
        notifHandler.post(pollNotifRunnable);
        refreshBadges();
    }

    /**
     * Phase de mise en pause de l'activité : suspend l'exécution de la tâche récurrente 
     * pour économiser l'énergie de la batterie ve les ressources du processeur.
     */
    @Override
    protected void onPause() {
        super.onPause();
        notifHandler.removeCallbacks(pollNotifRunnable);
    }

    /**
     * Sauvegarde l'état du modèle de données au sein du bundle persistant du système 
     * avant la destruction transitoire de l'activité par le système d'exploitation.
     *
     * @param outState Le bundle de destination devant accueillir la structure sérialisée.
     */
    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);

        if (!matchList.isEmpty()) {
            try {
                JSONArray arr = new JSONArray();
                for (Match m : matchList) {
                    JSONObject o = new JSONObject();
                    o.put("id_utilisateur",   m.getId_utilisateur());
                    o.put("pseudo",           m.getPseudo());
                    o.put("photo",            m.getPhoto());
                    o.put("dateAnniversaire", m.getDateAnniversaire());
                    o.put("sexe",             m.getSexe());
                    o.put("pays",             m.getPays());
                    o.put("ville",            m.getVille());
                    o.put("texte",            m.getTexte());
                    arr.put(o);
                }
                outState.putString("MATCH_LIST_JSON", arr.toString());
            } catch (Exception ignored) {}
        }
    }

    /**
     * Cycle de vie terminal : désabonne l'activité du magasin de notifications 
     * pour prémunir l'application contre les fuites de mémoire.
     */
    @Override
    protected void onDestroy() {
        super.onDestroy();
        NotificationStore.getInstance().removeListener(badgeUpdater);
    }

    /**
     * Résout et affecte les pointeurs de variables aux widgets décrits au sein du fichier de mise en page XML.
     */
    private void initViews() {
        recyclerView = findViewById(R.id.recycler_matchs);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        emptyState = findViewById(R.id.empty_state);
        txtMatchCount = findViewById(R.id.txt_match_count);
        txtUsername = findViewById(R.id.txt_username);
        imgUserProfile = findViewById(R.id.img_user_profile);

        btnSettings = findViewById(R.id.btn_settings);
        btnDmRec = findViewById(R.id.btn_dm_rec);
        btnHistory = findViewById(R.id.btn_history);

        badgeChat = findViewById(R.id.badge_chat);
        badgeDmRec = findViewById(R.id.badge_dm_rec);
    }

    /**
     * Vérifie au sein des préférences persistantes de l'application si l'utilisateur a complété 
     * son questionnaire de définition de profil.
     *
     * @return {@code true} si le profil est configuré, {@code false} dans le cas contraire.
     */
    private boolean isProfilDefini() {
        return getSharedPreferences("APP_PREF", MODE_PRIVATE)
                .getBoolean("profil_defini_" + idUser, false);
    }

    /**
     * Interroge de manière asynchrone le service distant pour rapatrier les événements non lus.
     * <p>
     * <b>Validation et Filtrage :</b> Consomme la réponse textuelle JSON du script de notification, 
     * isole les types d'événements et alimente le cache applicatif local en tenant compte des index de génération 
     * pour interdire l'incrémentation de compteurs obsolètes.
     * </p>
     */
    private void fetchNotifications() {
        if (idUser == null) return;

        NotificationStore store = NotificationStore.getInstance();
        final int msgGen     = store.getMsgGeneration();
        final int contactGen = store.getContactGeneration();

        new Thread(() -> {
            try {
                String json = NotificationApi.getNotifications(idUser);
                if (json == null || json.trim().isEmpty() || json.trim().startsWith("<")) return;

                JSONObject root = new JSONObject(json.trim());
                int agree = root.optInt("agree", 1);

                if (agree == 0) {
                    JSONArray notifs = root.optJSONArray("notifications");
                    if (notifs == null) return;

                    boolean hasType6 = false;
                    for (int i = 0; i < notifs.length(); i++) {
                        int type = notifs.getJSONObject(i).optInt("type", 0);
                        if (type == 6) {
                            hasType6 = true; // Demande de contact entrante détectée
                        } else {
                            store.addUnreadIfValid(type, msgGen, contactGen);
                        }
                    }

                    // Double vérification structurelle pour valider la présence de demandes pendantes réelles
                    if (hasType6 && checkPendingContactRequests()) {
                        store.addUnreadIfValid(6, msgGen, contactGen);
                    }
                }
            } catch (Exception e) {
                Log.e("HOME_NOTIF", "fetchNotifications: " + e.getMessage());
            }
        }).start();
    }

    /**
     * Effectue une requête réseau synchrone secondaire pour valider l'existence de demandes de contact en attente.
     *
     * @return {@code true} si le volume de requêtes pendantes est supérieur à zéro, {@code false} sinon.
     */
    private boolean checkPendingContactRequests() {
        try {
            String json = ContactApi.getContactRequests(idUser);
            if (json == null || json.trim().isEmpty() || json.trim().startsWith("<")) return false;
            String trimmed = json.trim();
            if (trimmed.startsWith("[")) {
                return new JSONArray(trimmed).length() > 0;
            }
            JSONObject res = new JSONObject(trimmed);
            if (res.optInt("agree", 1) != 0) return false;
            JSONArray arr = res.optJSONArray("contacts");
            if (arr == null) arr = res.optJSONArray("demandes");
            if (arr == null) arr = res.optJSONArray("liste");
            return arr != null && arr.length() > 0;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Interroge le magasin local et déclenche la mise à jour visuelle synchronisée des indicateurs de l'interface.
     */
    private void refreshBadges() {
        NotificationStore store = NotificationStore.getInstance();
        updateBadgeView(badgeChat, store.getUnreadMessages());
        updateDmRecButton(store.getUnreadContactRequests());
    }

    /**
     * Modifie l'aspect graphique ve l'icône du bouton de gestion des invitations selon la présence de requêtes non lues.
     *
     * @param count Le nombre d'invitations en attente de traitement.
     */
    private void updateDmRecButton(int count) {
        if (btnDmRec == null) return;
        btnDmRec.setImageResource(R.drawable.ic_no_notif);
        btnDmRec.setImageTintList(ColorStateList.valueOf(Color.parseColor("#282828")));
        if (badgeDmRec != null) {
            badgeDmRec.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
        }
    }

    /**
     * Adapte la visibilité ve le texte d'un badge numérique d'affichage.
     *
     * @param view  Le widget TextView cible à manipuler.
     * @param count Le volume numérique à formater (applique un masque "99+" au-delà du seuil réglementaire).
     */
    private void updateBadgeView(TextView view, int count) {
        if (view == null) return;
        if (count > 0) {
            view.setVisibility(View.VISIBLE);
            view.setText(count > 99 ? "99+" : String.valueOf(count));
        } else {
            view.setVisibility(View.GONE);
        }
    }

    /**
     * Désérialise la chaîne textuelle reçue pour instancier la collection de correspondances et rafraîchir le RecyclerView.
     *
     * @param json Le flux textuel au format JSON array contenant les profils calculés.
     */
    private void restoreMatchesDirect(String json) {
        try {
            JSONArray array = new JSONArray(json);
            matchList.clear();
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                String id        = obj.optString("id_utilisateur", obj.optString("id_user", ""));
                String pseudo    = obj.optString("pseudo", "Utilisateur");
                String photo     = obj.optString("photo", "");
                String dateAnniv = obj.optString("dateAnniversaire", obj.optString("date_anniv", ""));
                String sexe      = obj.optString("sexe", "");
                String pays      = obj.optString("pays", "");
                String ville     = obj.optString("ville", "");
                String texte     = obj.optString("texte", "");
                if (!id.isEmpty()) matchList.add(new Match(id, pseudo, photo, dateAnniv, sexe, pays, ville, texte));
            }
            if (matchList.isEmpty()) {
                showEmptyState();
            } else {
                emptyState.setVisibility(View.GONE);
                recyclerView.setVisibility(View.VISIBLE);
                txtMatchCount.setText(getString(R.string.txt_match_count_n, matchList.size()));
                if (adapter == null) {
                    adapter = new MatchAdapter(matchList, emptyState, recyclerView, this);
                    recyclerView.setAdapter(adapter);
                } else {
                    adapter.notifyDataSetChanged();
                }
            }
        } catch (Exception e) {
            showEmptyState();
        }
    }

    private void displayMatches(String json) {
        displayMatches(json, false, 0, null);
    }

    private void displayMatches(String json, boolean shuffle) {
        displayMatches(json, shuffle, 0, null);
    }

    /**
     * Filtre, trie ve affiche la collection de correspondances, puis persiste le résultat filtré
     * dans le cache local si un identifiant de recherche valide est fourni.
     *
     * @param json        Le flux JSON brut retourné par le serveur.
     * @param shuffle     {@code true} pour mélanger aléatoirement avant affichage (nouvelle recherche).
     * @param idRecherche Identifiant de la session de recherche ; 0 pour ignorer la sauvegarde.
     * @param libRecherche Libellé descriptif de la recherche, utilisé pour les métadonnées locales.
     */
    private void displayMatches(String json, boolean shuffle, int idRecherche, String libRecherche) {
        final int gen = ++matchGeneration;
        showEmptyState();
        try {
            JSONArray array = new JSONArray(json);
            if (array.length() == 0) return;

            List<Match> parsed = new ArrayList<>();
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                String id        = obj.optString("id_utilisateur", obj.optString("id_user", ""));
                String pseudo    = obj.optString("pseudo", "Utilisateur");
                String photo     = obj.optString("photo", "");
                String dateAnniv = obj.optString("dateAnniversaire", obj.optString("date_anniv", ""));
                String sexe      = obj.optString("sexe", "");
                String pays      = obj.optString("pays", "");
                String ville     = obj.optString("ville", "");
                // Parsing résilient de la biographie/description
                String texte     = obj.optString("bio", "");
                if (texte.isEmpty() || texte.equals("null")) texte = obj.optString("description", "");
                if (texte.isEmpty() || texte.equals("null")) texte = obj.optString("texte", "");

                if (!id.isEmpty()) {
                    parsed.add(new Match(id, pseudo, photo, dateAnniv, sexe, pays, ville, texte));
                }
            }

            new Thread(() -> {
                Set<String> contactIds = fetchContactIds();

                if (gen != matchGeneration) return;

                List<Match> filtered = new ArrayList<>();
                for (Match m : parsed) {
                    if (!contactIds.contains(m.getId_utilisateur())) filtered.add(m);
                }
                if (shuffle) Collections.shuffle(filtered);

                // Persistance du résultat filtré (exactement ce qui sera affiché)
                if (idRecherche > 0 && libRecherche != null && !filtered.isEmpty()) {
                    try {
                        JSONArray filteredArr = new JSONArray();
                        for (Match m : filtered) {
                            JSONObject o = new JSONObject();
                            o.put("id_utilisateur",   m.getId_utilisateur());
                            o.put("pseudo",           m.getPseudo());
                            o.put("photo",            m.getPhoto());
                            o.put("dateAnniversaire", m.getDateAnniversaire());
                            o.put("sexe",             m.getSexe());
                            o.put("pays",             m.getPays());
                            o.put("ville",            m.getVille());
                            o.put("texte",            m.getTexte());
                            filteredArr.put(o);
                        }
                        String filteredJson = filteredArr.toString();
                        SearchResultStore store = new SearchResultStore(HomeActivity.this);
                        if (!store.hasIdenticalMatches(filteredJson)) {
                            String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
                            store.save(idRecherche, filteredJson);
                            store.saveSearchMeta(idRecherche, libRecherche, today);
                        }
                    } catch (Exception ignored) {}
                }

                if (gen != matchGeneration) return;

                runOnUiThread(() -> {
                    if (gen != matchGeneration) return;
                    matchList.clear();
                    matchList.addAll(filtered);
                    if (matchList.isEmpty()) {
                        showEmptyState();
                    } else {
                        emptyState.setVisibility(View.GONE);
                        recyclerView.setVisibility(View.VISIBLE);
                        txtMatchCount.setText(getString(R.string.txt_match_count_n, matchList.size()));
                        if (adapter == null) {
                            adapter = new MatchAdapter(matchList, emptyState, recyclerView, this);
                            recyclerView.setAdapter(adapter);
                        } else {
                            adapter.notifyDataSetChanged();
                        }
                    }
                });
            }).start();

        } catch (JSONException e) {
            Log.e("HomeActivity", "Erreur lors du parsing des matchs", e);
        }
    }

    private Set<String> fetchContactIds() {
        Set<String> ids = new HashSet<>();
        if (idUser == null) return ids;
        try {
            String json = ContactApi.getContactList(idUser);
            if (json == null || json.trim().isEmpty()) return ids;
            JSONObject root = new JSONObject(json.trim());
            JSONArray contacts = root.optJSONArray("contacts");
            if (contacts == null) contacts = root.optJSONArray("liste");
            if (contacts == null) return ids;
            for (int i = 0; i < contacts.length(); i++) {
                JSONObject c = contacts.getJSONObject(i);
                String cid = c.optString("id_contacte", c.optString("id_utilisateur", ""));
                if (!cid.isEmpty()) ids.add(cid);
            }
        } catch (Exception ignored) {}
        return ids;
    }

    /**
     * Initialise une connexion HTTP POST synchrone pour récupérer l'avatar crypté de l'utilisateur.
     *
     * @param userId L'identifiant public unique du profil cible.
     */
    private void loadProfilePhoto(String userId) {
        try {
            URL url = new URL("https://www.nicolas-denis.net/lynkx/Scripts/LY-recup_photo.php");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);

            String auth = Base64.encodeToString(
                    (BASIC_USER + ":" + BASIC_PASS).getBytes(StandardCharsets.UTF_8),
                    Base64.NO_WRAP
            );
            conn.setRequestProperty("Authorization", "Basic " + auth);
            conn.setRequestProperty("Content-Type", "application/json");

            JSONObject jsonParam = new JSONObject();
            jsonParam.put("id_user_9x9R", userId);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonParam.toString().getBytes(StandardCharsets.UTF_8));
            }

            if (conn.getResponseCode() == HttpURLConnection.HTTP_OK) {
                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line);
                }
                br.close();

                JSONObject res = new JSONObject(sb.toString());
                if (res.has("agree") && res.getInt("agree") == 0) {
                    String imgBase64 = res.optString("photo", "");

                    if (!imgBase64.isEmpty()) {
                        byte[] decoded = Base64.decode(imgBase64, Base64.DEFAULT);
                        Bitmap bitmap = BitmapFactory.decodeByteArray(decoded, 0, decoded.length);

                        runOnUiThread(() -> {
                            imgUserProfile.setPadding(0, 0, 0, 0);
                            imgUserProfile.setImageTintList(null);
                            imgUserProfile.setScaleType(ImageView.ScaleType.CENTER_CROP);
                            imgUserProfile.setImageBitmap(bitmap);
                        });
                        return;
                    }
                }
            }
            runOnUiThread(this::setDefaultPhoto);
        } catch (Exception e) {
            runOnUiThread(this::setDefaultPhoto);
        }
    }

    /**
     * Restitue la configuration stylistique par défaut de l'icône de remplacement (Placeholder).
     */
    private void setDefaultPhoto() {
        if (imgUserProfile != null) {
            int p = (int) (8 * getResources().getDisplayMetrics().density);
            imgUserProfile.setPadding(p, p, p, p);
            imgUserProfile.setImageTintList(ColorStateList.valueOf(Color.parseColor("#E9E7E7")));
            imgUserProfile.setScaleType(ImageView.ScaleType.FIT_CENTER);
            imgUserProfile.setImageResource(R.drawable.ic_user);
        }
    }

    /**
     * Configure les écouteurs de clics tactiles sur l'ensemble des éléments de la barre de navigation 
     * et des boutons d'en-tête.
     */
    private void setupNavigation() {
        btnSettings.setOnClickListener(v -> navigateTo(SettingsActivity.class));
        btnDmRec.setOnClickListener(v -> navigateTo(DemandesReçuesActivity.class));

        btnHistory.setOnClickListener(v -> {
            if (isNavigating) return;
            isNavigating = true;
            Intent histIntent = new Intent(this, HistoriqueActivity.class);
            histIntent.putExtra("id_user", idUser);
            historiqueResultLauncher.launch(histIntent);
        });

        findViewById(R.id.btn_nav_profil).setOnClickListener(v -> navigateTo(DefProfilActivity.class));

        findViewById(R.id.btn_nav_search).setOnClickListener(v -> {
            if (!isProfilDefini()) {
                DialogHelper.showConfirmation(
                        this,
                        getString(R.string.dialog_profile_required_title),
                        getString(R.string.dialog_profile_required_message),
                        () -> navigateTo(DefProfilActivity.class)
                );
                return;
            }

            Intent intent = new Intent(this, RechercheProfilActivity.class);
            intent.putExtra("id_user", idUser);
            rechercheLauncher.launch(intent);
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });

        findViewById(R.id.btn_nav_chat).setOnClickListener(v -> {
            NotificationStore.getInstance().clearMessages();
            navigateTo(MessagerieActivity.class);
        });

        btnDmRec.setOnClickListener(v -> {
            NotificationStore.getInstance().clearContactRequests();
            navigateTo(DemandesReçuesActivity.class);
        });

        findViewById(R.id.btn_nav_contacts).setOnClickListener(v -> navigateTo(ContactsActivity.class));
        imgUserProfile.setOnClickListener(v -> navigateTo(ProfilActivity.class));
    }

    /**
     * Centralise le routage explicite et applique une animation de fondu enchaîné entre les fenêtres graphiques.
     *
     * @param dest La classe de l'activité cible.
     */
    private void navigateTo(Class<?> dest) {
        if (isNavigating) return;
        isNavigating = true;
        Intent intent = new Intent(this, dest);
        intent.putExtra("id_user", idUser);
        intent.putExtra("pseudo_user", pseudoUser);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    /**
     * Bascule l'affichage général de l'écran principal vers l'état alternatif vide (Empty State).
     */
    private void showEmptyState() {
        emptyState.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
        txtMatchCount.setText(getString(R.string.txt_match_count_default));
    }

    /**
     * Intercepte l'approbation d'une demande de contact depuis l'adaptateur de liste ve délègue 
     * la soumission des données au ViewModel.
     *
     * @param match   L'entité {@link Match} bénéficiaire de la demande.
     * @param message Le texte personnalisé rédigé en guise d'introduction.
     */
    @Override
    public void onAddContact(Match match, String message) {
        viewModel.sendContactRequest(idUser, match.getId_utilisateur(), message);

        DialogHelper.showFlashSuccess(
                this,
                getString(R.string.flash_request_sent_title),
                getString(R.string.flash_request_sent_message, match.getPseudo()),
                null
        );
    }

    @Override
    public void onRemoveMatch(Match match, int position) {
        // Optionnel : Emplacement réservé pour piloter d'éventuels traitements d'archivage des rejets
    }
}