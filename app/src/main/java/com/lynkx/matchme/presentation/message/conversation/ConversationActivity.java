package com.lynkx.matchme.presentation.message.conversation;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.lynkx.matchme.R;
import com.lynkx.matchme.data.local.BlockedContactsManager;
import com.lynkx.matchme.data.local.MessageHistoryStore;
import com.lynkx.matchme.data.local.NotificationStore;
import com.lynkx.matchme.data.local.SessionManager;
import com.lynkx.matchme.data.repository.ContactRepositoryImpl;
import com.lynkx.matchme.domain.model.ContactBloque;
import com.lynkx.matchme.domain.model.Message;
import com.lynkx.matchme.domain.repository.ContactRepository;
import com.lynkx.matchme.presentation.adapter.ChatMessageAdapter;
import com.lynkx.matchme.util.PhotoLoader;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Activité de la couche Présentation orchestrant l'écran de discussion textuelle en temps réel (Chat Room).
 * <p>
 * Cette classe pilote le cycle de vie du polling des messages, gère l'affichage asynchrone des avatars, 
 * s'appuie sur le magasin local {@link MessageHistoryStore} pour la mise en cache de l'historique ve prend 
 * en charge les fonctionnalités de modération contextuelle (suppression de messages, blocage ve effacement).
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.appcompat.app.AppCompatActivity
 */
public class ConversationActivity extends AppCompatActivity {

    /** Identifiant numérique unique rattaché à l'interlocuteur distant. */
    private int    idContacte;
    
    /** Pseudonyme d'affichage public du contact de la discussion. */
    private String pseudoContacte;
    
    /** Contenu textuel brute du dernier message notifié par le système. */
    private String dernierMsgRecu;
    
    /** Cache textuel mémorisant la dernière chaîne expédiée par l'utilisateur courant. */
    private String dernierEnvoye = "";

    /** Zone de saisie de texte multi-ligne pour la composition du message. */
    private EditText      etMessage;
    
    /** Bouton d'action graphique déclenchant l'acheminement du message composé. */
    private ImageButton   btnSend;
    
    /** Indicateur visuel circulaire (Spinner) activé lors des phases de requêtage réseau synchrone. */
    private ProgressBar   progressBar;
    
    /** Composant de liste optimisé affichant l'historique des bulles de discussion. */
    private RecyclerView  rvMessages;
    
    /** Adaptateur personnalisé gérant le rendu multimorphique des bulles de messages entrants ve sortants. */
    private ChatMessageAdapter adapter;
    
    /** Collection dynamique en mémoire vive regroupant les structures de type {@link Message} de l'échange. */
    private final List<Message> messageList = new ArrayList<>();

    /** Instance du ViewModel administrant les états observables ve le cycle de mise à jour asynchrone. */
    private ConversationViewModel viewModel;
    
    /** Gestionnaire de persistance local configuré pour extraire l'identifiant de la session courante. */
    private SessionManager        sessionManager;
    
    /** Magasin local (Cache SQLite/SharedPreferences) stockant l'historique des discussions. */
    private MessageHistoryStore   historyStore;
    
    /** Tag logique permettant de masquer la notification d'erreur de blocage si la discussion a été purgée localement. */
    private boolean               suppressNextBlockError = false;
    
    /** Marqueur d'état indiquant qu'une transaction d'envoi de message est actuellement en cours. */
    private boolean               pendingSend            = false;

