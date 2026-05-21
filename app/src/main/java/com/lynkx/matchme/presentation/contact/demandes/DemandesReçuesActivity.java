package com.lynkx.matchme.presentation.contact.demandes;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.lynkx.matchme.R;
import com.lynkx.matchme.data.local.RefusedContactStore;
import com.lynkx.matchme.data.local.SessionManager;
import com.lynkx.matchme.data.repository.ContactRepositoryImpl;
import com.lynkx.matchme.domain.model.DemandeContact;
import com.lynkx.matchme.util.PhotoLoader;

import java.util.List;

/**
 * Activité de la couche Présentation gérant l'affichage et l'évaluation des demandes de contact entrantes (reçues).
 * <p>
 * Cette classe s'appuie sur le modèle architectural MVVM en observant un {@link DemandesReçuesViewModel}.
 * Elle orchestre la mise à jour dynamique de l'interface graphique (RecyclerView) avec un état de repli (Empty State), 
 * et maintient un registre de sécurité local (RefusedContactStore) pour archiver l'état des profils refusés.
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.appcompat.app.AppCompatActivity
 */
public class DemandesReçuesActivity extends AppCompatActivity {

    /** Conteneur de mise en page (Layout) de repli affiché lorsque la liste des invitations reçues est vide. */
    private LinearLayout layoutEmpty;
    
    /** Composant de liste optimisé affichant les invitations en attente d'évaluation. */
    private RecyclerView recyclerView;
    
    /** Instance du ViewModel gérant la logique métier et la synchronisation des invitations reçues. */
    private DemandesReçuesViewModel viewModel;
    
    /** Identifiant public unique de l'utilisateur connecté extrait de la session courante. */
    private String myId;

    /**
     * Initialise l'activité, configure l'arborescence graphique, résout la session, 
     * câble le ViewModel et abonne l'interface utilisateur aux LiveData observables.
     *
     * @param savedInstanceState État de l'instance sauvegardé pour la restauration de l'activité.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_contact_requests);

        layoutEmpty  = findViewById(R.id.layout_empty_contacts);
        recyclerView = findViewById(R.id.recycler_contact_requests);
        myId = new SessionManager(this).getIdUser();

        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        findViewById(R.id.btn_back_contact).setOnClickListener(v -> finish());


        // Instanciation du ViewModel via une fabrique injectant l'implémentation du référentiel
        viewModel = new ViewModelProvider(this,
                new DemandesViewModelFactory(new ContactRepositoryImpl()))
                .get(DemandesReçuesViewModel.class);

        // Liaison de l'écouteur réactif (Observer) sur la collection de données
        viewModel.demandesList.observe(this, this::updateDisplay);

        if (myId != null) viewModel.loadDemandes(myId);
    }

    /**
     * Cycle de vie récurrent : déclenché au passage au premier plan de l'activité.
     * Force une actualisation des demandes depuis la couche de données.
     */
    @Override
    protected void onResume() {
        super.onResume();
        if (myId != null) viewModel.loadDemandes(myId);
    }

    /**
     * Actualise la visibilité des composants et met à jour l'adaptateur selon le volume de données reçu.
     *
     * @param list La collection d'entités {@link DemandeContact} mise à jour.
     */
    private void updateDisplay(List<DemandeContact> list) {
        if (list == null || list.isEmpty()) {
            layoutEmpty.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            layoutEmpty.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
            recyclerView.setAdapter(new RequestAdapter(list));
        }
    }

    /**
     * Adaptateur interne (Miroir) assurant le liage des invitations reçues aux cellules du RecyclerView.
     */
    private class RequestAdapter extends RecyclerView.Adapter<RequestAdapter.VH> {

        /** Liste de données contenant les demandes de contact entrantes. */
        private final List<DemandeContact> items;

        /**
         * Initialise l'adaptateur avec la liste de données fournie par le ViewModel.
         *
         * @param items La collection de demandes à cartographier.
         */
        RequestAdapter(List<DemandeContact> items) { this.items = items; }

