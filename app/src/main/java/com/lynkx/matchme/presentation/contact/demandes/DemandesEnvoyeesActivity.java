package com.lynkx.matchme.presentation.contact.demandes;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.lynkx.matchme.R;
import com.lynkx.matchme.data.local.SentRequestStore;
import com.lynkx.matchme.data.local.SessionManager;
import com.lynkx.matchme.data.remote.ContactApi;
import com.lynkx.matchme.util.PhotoLoader;

import java.util.List;

/**
 * Activité de la couche Présentation orchestrant l'affichage et la révocation des demandes de contact émises (sortantes).
 * <p>
 * Cette classe interroge le magasin de persistance local pour lister les invitations en attente, pilote la suppression 
 * synchrone des requêtes via la couche réseau asynchrone et actualise dynamiquement l'interface graphique (RecyclerView) 
 * avec prise en charge d'un état alternatif vide (Empty State).
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.appcompat.app.AppCompatActivity
 */
public class DemandesEnvoyeesActivity extends AppCompatActivity {

    /** Conteneur de mise en page (Layout) alternatif affiché lorsque la liste de requêtes est vide (Empty State). */
    private LinearLayout layoutEmpty;
    
    /** Composant de liste optimisé affichant la collection des invitations sortantes. */
    private RecyclerView recyclerView;
    
    /** Identifiant public unique de l'utilisateur connecté extrait de la session courante. */
    private String myId;

    /**
     * Initialise l'activité, configure l'arborescence graphique, résout la session et câble les boutons d'action de base.
     *
     * @param savedInstanceState État de l'instance sauvegardé pour la reconstruction de l'activité.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sent_requests);

        layoutEmpty  = findViewById(R.id.layout_empty_sent_requests);
        recyclerView = findViewById(R.id.recycler_sent_requests);
        myId = new SessionManager(this).getIdUser();

        // Assignation d'un gestionnaire de mise en page linéaire standard pour le RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        findViewById(R.id.btn_back_contact).setOnClickListener(v -> finish());
    }

    /**
     * Cycle de vie récurrent : invoqué lorsque l'activité passe au premier plan. 
     * Force la resynchronisation et le rafraîchissement des données graphiques.
     */
    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    /**
     * Extrait la liste actualisée des invitations depuis la persistance locale et ajuste les masques de visibilité.
     * <p>
     * <b>Gestion UX :</b> Si la collection est vide, le RecyclerView est masqué au profit du layout de repli. 
     * Dans le cas contraire, un nouvel adaptateur typé {@link SentRequestAdapter} est instancié et lié au composant.
     * </p>
     */
    private void refresh() {
        if (myId == null) return;

        // On lance une synchronisation en arrière-plan pour nettoyer les demandes acceptées
        new Thread(() -> {
            try {
                String json = ContactApi.getContactList(myId);
                if (json != null && !json.trim().isEmpty() && !json.trim().startsWith("<")) {
                    org.json.JSONObject root = new org.json.JSONObject(json.trim());
                    org.json.JSONArray contacts = root.optJSONArray("contacts");
                    if (contacts == null) contacts = root.optJSONArray("liste");

                    if (contacts != null) {
                        SentRequestStore store = SentRequestStore.getInstance(this);
                        for (int i = 0; i < contacts.length(); i++) {
                            String cid = contacts.getJSONObject(i).optString("id_contacte", "");
                            if (!cid.isEmpty()) {
                                store.remove(myId, cid); // On supprime si c'est devenu un contact
                            }
                        }
                    }
                }
            } catch (Exception ignored) {}

            // Une fois le nettoyage fini, on rafraîchit l'UI sur le thread principal
            runOnUiThread(() -> {
                List<SentRequestStore.SentRequest> list = SentRequestStore.getInstance(this).getAll(myId);
                if (list.isEmpty()) {
                    layoutEmpty.setVisibility(View.VISIBLE);
                    recyclerView.setVisibility(View.GONE);
                } else {
                    layoutEmpty.setVisibility(View.GONE);
                    recyclerView.setVisibility(View.VISIBLE);
                    recyclerView.setAdapter(new SentRequestAdapter(list, this::onWithdraw));
                }
            });
        }).start();
    }