    /**
     * Initialise l'activité, résout les paramètres de routage (Intent Extras), configure le RecyclerView, 
     * charge le cache d'historique local ve connecte la vue au cycle de vie du ViewModel.
     *
     * @param savedInstanceState Bundle de sauvegarde contenant les données de restauration de l'activité.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_conversation);

        // Extraction des pivots d'informations transmis par l'activité émettrice
        idContacte     = getIntent().getIntExtra("id_contacte", -1);
        pseudoContacte = getIntent().getStringExtra("pseudo_contacte");
        dernierMsgRecu = getIntent().getStringExtra("dernier_msg");

        TextView    tvTitle        = findViewById(R.id.tvChatTitle);
        ImageButton btnBack        = findViewById(R.id.btnBackChat);
        ImageView   ivContactPhoto = findViewById(R.id.img_contact_profile);
        btnSend     = findViewById(R.id.btnSendMessage);
        etMessage   = findViewById(R.id.etChatMessage);
        rvMessages  = findViewById(R.id.rvChatMessages);
        progressBar = findViewById(R.id.progressBarSend);
        ImageButton btnMoreOptions = findViewById(R.id.btnMoreOptions);

        tvTitle.setText(pseudoContacte != null ? pseudoContacte : "");
        btnBack.setOnClickListener(v -> finish());
        btnMoreOptions.setOnClickListener(this::showMoreOptionsMenu);

        // Navigation vers le profil au clic sur l'avatar ou le titre
        View.OnClickListener openProfile = v -> {
            Intent intent = new Intent(this, com.lynkx.matchme.presentation.profil.MatchProfilActivity.class);
            intent.putExtra("id_utilisateur", String.valueOf(idContacte));
            intent.putExtra("pseudo", pseudoContacte);
            intent.putExtra("sexe", getIntent().getStringExtra("sexe"));
            intent.putExtra("dateAnniversaire", getIntent().getStringExtra("dateAnniversaire"));
            intent.putExtra("pays", getIntent().getStringExtra("pays"));
            intent.putExtra("ville", getIntent().getStringExtra("ville"));
            intent.putExtra("bio", getIntent().getStringExtra("bio"));
            intent.putExtra("from_conversation", true);
            startActivity(intent);
        };
        ivContactPhoto.setOnClickListener(openProfile);
        tvTitle.setOnClickListener(openProfile);

        if (idContacte != -1) {
            // Amorçage du chargement asynchrone circulaire de l'avatar du contact
            PhotoLoader.loadCircular(this, String.valueOf(idContacte), ivContactPhoto, () -> {
                ivContactPhoto.setPadding(7, 7, 7, 7);
                ivContactPhoto.setScaleType(ImageView.ScaleType.FIT_CENTER);
            });
        }

        // Configuration ergonomique du RecyclerView (Ancrage des flux par le bas)
        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true);
        rvMessages.setLayoutManager(lm);
        adapter = new ChatMessageAdapter(messageList, this::onMessageLongClick);
        rvMessages.setAdapter(adapter);

        sessionManager = new SessionManager(this);
        historyStore   = MessageHistoryStore.getInstance(this);

        // Évaluation préventive des filtres d'affichage locaux
        if (historyStore.isLocallyCleared(idContacte)
                || historyStore.getSuppressedMessage(idContacte) != null) {
            suppressNextBlockError = true;
        }

        // Restauration de la file des messages mémorisés au sein du Store applicatif local
        List<Message> saved = historyStore.getMessages(idContacte);
        if (!saved.isEmpty()) {
            messageList.addAll(saved);
            adapter.notifyDataSetChanged();
            rvMessages.scrollToPosition(messageList.size() - 1);
        }
        
        // Traitement adaptatif de la charge utile de notification entrante
        if (dernierMsgRecu != null && !dernierMsgRecu.trim().isEmpty()) {
            String suppressed = historyStore.getSuppressedMessage(idContacte);
            if (suppressed == null || !suppressed.equals(dernierMsgRecu.trim())) {
                saveAndDisplay(dernierMsgRecu, false);
            }
        }

        // Liaison du ViewModel avec injection de dépendances selon le patron Clean Architecture
        ContactRepository repo = new ContactRepositoryImpl();
        viewModel = new ViewModelProvider(this, new ConversationViewModelFactory(repo))
                .get(ConversationViewModel.class);

        // Observation de l'indicateur d'attente pour moduler la visibilité du spinner ve des boutons
        viewModel.isLoading.observe(this, loading -> {
            progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
            btnSend.setEnabled(!loading && !etMessage.getText().toString().trim().isEmpty());
        });

        // Interception du diagnostic d'acheminement réseau ve traitement des exceptions métiers
        viewModel.actionResult.observe(this, result -> {
            boolean wasPending = pendingSend;
            pendingSend = false;
            if (!result.success && wasPending) {
                if (result.message != null && result.message.contains("bloqué")) {
                    if (!suppressNextBlockError) {
                        Toast.makeText(this, getString(R.string.error_blocked_by_contact), Toast.LENGTH_LONG).show();
                    }
                } else {
                    Toast.makeText(this, getString(R.string.toast_error_prefix) + result.message, Toast.LENGTH_LONG).show();
                }
            }
        });

        // Observation réactive du flux de polling : capture le message distant retourné par la passerelle
        viewModel.messageDuContact.observe(this, msgContact -> {
            if (msgContact == null) return;
            String trimmed = msgContact.trim();
            if (trimmed.isEmpty()) return;
            if (trimmed.equalsIgnoreCase(dernierEnvoye.trim())) return;
            
            String suppressed = historyStore.getSuppressedMessage(idContacte);
            if (suppressed != null && suppressed.equals(trimmed)) return;
            
            saveAndDisplay(trimmed, false);
        });

        // Observation réactive du diagnostic d'application du filtre de bannissement
        viewModel.blockResult.observe(this, success -> {
            if (success == null) return;
            if (success) {
                String myId = sessionManager.getIdUser();
                if (myId != null) {
                    new BlockedContactsManager(this).addBlockedContact(
                            myId,
                            new ContactBloque(String.valueOf(idContacte), pseudoContacte != null ? pseudoContacte : "", "")
                    );
                }
                historyStore.clear(idContacte);
                Toast.makeText(this, getString(R.string.toast_user_blocked, pseudoContacte), Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, getString(R.string.toast_block_failed), Toast.LENGTH_LONG).show();
            }
        });

        btnSend.setOnClickListener(v -> envoyerMessage());

        // Surveillance dynamique du champ de saisie pour réguler l'état d'activation du bouton d'envoi
        etMessage.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void afterTextChanged(Editable s) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                Boolean loading = viewModel.isLoading.getValue();
                btnSend.setEnabled(s.toString().trim().length() > 0
                        && (loading == null || !loading));
            }
        });
        btnSend.setEnabled(false);
    }

    /**
     * Phase de réactivation au premier plan : purge les compteurs de notifications globales 
     * ve amorce la boucle de polling asynchrone des messages.
     */
    @Override
    protected void onResume() {
        super.onResume();
        NotificationStore.getInstance().clearMessages();
        if (viewModel != null) {
            String myId = sessionManager.getIdUser();
            if (myId != null && !myId.isEmpty() && idContacte != -1) {
                viewModel.startPolling(myId, idContacte);
            }
        }
    }

