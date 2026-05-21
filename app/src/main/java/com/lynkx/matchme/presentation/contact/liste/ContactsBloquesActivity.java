package com.lynkx.matchme.presentation.contact.liste;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.lynkx.matchme.R;
import com.lynkx.matchme.presentation.adapter.ContactBloqueAdapter;

/**
 * Activité dédiée à la consultation de la liste noire de l'utilisateur.
 * <p>
 * <b>Fonctionnalités :</b>
 * <ul>
 * <li>Récupération et affichage de la liste des contacts bloqués via le ViewModel.</li>
 * <li>Affichage d'un état vide spécifique lorsqu'aucun utilisateur n'est bloqué.</li>
 * </ul>
 * </p>
 * <p>
 * <b>Note :</b> Le déblocage n'est pas disponible faute de support côté API.
 * Cette fonctionnalité pourra être activée dès qu'un endpoint dédié sera exposé
 * par le serveur LYNKX.
 * </p>
 *
 * @author LYNKX Development Team
 */
public class ContactsBloquesActivity extends AppCompatActivity {

    /** ViewModel gérant la lecture du stockage local des contacts bloqués */
    private ContactsBloquesViewModel viewModel;

    /** Liste graphique des contacts */
    private RecyclerView rvContacts;

    /** Layout d'information affiché si la liste noire est vide */
    private LinearLayout emptyState;

    /** Identifiant de l'utilisateur actuel, passé par Intent */
    private String myId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_contacts_bloques);

        // --- 1. RÉCUPÉRATION DES PARAMÈTRES DE SESSION ---
        myId = getIntent().getStringExtra("id_user");
        Log.e("LYNKX_DEBUG", "Activity ID reçu: " + myId);

        // --- 2. INITIALISATION DE L'INTERFACE ---
        rvContacts = findViewById(R.id.rvContactsBloques);
        emptyState = findViewById(R.id.empty_state_blocked);

        if (findViewById(R.id.btnRetour) != null) {
            findViewById(R.id.btnRetour).setOnClickListener(v -> finish());
        }

        rvContacts.setLayoutManager(new LinearLayoutManager(this));

        // --- 3. CONFIGURATION DU VIEWMODEL ET OBSERVATEURS ---
        viewModel = new ViewModelProvider(this).get(ContactsBloquesViewModel.class);

        viewModel.blockedList.observe(this, list -> {
            Log.e("LYNKX_DEBUG", "Observer a reçu une liste de taille: "
                    + (list != null ? list.size() : 0));

            if (list == null || list.isEmpty()) {
                rvContacts.setVisibility(View.GONE);
                emptyState.setVisibility(View.VISIBLE);
            } else {
                rvContacts.setVisibility(View.VISIBLE);
                emptyState.setVisibility(View.GONE);

                // Adapter sans callback de déblocage — fonctionnalité non disponible côté API
                ContactBloqueAdapter adapter = new ContactBloqueAdapter(list);
                rvContacts.setAdapter(adapter);
            }
        });

        // --- 4. CHARGEMENT INITIAL ---
        if (myId != null) {
            viewModel.fetchBlockedContacts(myId);
        } else {
            Log.e("LYNKX_ERROR", "L'ID utilisateur est NULL dans onCreate. Vérifier l'Intent.");
        }
    }
}