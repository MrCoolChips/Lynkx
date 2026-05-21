package com.lynkx.matchme.presentation.contact.liste;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.lynkx.matchme.R;
import com.lynkx.matchme.data.local.SessionManager;
import com.lynkx.matchme.presentation.adapter.ContactAdapter;
import com.lynkx.matchme.presentation.message.conversation.ConversationActivity;
import com.lynkx.matchme.util.DialogHelper;

import org.json.JSONArray;
import java.util.List;
import java.util.Map;

/**
 * Activité de la couche Présentation orchestrant l'affichage, le filtrage et la modération de la liste des contacts confirmés.
 * <p>
 * Cette classe collabore avec un {@link ContactsViewModel} selon le modèle architectural MVVM. Elle prend en charge 
 * la recherche par sous-chaîne en temps réel, la transition animée vers l'écran de discussion, ainsi que l'exécution 
 * de traitements par lots (Batch Operations) pour le blocage ou la suppression multiple d'interlocuteurs.
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.appcompat.app.AppCompatActivity
 */
public class ContactsActivity extends AppCompatActivity {

    /** Instance du ViewModel gérant la logique applicative et l'état de synchronisation des contacts. */
    private ContactsViewModel viewModel;
    
    /** Composant de liste optimisé affichant l'ensemble des contacts filtrés ou nominaux. */
    private RecyclerView recyclerView;
    
    /** Conteneur graphique alternatif (Empty State) affiché en l'absence de données valides ou de correspondance. */
    private LinearLayout emptyState;
    
    /** Gestionnaire de persistance local utilisé pour extraire les données d'identification de la session active. */
    private SessionManager sessionManager;
    
    /** Adaptateur personnalisé pilotant le liage des données JSON et le suivi des éléments sélectionnés. */
    private ContactAdapter contactAdapter;
    
    /** Fenêtre modale de chargement affichée lors des traitements asynchrones de modération par lots. */
    private AlertDialog loadingDialog;

    /** Champ de saisie textuelle permettant d'effectuer un filtrage dynamique des profils affichés. */
    private EditText etSearch;

