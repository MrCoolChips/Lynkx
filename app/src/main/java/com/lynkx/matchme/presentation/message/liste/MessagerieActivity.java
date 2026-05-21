package com.lynkx.matchme.presentation.message.liste;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.lynkx.matchme.R;
import com.lynkx.matchme.data.local.BlockedContactsManager;
import com.lynkx.matchme.data.local.MessageHistoryStore;
import com.lynkx.matchme.data.local.NotificationStore;
import com.lynkx.matchme.data.local.RefusedContactStore;
import com.lynkx.matchme.data.local.SessionManager;
import com.lynkx.matchme.domain.model.ContactBloque;
import com.lynkx.matchme.domain.model.Message;
import com.lynkx.matchme.domain.model.MessageDiscussion;
import com.lynkx.matchme.presentation.adapter.MessageAdapter;
import com.lynkx.matchme.presentation.contact.demandes.DemandesEnvoyeesActivity;
import com.lynkx.matchme.presentation.contact.demandes.DemandesReçuesActivity;
import com.lynkx.matchme.presentation.message.conversation.ConversationActivity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Activité de la couche Présentation orchestrant l'écran d'accueil de la messagerie globale (Inbox).
 * <p>
 * Cette classe assure la réconciliation en temps réel entre les métadonnées de discussion distantes du serveur 
 * et l'historique persistant du cache de l'appareil. Elle applique des filtres d'exclusion basés sur les contacts 
 * refusés ou bloqués, trie dynamiquement les lignes par ordre chronologique décroissant et pilote un mécanisme 
 * de rafraîchissement cyclique.
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.appcompat.app.AppCompatActivity
 */
public class MessagerieActivity extends AppCompatActivity {

    /** Instance du ViewModel administrant le chargement et les requêtes de modération de la messagerie. */
    private MessagerieViewModel  viewModel;
    
    /** Composant de liste optimisé affichant l'ensemble des discussions enrichies. */
    private RecyclerView         recyclerView;
    
    /** Conteneur graphique alternatif (Empty State) affiché en l'absence de conversations actives. */
    private LinearLayout         emptyLayout;
    
    /** Gestionnaire de persistance local requis pour identifier l'utilisateur au sein du système. */
    private SessionManager       sessionManager;
    
    /** Cache local (Magasin SQLite ou SharedPreferences) hébergeant l'historique des messages. */
    private MessageHistoryStore  histStore;

    /** Table de hachage associant l'identifiant d'un contact au corps textuel brut du dernier message serveur. */
    private final Map<String, String> serverTexteMap = new HashMap<>();
    
    /** Adaptateur personnalisé pilotant le rendu des lignes de discussion au sein du RecyclerView. */
    private MessageAdapter messageAdapter;

    /** Variable temporaire mémorisant l'identifiant du contact en cours de bannissement. */
    private String pendingBlockId;
    
    /** Variable temporaire mémorisant le pseudonyme du contact en cours de bannissement. */
    private String pendingBlockPseudo;

    /** Planificateur asynchrone lié au thread d'interface principal (UI Thread). */
    private final Handler    pollHandler  = new Handler(Looper.getMainLooper());
    
    /** Fréquence temporelle du cycle de polling réseau fixé à 10 secondes. */
    private static final int POLL_MS      = 10_000;
    
    /** Tâche récurrente (Runnable) déclenchant la ré-interrogation asynchrone de la liste des discussions distantes. */
    private final Runnable   pollRunnable = new Runnable() {
        @Override public void run() {
            if (idUser != null) viewModel.loadDiscussions(idUser);
            pollHandler.postDelayed(this, POLL_MS);
        }
    };

    /** Identifiant de l'utilisateur connecté extrait lors de l'initialisation de la session. */
    private String idUser;

