package com.lynkx.matchme.presentation.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.lynkx.matchme.R;
import com.lynkx.matchme.domain.model.DemandeContact;
import java.util.List;

/**
 * Adaptateur de la couche Présentation orchestrant spécifiquement l'affichage des demandes de contact reçues (entrantes).
 * Cette classe assure la liaison visuelle au sein d'un RecyclerView et délègue le traitement des interactions 
 * d'approbation ou de rejet des invitations à travers un contrat d'écoute dédié (Callback).
 *
 * @author LYNKX Development Team
 * @see androidx.recyclerview.widget.RecyclerView.Adapter
 */
public class ReceivedRequestAdapter extends RecyclerView.Adapter<ReceivedRequestAdapter.ViewHolder> {

    /** Liste contenant les entités métiers de demandes entrantes au format {@link DemandeContact}. */
    private final List<DemandeContact> demandes;
    
    /** Instance de l'écouteur d'événements délégué pour intercepter et propager les décisions de l'utilisateur. */
    private final OnRequestListener listener;

    /**
     * Interface de programmation (Callback) formalisant le contrat d'écoute 
     * pour les actions d'acceptation ou de refus d'une invitation reçue.
     */
    public interface OnRequestListener {
        /**
         * Déclenché lors du clic sur l'action d'acceptation de la demande de contact.
         *
         * @param demande L'entité {@link DemandeContact} acceptée par l'utilisateur.
         */
        void onAccept(DemandeContact demande);

        /**
         * Déclenché lors du clic sur l'action de refus de la demande de contact.
         *
         * @param demande L'entité {@link DemandeContact} déclinée par l'utilisateur.
         */
        void onRefuse(DemandeContact demande);
    }

    /**
     * Constructeur principal initialisant l'adaptateur avec la collection de demandes reçues et son écouteur d'actions.
     *
     * @param demandes La liste des structures de demandes de contact entrantes à lier à l'écran.
     * @param listener L'écouteur d'interactions {@link OnRequestListener} associé aux boutons de décision.
     */
    public ReceivedRequestAdapter(List<DemandeContact> demandes, OnRequestListener listener) {
        this.demandes = demandes;
        this.listener = listener;
    }

    /**
     * Gonfle le layout XML représentatif d'une cellule de demande de contact reçue et instancie son ViewHolder.
     *
     * @param parent   Le conteneur ViewGroup parent.
     * @param viewType Le type de vue de l'élément de liste.
     * @return Une nouvelle instance de {@link ViewHolder} initialisée sur sa vue racine.
     */
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_contact_request, parent, false);
        return new ViewHolder(v);
    }

    /**
     * Lie les propriétés de l'entité de demande reçue aux composants graphiques de la cellule.
     * <p>
     * <b>Liaison de données :</b> Extrait le pseudonyme de l'expéditeur ainsi que le message d'introduction 
     * initial, puis associe les déclencheurs asynchrones de clics sur les composants d'acceptation et de refus.
     * </p>
     *
     * @param holder   Le conteneur de vue (ViewHolder) à mettre à jour.
     * @param position L'index absolu de l'élément courant au sein de la liste.
     */
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DemandeContact demande = demandes.get(position);

        holder.tvPseudo.setText(demande.getExpediteur().getPseudo());
        holder.tvMessage.setText(demande.getMessageInitial());

        // Câblage de l'action d'approbation de l'invitation
        holder.btnAccept.setOnClickListener(v -> {
            if (listener != null) listener.onAccept(demande);
        });

        // Câblage de l'action de rejet de l'invitation
        holder.btnRefuse.setOnClickListener(v -> {
            if (listener != null) listener.onRefuse(demande);
        });
    }

    /**
     * Évalue le nombre total d'invitations entrantes enregistrées au sein de la collection gérée par l'adaptateur.
     *
     * @return La taille actuelle du jeu de données actif.
     */
    @Override
    public int getItemCount() {
        return demandes.size();
    }

    /**
     * Cache de composants graphiques (ViewHolder) mémorisant les pointeurs vers les widgets XML 
     * d'une ligne de demande reçue afin d'éviter les appels répétés à {@code findViewById}.
     */
    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvPseudo, tvMessage;
        Button btnAccept, btnRefuse;
        ImageView ivAvatar;

        /**
         * Associe les variables d'affichage aux widgets correspondants décrits dans le fichier layout XML.
         *
         * @param itemView La vue racine gonflée rattachée à la ligne de la liste.
         */
        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvPseudo = itemView.findViewById(R.id.tvPseudoRequest);
            tvMessage = itemView.findViewById(R.id.tvMessageRequest);
            btnAccept = itemView.findViewById(R.id.btnAcceptRequest);
            btnRefuse = itemView.findViewById(R.id.btnRefuseRequest);
            ivAvatar = itemView.findViewById(R.id.ivUserAvatar);
        }
    }
}