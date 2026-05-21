package com.lynkx.matchme.presentation.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.lynkx.matchme.R;
import com.lynkx.matchme.domain.model.DemandeContact;
import com.lynkx.matchme.domain.model.Utilisateur;
import java.util.List;

/**
 * Adaptateur de la couche Présentation orchestrant l'affichage et la gestion des demandes de contact dans un RecyclerView.
 * Cette classe polymorphe prend en charge deux modes d'affichage distincts : le traitement des demandes entrantes 
 * (permettant l'acceptation ou le refus) ve le suivi des demandes sortantes (mode consultation uniquement).
 *
 * @author LYNKX Development Team
 * @see androidx.recyclerview.widget.RecyclerView.Adapter
 */
public class ContactRequestAdapter extends RecyclerView.Adapter<ContactRequestAdapter.ViewHolder> {

    /** Liste contenant les entités de type {@link DemandeContact} à lister à l'écran. */
    private List<DemandeContact> demandes;
    
    /** Instance de l'écouteur d'événements délégué pour propager les décisions de l'utilisateur. */
    private OnRequestActionListener listener;

    /** Indicateur logique déterminant si l'adaptateur affiche les demandes émises (sortantes) ou reçues (entrantes). */
    private final boolean modeEnvoyees;

    /**
     * Interface de programmation (Callback) formalisant le contrat d'écoute 
     * pour les actions d'acceptation ou de refus d'une invitation.
     */
    public interface OnRequestActionListener {
        /**
         * Déclenché lors de la validation positive d'une demande de contact.
         *
         * @param demande L'entité {@link DemandeContact} approuvée.
         */
        void onAccept(DemandeContact demande);

        /**
         * Déclenché lors du rejet explicite d'une demande de contact.
         *
         * @param demande L'entité {@link DemandeContact} refusée.
         */
        void onRefuse(DemandeContact demande);
    }

    /**
     * Constructeur secondaire initialisant l'adaptateur par défaut pour le traitement des demandes entrantes.
     *
     * @param demandes La collection de structures de demandes de contact à lister.
     * @param listener L'écouteur d'action {@link OnRequestActionListener} associé aux boutons de cellule.
     */
    public ContactRequestAdapter(List<DemandeContact> demandes, OnRequestActionListener listener) {
        this(demandes, listener, false);
    }

    /**
     * Constructeur principal permettant de spécifier explicitement le comportement structurel et graphique de l'adaptateur.
     *
     * @param demandes     La collection de structures de demandes de contact à lister.
     * @param listener     L'écouteur d'action associé aux composants graphiques de décision.
     * @param modeEnvoyees {@code true} pour configurer l'affichage en mode demandes émises (sortantes), 
     * {@code false} pour le mode par défaut des demandes reçues (entrantes).
     */
    public ContactRequestAdapter(List<DemandeContact> demandes,
                                 OnRequestActionListener listener,
                                 boolean modeEnvoyees) {
        this.demandes      = demandes;
        this.listener      = listener;
        this.modeEnvoyees  = modeEnvoyees;
    }

    /**
     * Gonfle le layout XML générique associé à une cellule de demande et instancie son ViewHolder dédié.
     *
     * @param parent   Le conteneur ViewGroup parent.
     * @param viewType Le type de vue de l'élément.
     * @return Une nouvelle instance de {@link ViewHolder} initialisée.
     */
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_contact_request, parent, false);
        return new ViewHolder(v);
    }

    /**
     * Lie les propriétés de l'entité de demande aux composants graphiques de la ligne selon le mode d'affichage.
     * <p>
     * <b>Logique de commutation visuelle :</b> Si le mode demandes sortantes est activé ({@code modeEnvoyees = true}), 
     * l'adaptateur extrait le profil du destinataire, masque les actions interactives de décision ve affiche un texte d'attente. 
     * Dans le cas contraire, il extrait le profil de l'expéditeur, affiche le message introductif et câble les callbacks.
     * </p>
     *
     * @param holder   Le conteneur de vue de la cellule à mettre à jour.
     * @param position L'index absolu de l'élément courant au sein de la liste.
     */
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DemandeContact demande = demandes.get(position);

        if (modeEnvoyees) {
            // Configuration visuelle restrictive pour le suivi des requêtes émises
            Utilisateur dest = demande.getDestinataire();
            holder.tvPseudo.setText(dest != null ? dest.getPseudo() : "");
            String msg = demande.getMessageInitial();
            holder.tvMessage.setText((msg != null && !msg.isEmpty()) ? msg : holder.itemView.getContext().getString(R.string.placeholder_awaiting_response));
            holder.btnAccept.setVisibility(View.GONE);
            holder.btnRefuse.setVisibility(View.GONE);
        } else {
            // Configuration nominale interactive pour l'évaluation des invitations entrantes
            holder.tvPseudo.setText(demande.getExpediteur().getPseudo());
            holder.tvMessage.setText(demande.getMessageInitial());
            holder.btnAccept.setVisibility(View.VISIBLE);
            holder.btnRefuse.setVisibility(View.VISIBLE);
            holder.btnAccept.setOnClickListener(v -> listener.onAccept(demande));
            holder.btnRefuse.setOnClickListener(v -> listener.onRefuse(demande));
        }
    }

    /**
     * Évalue la taille de la collection de données métiers actuellement liée à l'adaptateur.
     *
     * @return Le nombre total d'entités de demandes enregistrées.
     */
    @Override
    public int getItemCount() {
        return demandes.size();
    }

    /**
     * Cache de composants graphiques (ViewHolder) mémorisant les références des widgets internes 
     * pour optimiser les performances de défilement et s'affranchir de requêtes répétées de résolution d'identifiants.
     */
    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvPseudo, tvMessage;
        Button btnAccept, btnRefuse;

        /**
         * Lie les variables d'affichage aux widgets correspondants décrits dans le fichier layout XML.
         *
         * @param itemView La vue racine gonflée associée à la cellule de liste.
         */
        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvPseudo = itemView.findViewById(R.id.tvPseudoRequest);
            tvMessage = itemView.findViewById(R.id.tvMessageRequest);
            btnAccept = itemView.findViewById(R.id.btnAcceptRequest);
            btnRefuse = itemView.findViewById(R.id.btnRefuseRequest);
        }
    }
}