    /**
     * Initialise l'activité, configure l'arborescence graphique, connecte le ViewModel 
     * ve abonne les composants de l'interface aux observables LiveData.
     *
     * @param savedInstanceState Bundle de sauvegarde contenant les données de restauration de l'activité.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_messaging);

        sessionManager = new SessionManager(this);
        histStore      = MessageHistoryStore.getInstance(this);
        recyclerView   = findViewById(R.id.recycler_messages);
        emptyLayout    = findViewById(R.id.layout_empty_messages);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        findViewById(R.id.btn_back_messagerie).setOnClickListener(v -> finish());
        findViewById(R.id.btn_send_new).setOnClickListener(v ->
                startActivity(new Intent(this, DemandesEnvoyeesActivity.class)));

        viewModel = new ViewModelProvider(this).get(MessagerieViewModel.class);

        // Algorithme maître d'enrichissement ve de réconciliation des données de discussion (Inbox Processor)
        viewModel.discussionList.observe(this, rawList -> {
            if (rawList == null || rawList.isEmpty()) {
                showEmptyState(true);
                return;
            }

            // 1. Filtrage défensif : exclusion des contacts présents dans le registre local des refus
            java.util.Set<String> refusedIds = RefusedContactStore.getInstance(this).getAll(idUser);
            List<MessageDiscussion> filteredList = new ArrayList<>();
            for (MessageDiscussion d : rawList) {
                if (!refusedIds.contains(d.getIdContacte())) {
                    filteredList.add(d);
                }
            }

            if (filteredList.isEmpty()) {
                showEmptyState(true);
                return;
            }
            showEmptyState(false);

            // Mémorisation cartographique des derniers messages du serveur distant
            serverTexteMap.clear();
            for (MessageDiscussion d : filteredList) {
                serverTexteMap.put(d.getIdContacte(),
                        d.getDernierMessage() != null ? d.getDernierMessage().trim() : "");
            }

            Map<String, Long>     localLastMs = new HashMap<>();
            List<MessageDiscussion> enriched    = new ArrayList<>();

            // 2. Phase de réconciliation synchrone entre Cache Local ve Payload distant
            for (MessageDiscussion d : filteredList) {
                String serverLastMsg = serverTexteMap.getOrDefault(d.getIdContacte(), "");
                String previewText   = serverLastMsg;
                boolean hasUnread    = false;
                String displayDate   = formatServerDate(d.getDate());

                try {
                    int contactId = Integer.parseInt(d.getIdContacte());
                    List<Message> history = histStore.getMessages(contactId);
                    String suppressed = histStore.getSuppressedMessage(contactId);

                    // Neutralisation du message si marqué comme supprimé au sein du store local
                    String effectiveServerMsg = (suppressed != null && suppressed.equals(serverLastMsg))
                            ? "" : serverLastMsg;

                    if (history.isEmpty() && effectiveServerMsg.isEmpty()) {
                        if (histStore.isLocallyCleared(contactId)) {
                            enriched.add(new MessageDiscussion(
                                    d.getPseudo(), "", displayDate, d.getIdContacte(), false,
                                    d.getSexe(), d.getDateAnniversaire(), d.getPays(), d.getVille(), d.getBio()));
                        }
                        continue;
                    }

                    // Alignement de l'aperçu textuel sur la dernière entrée historique disponible
                    if (!history.isEmpty()) {
                        Message lastMsg = history.get(history.size() - 1);
                        previewText = lastMsg.isEnvoyerParMoi()
                                ? getString(R.string.preview_sent_by_me_prefix) + lastMsg.getContenu()
                                : lastMsg.getContenu();
                        try {
                            long ts = Long.parseLong(lastMsg.getId());
                            localLastMs.put(d.getIdContacte(), ts);
                            displayDate = formatLocalTimestamp(ts, lastMsg.getDate());
                        } catch (NumberFormatException ignored2) {}
                    } else {
                        previewText = effectiveServerMsg;
                    }

                    // Évaluation de l'état de lecture : comparaison des contenus textuels récents
                    if (!effectiveServerMsg.isEmpty()) {
                        boolean found = false;
                        for (int i = history.size() - 1; i >= 0; i--) {
                            if (!history.get(i).isEnvoyerParMoi()) {
                                found = history.get(i).getContenu().trim().equals(effectiveServerMsg);
                                break;
                            }
                        }
                        hasUnread = !found;
                        if (hasUnread) previewText = effectiveServerMsg;
                    }

                } catch (NumberFormatException ignored) {}

                enriched.add(new MessageDiscussion(
                        d.getPseudo(), previewText, displayDate, d.getIdContacte(), hasUnread,
                        d.getSexe(), d.getDateAnniversaire(), d.getPays(), d.getVille(), d.getBio()
                ));
            }

            // 3. Tri Chronologique Comparatif (Ordre Décroissant basé sur les repères temporels)
            enriched.sort((a, b) -> {
                Long tsA = localLastMs.get(a.getIdContacte());
                Long tsB = localLastMs.get(b.getIdContacte());
                if (tsA != null && tsB != null) return Long.compare(tsB, tsA);
                else if (tsA != null) return -1;
                else if (tsB != null) return  1;
                else {
                    String da = a.getDate() != null ? a.getDate() : "";
                    String db = b.getDate() != null ? b.getDate() : "";
                    return db.compareTo(da);
                }
            });

            // Initialisation de l'adaptateur et routage explicite vers la ConversationActivity
            messageAdapter = new MessageAdapter(
                    enriched,
                    discussion -> {
                        Intent intent = new Intent(this, ConversationActivity.class);
                        try {
                            intent.putExtra("id_contacte", Integer.parseInt(discussion.getIdContacte()));
                        } catch (NumberFormatException e) {
                            intent.putExtra("id_contacte", -1);
                        }
                        intent.putExtra("pseudo_contacte", discussion.getPseudo());
                        intent.putExtra("dernier_msg", serverTexteMap.getOrDefault(discussion.getIdContacte(), ""));
                        
                        // Propagation des métadonnées de profil
                        intent.putExtra("sexe", discussion.getSexe());
                        intent.putExtra("dateAnniversaire", discussion.getDateAnniversaire());
                        intent.putExtra("pays", discussion.getPays());
                        intent.putExtra("ville", discussion.getVille());
                        intent.putExtra("bio", discussion.getBio());

                        startActivity(intent);
                    },
                    this::onDiscussionLongClick
            );
            recyclerView.setAdapter(messageAdapter);
        });

        viewModel.errorMessage.observe(this, err -> {
            if (err != null) Toast.makeText(this, err, Toast.LENGTH_LONG).show();
        });

        // Traitement réactif du diagnostic de bannissement et persistance dans le gestionnaire local
        viewModel.blockResult.observe(this, success -> {
            if (success == null) return;
            if (success) {
                if (idUser != null && pendingBlockId != null) {
                    new BlockedContactsManager(this).addBlockedContact(
                            idUser,
                            new ContactBloque(pendingBlockId, pendingBlockPseudo != null ? pendingBlockPseudo : "", "")
                    );
                }
                pendingBlockId     = null;
                pendingBlockPseudo = null;
                Toast.makeText(this, getString(R.string.toast_contact_blocked), Toast.LENGTH_SHORT).show();
                if (idUser != null) viewModel.loadDiscussions(idUser);
            } else {
                pendingBlockId     = null;
                pendingBlockPseudo = null;
                Toast.makeText(this, getString(R.string.toast_block_contact_failed), Toast.LENGTH_LONG).show();
            }
        });
    }

    /**
     * Intercepte l'appui prolongé sur une ligne pour générer une boîte de dialogue contextuelle (Modération).
     *
     * @param discussion L'entité {@link MessageDiscussion} sélectionnée.
     */
    private void onDiscussionLongClick(MessageDiscussion discussion) {
        String pseudo = discussion.getPseudo() != null ? discussion.getPseudo() : "ce contact";
        String[] options = {
                getString(R.string.menu_clear_local_history),
                getString(R.string.menu_block_contact, pseudo)
        };

        new AlertDialog.Builder(this)
                .setTitle(pseudo)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        try {
                            int contactId = Integer.parseInt(discussion.getIdContacte());
                            histStore.clear(contactId);
                            
                            // Archivage du message serveur pour empêcher sa réapparition lors des prochains cycles de polling
                            String rawServerMsg = serverTexteMap.get(discussion.getIdContacte());
                            histStore.suppressServerMessage(contactId, rawServerMsg);
                            
                            if (messageAdapter != null) {
                                messageAdapter.removeItem(discussion.getIdContacte());
                            }
                            Toast.makeText(this, getString(R.string.toast_history_cleared), Toast.LENGTH_SHORT).show();
                            if (idUser != null) viewModel.loadDiscussions(idUser);
                        } catch (NumberFormatException ignored) {}
                    } else if (which == 1) {
                        confirmerBlocage(discussion);
                    }
                })
                .setNegativeButton(getString(R.string.dialog_block_negative), null)
                .show();
    }

    /**
     * Valide l'intention de blocage et transmet les paramètres d'identification au ViewModel.
     *
     * @param discussion L'entité {@link MessageDiscussion} ciblée par le bannissement.
     */
    private void confirmerBlocage(MessageDiscussion discussion) {
        String pseudo = discussion.getPseudo() != null ? discussion.getPseudo() : "ce contact";
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.dialog_block_title, pseudo))
                .setMessage(getString(R.string.dialog_block_message, pseudo))
                .setPositiveButton(getString(R.string.dialog_block_positive), (d, w) -> {
                    if (idUser == null || idUser.isEmpty()) {
                        Toast.makeText(this, getString(R.string.toast_session_expired_short), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    try {
                        int contactId = Integer.parseInt(discussion.getIdContacte());
                        pendingBlockId     = discussion.getIdContacte();
                        pendingBlockPseudo = pseudo;
                        histStore.clear(contactId);
                        viewModel.blockContact(idUser, contactId);
                    } catch (NumberFormatException ignored) {}
                })
                .setNegativeButton(getString(R.string.dialog_block_negative), null)
                .show();
    }

    /**
     * Phase de réactivation de l'activité : résout l'identité, force la mise à jour 
     * des discussions, réinitialise les compteurs globaux ve réenclenche le polling asynchrone.
     */
    @Override
    protected void onResume() {
        super.onResume();
        idUser = sessionManager.getIdUser();
        if (idUser != null) viewModel.loadDiscussions(idUser);
        NotificationStore.getInstance().clearMessages();
        pollHandler.postDelayed(pollRunnable, POLL_MS);
    }

    /**
     * Phase de mise en sommeil : désactive les rappels cycliques du Handler afin de libérer 
     * les ressources processeur et préserver la batterie.
     */
    @Override
    protected void onPause() {
        super.onPause();
        pollHandler.removeCallbacks(pollRunnable);
    }

    /**
     * Module la visibilité des composants graphiques selon la vacuité du jeu de données.
     *
     * @param isEmpty {@code true} pour activer le layout alternatif vide, {@code false} pour afficher le RecyclerView.
     */
    private void showEmptyState(boolean isEmpty) {
        emptyLayout.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(isEmpty ? View.GONE   : View.VISIBLE);
    }

    /**
     * Formate un repère temporel unix local en chaîne textuelle intelligible pour l'expérience utilisateur.
     *
     * @param timestampMs Le repère chronologique exprimé en millisecondes.
     * @param timeStr     La chaîne de l'heure par défaut (HH:mm) à restituer si l'événement a eu lieu le jour même.
     * @return L'heure brute si l'événement correspond au jour courant, ou la date compacte {@code JJ/MM} sinon.
     */
    private String formatLocalTimestamp(long timestampMs, String timeStr) {
        Calendar msgCal = Calendar.getInstance();
        msgCal.setTimeInMillis(timestampMs);
        Calendar today = Calendar.getInstance();

        if (msgCal.get(Calendar.YEAR) == today.get(Calendar.YEAR)
                && msgCal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)) {
            return timeStr != null ? timeStr : "";
        } else {
            return new SimpleDateFormat("dd/MM", Locale.getDefault()).format(new Date(timestampMs));
        }
    }

    /**
     * Évalue et formate une chaîne de date issue de l'infrastructure distante.
     *
     * @param serverDate La date brute retournée par l'API (format attendu {@code yyyy-MM-dd}).
     * @return Une chaîne vide si l'événement s'inscrit sur la date courante, ou le masque civil {@code JJ/MM} sinon.
     */
    private String formatServerDate(String serverDate) {
        if (serverDate == null || serverDate.length() < 10) return "";
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Date date = sdf.parse(serverDate.substring(0, 10));
            if (date == null) return "";

            Calendar msgCal = Calendar.getInstance();
            msgCal.setTime(date);
            Calendar today = Calendar.getInstance();

            if (msgCal.get(Calendar.YEAR) == today.get(Calendar.YEAR)
                    && msgCal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)) {
                return "";
            } else {
                return new SimpleDateFormat("dd/MM", Locale.getDefault()).format(date);
            }
        } catch (Exception e) {
            return "";
        }
    }
}