    /**
     * Initialise l'activité, configure l'arborescence graphique, câble le ViewModel et abonne 
     * l'interface utilisateur aux LiveData observables.
     *
     * @param savedInstanceState État de l'instance sauvegardé pour la restauration de l'activité.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_contact_list);

        recyclerView = findViewById(R.id.recycler_contacts);
        emptyState = findViewById(R.id.empty_state);
        etSearch = findViewById(R.id.et_search);
        sessionManager = new SessionManager(this);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        viewModel = new ViewModelProvider(this).get(ContactsViewModel.class);

        findViewById(R.id.btn_back_contacts).setOnClickListener(v -> finish());

        setupSearchListener();

        // Gestion de la suppression groupée des contacts sélectionnés
        findViewById(R.id.btn_delete_all).setOnClickListener(v -> {
            if (contactAdapter == null) return;

            List<String> selectedIds = contactAdapter.getSelectedIds();

            if (selectedIds.isEmpty()) {
                DialogHelper.showError(this, getString(R.string.dialog_select_error_title), getString(R.string.dialog_select_delete_error));
                return;
            }

            DialogHelper.showConfirmation(this,
                    getString(R.string.dialog_delete_title),
                    getString(R.string.dialog_delete_message, selectedIds.size()),
                    () -> {
                        String myId = sessionManager.getIdUser();
                        loadingDialog = DialogHelper.showLoading(this, getString(R.string.loading_deleting));
                        for (String targetId : selectedIds) {
                            viewModel.deleteContact(myId, targetId);
                        }
                    }
            );
        });

        // Gestion du blocage groupé des contacts sélectionnés
        findViewById(R.id.btn_block_all).setOnClickListener(v -> {
            if (contactAdapter == null) return;

            List<String> selectedIds = contactAdapter.getSelectedIds();
            Map<String, String> selectedPseudos = contactAdapter.getSelectedPseudos();

            if (selectedIds.isEmpty()) {
                DialogHelper.showError(this, getString(R.string.dialog_select_error_title), getString(R.string.dialog_select_block_error));
                return;
            }

            DialogHelper.showConfirmation(this,
                    getString(R.string.dialog_block_contacts_title),
                    getString(R.string.dialog_block_contacts_message, selectedIds.size()),
                    () -> {
                        String myId = sessionManager.getIdUser();
                        loadingDialog = DialogHelper.showLoading(this, getString(R.string.loading_blocking));
                        for (String targetId : selectedIds) {
                            String pseudo = selectedPseudos.getOrDefault(targetId, "");
                            viewModel.blockContact(myId, targetId, pseudo);
                        }
                    }
            );
        });

        // Observation réactive du flux de chargement de la liste des contacts
        viewModel.contactsResponse.observe(this, response -> {
            if (response != null) {
                String agree = response.optString("agree", "1");
                if (agree.equals("0")) {
                    // Prise en charge polymorphe des variations structurelles du tableau JSON distant
                    JSONArray contactsArray = response.optJSONArray("contacts");
                    if (contactsArray == null) contactsArray = response.optJSONArray("liste");

                    if (contactsArray != null && contactsArray.length() > 0) {
                        contactAdapter = new ContactAdapter(contactsArray, this::openConversation);
                        recyclerView.setAdapter(contactAdapter);

                        recyclerView.setVisibility(View.VISIBLE);
                        emptyState.setVisibility(View.GONE);
                    } else {
                        showEmptyState();
                    }
                } else {
                    showEmptyState();
                }
            } else {
                showEmptyState();
            }
        });

        // Observation réactive du diagnostic d'effacement de la liaison
        viewModel.deleteSuccess.observe(this, success -> {
            if (loadingDialog != null && loadingDialog.isShowing()) {
                loadingDialog.dismiss();
            }

            if (success) {
                DialogHelper.showFlashSuccess(this, getString(R.string.flash_updated_title), getString(R.string.flash_updated_message), this::loadData);
            } else {
                DialogHelper.showError(this, getString(R.string.error_server_title), getString(R.string.error_delete_contacts_message));
            }
        });

        // Observation réactive du diagnostic d'application du filtre de blocage
        viewModel.blockSuccess.observe(this, success -> {
            if (loadingDialog != null && loadingDialog.isShowing()) {
                loadingDialog.dismiss();
            }

            if (success) {
                DialogHelper.showFlashSuccess(this, getString(R.string.flash_blocked_title), getString(R.string.flash_blocked_message), this::loadData);
            } else {
                DialogHelper.showError(this, getString(R.string.error_server_title), getString(R.string.error_block_contacts_message));
            }
        });

        loadData();
    }

    /**
     * Initialise l'écouteur de saisie sur le widget de recherche.
     * Déclenche un filtrage synchrone au sein de l'adaptateur et ajuste dynamiquement l'état graphique de l'écran.
     */
    private void setupSearchListener() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (contactAdapter != null) {
                    // Application du filtre de recherche localisé (insensible à la casse)
                    contactAdapter.filter(s.toString());

                    // Basculement vers l'état vide si le filtrage n'aboutit à aucun résultat
                    if (contactAdapter.getItemCount() == 0) {
                        recyclerView.setVisibility(View.GONE);
                        emptyState.setVisibility(View.VISIBLE);
                    } else {
                        recyclerView.setVisibility(View.VISIBLE);
                        emptyState.setVisibility(View.GONE);
                    }
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    /**
     * Extrait les informations d'identification de la session locale et amorce 
     * le chargement des données auprès du ViewModel.
     */
    private void loadData() {
        String myId = sessionManager.getIdUser();
        if (myId != null && !myId.isEmpty()) {
            viewModel.loadContacts(myId);
        } else {
            showEmptyState();
        }
    }

    /**
     * Formule un Intent explicite et initialise la transition vers l'écran de conversation.
     *
     * @param contactId L'identifiant public unique du contact sélectionné.
     * @param pseudo    Le pseudonyme d'affichage associé.
     */
    private void openConversation(String contactId, String pseudo) {
        Intent intent = new Intent(this, ConversationActivity.class);
        intent.putExtra("id_contacte", Integer.parseInt(contactId));
        intent.putExtra("pseudo_contacte", pseudo);
        intent.putExtra("dernier_msg", "");
        startActivity(intent);
        // Application d'une animation fluide de transition (Fade-in / Fade-out)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    /**
     * Force le basculement de l'interface graphique vers l'état d'affichage alternatif vide (Empty State).
     */
    private void showEmptyState() {
        recyclerView.setVisibility(View.GONE);
        emptyState.setVisibility(View.VISIBLE);
    }
}