        /**
         * Gonfle le layout XML représentatif d'une cellule de demande reçue et instancie son ViewHolder.
         *
         * @param parent   Le conteneur ViewGroup parent.
         * @param viewType Le type de vue de l'élément de liste.
         * @return Une nouvelle instance de {@link VH} initialisée.
         */
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_contact_request, parent, false);
            return new VH(v);
        }

        /**
         * Lie les attributs de la demande entrante aux widgets textuels et configure les actions d'approbation.
         * <p>
         * <b>Gestion de cache et Synchro :</b> L'approbation positive purge l'identifiant du registre des refus locaux, 
         * tandis que le rejet y ajoute le contact pour filtrer les futures suggestions avant de notifier le serveur.
         * </p>
         *
         * @param holder   Le conteneur de vue de la cellule à mettre à jour.
         * @param position L'index absolu de l'élément courant au sein de la liste.
         */
        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            DemandeContact d = items.get(position);
            String pseudo = d.getExpediteur() != null ? d.getExpediteur().getPseudo() : "—";
            holder.tvPseudo.setText(pseudo);
            holder.tvMessage.setText(d.getMessageInitial());

            // Configuration initiale stylisée de l'icône de remplacement (Placeholder)
            holder.ivPhoto.setImageResource(R.drawable.ic_profil);
            holder.ivPhoto.setImageTintList(ColorStateList.valueOf(Color.parseColor("#B12599")));
            
            if (d.getExpediteur() != null) {
                String userId = String.valueOf(d.getExpediteur().getId());
                // Chargement asynchrone de l'avatar circulaire réel de l'expéditeur
                PhotoLoader.loadCircular(
                        holder.itemView.getContext(),
                        userId,
                        holder.ivPhoto,
                        () -> {
                            // Restitution sécurisée du placeholder teinté en cas d'erreur de décodage
                            holder.ivPhoto.setImageResource(R.drawable.ic_profil);
                            holder.ivPhoto.setImageTintList(
                                    ColorStateList.valueOf(Color.parseColor("#B12599")));
                        }
                );
            }

            // Gestion de la validation positive de l'invitation
            holder.btnAccept.setOnClickListener(v -> {
                if (myId == null) return;

                if (d.getExpediteur() != null) {
                    // Nettoyage préventif du registre local des rejets
                    RefusedContactStore.getInstance(DemandesReçuesActivity.this)
                            .remove(myId, String.valueOf(d.getExpediteur().getId()));
                }
                viewModel.accepterDemande(myId, d);
            });

            // Gestion du rejet négatif de l'invitation
            holder.btnRefuse.setOnClickListener(v -> {
                if (myId == null) return;

                if (d.getExpediteur() != null) {
                    // Archivage local de la restriction de mise en relation
                    RefusedContactStore.getInstance(DemandesReçuesActivity.this)
                            .add(myId, String.valueOf(d.getExpediteur().getId()));
                }
                viewModel.refuserDemande(myId, d);
            });
        }

        /**
         * Évalue le nombre total d'éléments de demandes reçues enregistrés dans l'adaptateur.
         *
         * @return Le nombre total d'invitations actives à l'écran.
         */
        @Override
        public int getItemCount() { return items != null ? items.size() : 0; }

        /**
         * Cache de composants graphiques (ViewHolder) mémorisant les références des widgets XML 
         * d'une cellule pour fluidifier le défilement et éviter les appels redondants à {@code findViewById}.
         */
        class VH extends RecyclerView.ViewHolder {
            TextView  tvPseudo, tvMessage;
            Button    btnAccept, btnRefuse;
            ImageView ivPhoto;

            /**
             * Associe les variables d'affichage aux widgets correspondants du layout XML.
             *
             * @param itemView La vue racine gonflée associée à la cellule de liste.
             */
            VH(@NonNull View itemView) {
                super(itemView);
                tvPseudo  = itemView.findViewById(R.id.tvPseudoRequest);
                tvMessage = itemView.findViewById(R.id.tvMessageRequest);
                btnAccept = itemView.findViewById(R.id.btnAcceptRequest);
                btnRefuse = itemView.findViewById(R.id.btnRefuseRequest);
                ivPhoto   = itemView.findViewById(R.id.ivUserAvatar);
            }
        }
    }
}