    /**
     * Orchestre l'annulation et le retrait d'une demande de contact ciblée.
     * <p>
     * <b>Multi-Threading :</b> Lance un thread d'arrière-plan autonome pour exécuter l'appel réseau 
     * synchrone de révocation. En cas de succès nominal du protocole, l'invitation est purgée du Store local 
     * puis l'interface est mise à jour sur le thread principal (UI Thread).
     * </p>
     *
     * @param req L'entité {@link SentRequestStore.SentRequest} à révoquer et à supprimer des registres.
     */
    private void onWithdraw(SentRequestStore.SentRequest req) {
        if (myId == null) return;
        new Thread(() -> {
            try {
                // Invocation du script distant de rupture de la liaison
                ContactApi.withdrawRequest(myId, Integer.parseInt(req.targetId));
                
                // Nettoyage de la base de données ou cache local de l'application
                SentRequestStore.getInstance(this).remove(myId, req.targetId);
                
                // Redirection obligatoire sur le thread UI pour rafraîchir l'affichage des lignes
                runOnUiThread(this::refresh);
            } catch (Exception e) {
                Log.e("DemandesEnvoyees", "withdrawRequest: " + e.getMessage());
                runOnUiThread(() ->
                        Toast.makeText(this, getString(R.string.toast_error_prefix) + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    /**
     * Adaptateur interne imbriqué (Miroir) assurant le liage des données de demandes émises aux cellules du RecyclerView.
     */
    private static class SentRequestAdapter extends RecyclerView.Adapter<SentRequestAdapter.VH> {

        /**
         * Interface de programmation locale formalisant l'écoute de l'intention d'annulation d'une requête.
         */
        interface OnWithdrawListener {
            /**
             * Invoqué lors du clic de validation sur l'élément d'annulation de la cellule.
             *
             * @param req La demande d'invitation sortante ciblée.
             */
            void onWithdraw(SentRequestStore.SentRequest req);
        }

        /** Liste de données contenant les requêtes envoyées indexées par le Store local. */
        private final List<SentRequestStore.SentRequest> items;
        
        /** Instance du listener délégué rattaché à l'action d'annulation. */
        private final OnWithdrawListener withdrawListener;

        /**
         * Initialise l'adaptateur avec sa collection d'éléments et son callback d'interaction.
         *
         * @param items            La liste ordonnée des requêtes à afficher.
         * @param withdrawListener Le gestionnaire d'événements interceptant les demandes de retrait.
         */
        SentRequestAdapter(List<SentRequestStore.SentRequest> items,
                           OnWithdrawListener withdrawListener) {
            this.items = items;
            this.withdrawListener = withdrawListener;
        }

        /**
         * Gonfle le layout XML propre à une ligne de demande envoyée et instancie son ViewHolder.
         *
         * @param parent   Le conteneur ViewGroup parent.
         * @param viewType Le type de vue de l'élément de liste.
         * @return Une nouvelle instance de {@link VH} configurée.
         */
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_sent_request, parent, false);
            return new VH(v);
        }

        /**
         * Lie les attributs de la demande émise aux composants textuels et graphiques de la cellule.
         * <p>
         * <b>Rendu des Avatars :</b> Assigne un placeholder par défaut, puis initialise le chargement 
         * asynchrone distant de l'avatar circulaire de l'utilisateur destinataire via l'utilitaire de décodage.
         * </p>
         *
         * @param holder   Le conteneur de vue de la cellule à mettre à jour.
         * @param position L'index absolu de l'élément courant au sein de la liste.
         */
        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            SentRequestStore.SentRequest req = items.get(position);
            holder.tvPseudo.setText(req.pseudo);
            holder.tvMessage.setText(req.message);

            // Initialisation de l'icône par défaut de remplacement (Placeholder)
            holder.ivAvatar.setImageResource(R.drawable.ic_user);
            holder.ivAvatar.setImageTintList(null);
            
            // Chargement de l'image de profil réelle du destinataire
            PhotoLoader.loadCircular(
                    holder.itemView.getContext(),
                    req.targetId,
                    holder.ivAvatar,
                    () -> holder.ivAvatar.setImageResource(R.drawable.ic_user)
            );

            holder.btnWithdraw.setOnClickListener(v -> {
                if (withdrawListener != null) withdrawListener.onWithdraw(req);
            });
        }

        /**
         * Évalue le volume de données actuellement pris en charge par l'adaptateur de liste.
         *
         * @return Le nombre total de requêtes sortantes mémorisées.
         */
        @Override
        public int getItemCount() { return items != null ? items.size() : 0; }

        /**
         * Cache de composants (ViewHolder) maintenant les pointeurs sur les widgets XML d'une ligne 
         * de demande émise afin d'optimiser le recyclage visuel des cellules.
         */
        static class VH extends RecyclerView.ViewHolder {
            TextView   tvPseudo, tvMessage, btnWithdraw;
            ImageView ivAvatar;

            /**
             * Associe les variables aux widgets correspondants du fichier layout XML.
             *
             * @param itemView La vue racine gonflée associée à la cellule de liste.
             */
            VH(@NonNull View itemView) {
                super(itemView);
                tvPseudo    = itemView.findViewById(R.id.tv_pseudo_envoyee);
                tvMessage   = itemView.findViewById(R.id.tv_message_envoyee);
                btnWithdraw = itemView.findViewById(R.id.btn_withdraw);
                ivAvatar    = itemView.findViewById(R.id.ivAvatarEnvoyee);
            }
        }
    }
}