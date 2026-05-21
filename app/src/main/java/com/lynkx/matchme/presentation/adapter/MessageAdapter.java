package com.lynkx.matchme.presentation.adapter;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.lynkx.matchme.R;
import com.lynkx.matchme.domain.model.MessageDiscussion;
import com.lynkx.matchme.util.PhotoLoader;

import java.util.List;
import java.util.function.Consumer;

/**
 * Adaptateur de la couche Présentation gérant l'affichage de la liste des discussions globales (Inbox) dans un RecyclerView.
 * Cette classe pilote la mise en forme dynamique des lignes de conversation, l'application visuelle des états non lus
 * (Unread State), la génération d'avatars textuels basés sur le HashCode du pseudonyme, ainsi que le chargement asynchrone des photos.
 *
 * @author LYNKX Development Team
 * @see androidx.recyclerview.widget.RecyclerView.Adapter
 */
public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.ViewHolder> {

    /** Registre de couleurs hexadécimales utilisé pour générer l'arrière-plan des avatars textuels par défaut. */
    private static final int[] AVATAR_COLORS = {
            0xFF9B59B6,
            0xFFE91E8C,
            0xFF3498DB,
            0xFF1ABC9C,
            0xFFE67E22,
            0xFF2ECC71,
            0xFFE74C3C,
            0xFF16A085,
    };

    /** Liste contenant les aperçus de discussions au format {@link MessageDiscussion}. */
    private List<MessageDiscussion>    discussions;

    /** Écouteur délégué gérant les actions de clic simple sur une ligne de discussion. */
    private OnDiscussionClickListener    listener;

    /** Callback d'action déclenché lors d'un appui prolongé (Long Click) sur une ligne. */
    private Consumer<MessageDiscussion>  onLongClick;

    /**
     * Interface de programmation (Callback) formalisant le contrat d'écoute
     * pour l'ouverture d'une discussion spécifique.
     */
    public interface OnDiscussionClickListener {
        /**
         * Déclenché lors du clic explicite sur un élément de discussion de la liste.
         *
         * @param discussion L'entité {@link MessageDiscussion} sélectionnée.
         */
        void onClick(MessageDiscussion discussion);
    }

    /**
     * Constructeur secondaire initialisant l'adaptateur sans gestionnaire d'appui prolongé.
     *
     * @param discussions La liste des aperçus de discussions à lier.
     * @param listener    L'écouteur d'interactions de clic simple {@link OnDiscussionClickListener}.
     */
    public MessageAdapter(List<MessageDiscussion> discussions,
                          OnDiscussionClickListener listener) {
        this(discussions, listener, null);
    }

    /**
     * Constructeur principal initialisant l'ensemble des données et des écouteurs d'événements.
     *
     * @param discussions La liste des aperçus de discussions à lier.
     * @param listener    L'écouteur d'interactions de clic simple.
     * @param onLongClick Le traitement fonctionnel à appliquer en cas d'appui long (ex: suppression, archivage).
     */
    public MessageAdapter(List<MessageDiscussion> discussions,
                          OnDiscussionClickListener listener,
                          Consumer<MessageDiscussion> onLongClick) {
        this.discussions = discussions;
        this.listener    = listener;
        this.onLongClick = onLongClick;
    }

    /**
     * Gonfle le layout XML associé à une cellule de discussion et instancie son ViewHolder.
     *
     * @param parent   Le conteneur de groupe parent.
     * @param viewType Le type de vue de l'élément de liste.
     * @return Une nouvelle instance de {@link ViewHolder} initialisée.
     */
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_message_discussion, parent, false);
        return new ViewHolder(v);
    }

    /**
     * Lie les propriétés d'un aperçu de discussion aux composants visuels de la cellule.
     * <p>
     * <b>Gestion des contrastes et Avatars :</b> Si la discussion comporte des éléments non lus,
     * les teintes textuelles basculent vers des contrastes accentués et le témoin visuel s'affiche.
     * Un avatar vectoriel de repli (Fallback) est dessiné à l'aide de l'initiale du pseudonyme couplé
     * à un index de couleur calculé par empreinte numérique (Hash), puis la photo réelle est chargée de façon asynchrone.
     * </p>
     *
     * @param holder   Le conteneur de vue de la cellule à mettre à jour.
     * @param position L'index absolu de l'élément courant au sein de la liste.
     */
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MessageDiscussion discussion = discussions.get(position);
        String pseudo = discussion.getPseudo();

        holder.tvPseudo.setText(pseudo);
        holder.tvDernierMsg.setText(discussion.getDernierMessage());

        // Mise en gras si le message n'est pas lu
        if (discussion.hasUnread()) {
            holder.tvPseudo.setTypeface(null, Typeface.BOLD);
            holder.tvDernierMsg.setTypeface(null, Typeface.BOLD);
        } else {
            holder.tvPseudo.setTypeface(null, Typeface.NORMAL);
            holder.tvDernierMsg.setTypeface(null, Typeface.NORMAL);
        }

        // Résolution dynamique des couleurs de ressources thématiques pour la gestion du focus visuel
        Context ctx = holder.itemView.getContext();
        int colorPrimary   = ctx.getColor(R.color.text_primary_ui);
        int colorSecondary = ctx.getColor(R.color.text_secondary_ui);
        int colorMuted     = ctx.getColor(R.color.text_muted_ui);

        // Ajustement des contrastes selon l'état de lecture (Unread State)
        holder.tvPseudo.setTextColor(discussion.hasUnread() ? colorPrimary : colorSecondary);
        holder.tvDernierMsg.setTextColor(discussion.hasUnread() ? colorPrimary : colorMuted);

        holder.tvDate.setText(discussion.getDate() != null ? discussion.getDate() : "");

        // Affichage ou masquage conditionnel du point de notification rouge
        holder.viewUnreadDot.setVisibility(discussion.hasUnread() ? View.VISIBLE : View.GONE);

        // Algorithme de génération de l'avatar de repli textuel
        String initiale = (pseudo != null && !pseudo.isEmpty())
                ? String.valueOf(pseudo.charAt(0)).toUpperCase()
                : "?";
        holder.tvAvatar.setText(initiale);

        // Calcul mathématique d'un index invariant basé sur le HashCode du pseudonyme
        int colorIndex = (pseudo != null && !pseudo.isEmpty())
                ? Math.abs(pseudo.hashCode()) % AVATAR_COLORS.length
                : 0;

        // Configuration d'un arrière-plan d'avatar d'aspect circulaire (OVAL)
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(AVATAR_COLORS[colorIndex]);
        holder.tvAvatar.setBackground(circle);

        // Initialisation de la transition graphique avant chargement de l'image distante
        holder.ivAvatarPhoto.setVisibility(View.GONE);
        PhotoLoader.loadCircular(
                holder.itemView.getContext(),
                discussion.getIdContacte(),
                holder.ivAvatarPhoto,
                () -> holder.ivAvatarPhoto.setVisibility(View.GONE)
        );

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onClick(discussion);
        });

        holder.itemView.setOnLongClickListener(v -> {
            if (onLongClick != null) onLongClick.accept(discussion);
            return true;
        });
    }

    /**
     * Supprime de façon ciblée une ligne de discussion du jeu de données en fonction de l'identifiant du contact.
     * Cette méthode évite un rechargement global coûteux en notifiant le RecyclerView de manière optimisée.
     *
     * @param idContacte L'identifiant public unique du contact lié à la discussion à révoquer.
     */
    public void removeItem(String idContacte) {
        if (discussions == null || idContacte == null) return;
        for (int i = 0; i < discussions.size(); i++) {
            if (idContacte.equals(discussions.get(i).getIdContacte())) {
                discussions.remove(i);
                notifyItemRemoved(i);
                break;
            }
        }
    }

    /**
     * Évalue le nombre total d'éléments de discussion enregistrés au sein de l'adaptateur.
     *
     * @return La taille actuelle de la collection de données.
     */
    @Override
    public int getItemCount() {
        return discussions != null ? discussions.size() : 0;
    }

    /**
     * Cellule de mémorisation (ViewHolder) encapsulant les pointeurs vers les widgets XML 
     * d'une ligne de discussion pour s'affranchir de requêtes répétées de résolution d'identifiants.
     */
    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView  tvAvatar;
        TextView  tvPseudo;
        TextView  tvDernierMsg;
        TextView  tvDate;
        View      viewUnreadDot;
        ImageView ivAvatarPhoto;

        /**
         * Associe les variables d'affichage aux widgets correspondants décrits dans le layout XML.
         *
         * @param itemView La vue racine gonflée associée à la cellule.
         */
        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAvatar      = itemView.findViewById(R.id.tvAvatarInitiale);
            tvPseudo      = itemView.findViewById(R.id.tvPseudoMessage);
            tvDernierMsg  = itemView.findViewById(R.id.tvDernierMessage);
            tvDate        = itemView.findViewById(R.id.tvDateMessage);
            viewUnreadDot = itemView.findViewById(R.id.viewUnreadDot);
            ivAvatarPhoto = itemView.findViewById(R.id.ivAvatarPhoto);
        }
    }
}