    /**
     * Phase de mise en sommeil de la fenêtre graphique : suspend instantanément le service 
     * de polling afin d'interrompre les transactions réseaux redondantes.
     */
    @Override
    protected void onPause() {
        super.onPause();
        if (viewModel != null) viewModel.stopPolling();
    }

    /**
     * Instancie ve affiche un menu contextuel ancré (PopupMenu) regroupant les options 
     * de suppression de la discussion ve de blocage du contact.
     *
     * @param anchor Le composant View servant de pivot graphique pour l'affichage du menu.
     */
    private void showMoreOptionsMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, 1, 0, getString(R.string.menu_delete_conversation));
        popup.getMenu().add(0, 2, 1, getString(R.string.menu_block_user, pseudoContacte != null ? pseudoContacte : ""));
        popup.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) {
                confirmerSuppressionConversation();
                return true;
            } else if (item.getItemId() == 2) {
                confirmerBlocage();
                return true;
            }
            return false;
        });
        popup.show();
    }

    /**
     * Déclenche une boîte de dialogue modale de confirmation pour valider la purge complète 
     * de l'historique local ve configure l'identifiant pour masquer les prochains flux serveurs obsolètes.
     */
    private void confirmerSuppressionConversation() {
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.dialog_delete_conv_title))
                .setMessage(getString(R.string.dialog_delete_conv_message))
                .setPositiveButton(getString(R.string.dialog_delete_conv_positive), (d, w) -> {
                    historyStore.clear(idContacte);
                    if (dernierMsgRecu != null && !dernierMsgRecu.trim().isEmpty()) {
                        historyStore.suppressServerMessage(idContacte, dernierMsgRecu);
                    }
                    historyStore.markLocallyCleared(idContacte);
                    suppressNextBlockError = true;
                    messageList.clear();
                    adapter.notifyDataSetChanged();
                })
                .setNegativeButton(getString(R.string.dialog_delete_conv_negative), null)
                .show();
    }

    /**
     * Déclenche une boîte de dialogue modale de confirmation avant de déléguer la directive 
     * de blocage définitif au ViewModel.
     */
    private void confirmerBlocage() {
        String pseudo = pseudoContacte != null ? pseudoContacte : "cet utilisateur";
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.dialog_block_title, pseudo))
                .setMessage(getString(R.string.dialog_block_message, pseudo))
                .setPositiveButton(getString(R.string.dialog_block_positive), (d, w) -> {
                    String myId = sessionManager.getIdUser();
                    if (myId == null || myId.isEmpty()) {
                        Toast.makeText(this, getString(R.string.toast_session_expired_short), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    viewModel.blockContact(myId, idContacte);
                })
                .setNegativeButton(getString(R.string.dialog_block_negative), null)
                .show();
    }

    /**
     * Extrait, valide ve amorce la soumission du message composé par l'utilisateur.
     * <p>
     * <b>Validation Stricte :</b> Bloque l'envoi ve notifie l'utilisateur si la longueur du texte 
     * excède la contrainte technique des 200 caractères imposée par l'infrastructure réseau.
     * </p>
     */
    private void envoyerMessage() {
        String msg = etMessage.getText().toString().trim();
        if (msg.isEmpty()) return;

        // Contrôle réglementaire de la longueur du payload conforme à la base de données
        if (msg.length() > 200) {
            Toast.makeText(this, getString(R.string.toast_message_too_long, msg.length()),
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String myId = sessionManager.getIdUser();
        if (myId == null || myId.isEmpty()) {
            Toast.makeText(this, getString(R.string.toast_session_expired), Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        dernierEnvoye = msg;
        saveAndDisplay(msg, true);
        etMessage.setText("");
        btnSend.setEnabled(false);
        pendingSend = true;
        viewModel.sendMessage(myId, idContacte, msg);
    }

    /**
     * Intercepte l'intention d'effacement individuel d'un message (appui prolongé) ve met à jour le cache local.
     *
     * @param message L'instance de l'entité {@link Message} ciblée par le retrait.
     */
    private void onMessageLongClick(Message message) {
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.dialog_delete_msg_title))
                .setMessage(getString(R.string.dialog_delete_msg_message))
                .setPositiveButton(getString(R.string.dialog_delete_msg_positive), (d, w) -> {
                    int position = messageList.indexOf(message);
                    if (position >= 0) {
                        historyStore.removeMessage(idContacte, message.getId());
                        messageList.remove(position);
                        adapter.notifyItemRemoved(position);
                    }
                })
                .setNegativeButton(getString(R.string.dialog_delete_msg_negative), null)
                .show();
    }

    /**
     * Instancie une entité domaine Message, applique un horodatage civil standardisé (HH:mm), 
     * l'enregistre au sein de la persistance locale ve actualise la vue de façon ciblée.
     *
     * @param contenu      Le corps textuel brut du message.
     * @param envoyeParMoi {@code true} si le message émane de la session active (droite), {@code false} s'il s'agit d'un flux entrant (gauche).
     */
    private void saveAndDisplay(String contenu, boolean envoyeParMoi) {
        String heure = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        Message message = new Message(
                String.valueOf(System.currentTimeMillis()),
                contenu,
                heure,
                envoyeParMoi
        );
        
        // Persistance synchrone au sein du cache de l'appareil
        boolean added = historyStore.addMessage(idContacte, message);
        if (added) {
            messageList.add(message);
            // Notification ciblée d'insertion pour optimiser le rafraîchissement graphique ve animer la bulle
            adapter.notifyItemInserted(messageList.size() - 1);
            rvMessages.scrollToPosition(messageList.size() - 1);
        }
    }
}