package com.lynkx.matchme.presentation.adapter;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.lynkx.matchme.R;
import com.lynkx.matchme.domain.model.Message;

import java.util.List;
import java.util.function.Consumer;

/**
 * Adaptateur de la couche Présentation orchestrant l'affichage fluide des messages textuels dans un RecyclerView.
 * Cette classe prend en charge la gestion multimorphique des vues pour différencier visuellement 
 * les messages émis par l'utilisateur connecté de ceux reçus par son interlocuteur.
 * <p>
 * Elle intègre également un rendu graphique dynamique pour dessiner asymétriquement les angles 
 * des bulles de discussion (Chat Bubbles) et gère les interactions par appui prolongé.
 * </p>
 *
 * @author LYNKX Development Team
 * @version 1.0
 * @since 2026-05
 * @see androidx.recyclerview.widget.RecyclerView.Adapter
 */
public class ChatMessageAdapter extends RecyclerView.Adapter<ChatMessageAdapter.MessageViewHolder> {

    /** Constante technique identifiant un message reçu par l'utilisateur courant. */
    private static final int   TYPE_RECU   = 0;
    
    /** Constante technique identifiant un message expédié par l'utilisateur courant. */
    private static final int   TYPE_ENVOYE = 1;
    
    /** Rayon de courbure principal pour les angles arrondis standards (exprimé en dp). */
    private static final float RADIUS_LARGE = 16f;
    
    /** Rayon de courbure réduit pour l'angle d'ancrage de la bulle de discussion (exprimé en dp). */
    private static final float RADIUS_SMALL = 4f;

    /** Liste immuable des instances de messages à l'historique de la discussion. */
    private final List<Message>      messages;
    
    /** Callback d'action déclenché lors d'un appui prolongé (Long Click) sur un élément de message. */
    private final Consumer<Message>  onLongClick;

    /**
     * Initialise l'adaptateur avec la collection de messages et son écouteur d'événements dédié.
     *
     * @param messages    La liste des entités {@link Message} à mapper à l'écran.
     * @param onLongClick Le traitement fonctionnel à appliquer en cas d'appui long (ex: modération, suppression).
     */
    public ChatMessageAdapter(List<Message> messages, Consumer<Message> onLongClick) {
        this.messages    = messages;
        this.onLongClick = onLongClick;
    }

    /**
     * Évalue la paternité du message à la position donnée pour aiguiller le choix du layout.
     *
     * @param position L'index de l'élément au sein de la liste.
     * @return {@link #TYPE_ENVOYE} si le message provient de l'utilisateur de la session, sinon {@link #TYPE_RECU}.
     */
    @Override
    public int getItemViewType(int position) {
        return messages.get(position).isEnvoyerParMoi() ? TYPE_ENVOYE : TYPE_RECU;
    }

    /**
     * Instancie le ViewHolder approprié en gonflant (inflating) le layout correspondant au type de vue déterminé.
     *
     * @param parent   Le conteneur ViewGroup parent dans lequel la nouvelle vue sera insérée.
     * @param viewType Le type de vue de l'élément (déduit via {@link #getItemViewType}).
     * @return Une nouvelle instance de {@link MessageViewHolder} ancrée sur son layout XML dédié.
     */
    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layout = (viewType == TYPE_ENVOYE)
                ? R.layout.item_message_envoye
                : R.layout.item_message_recu;
        View view = LayoutInflater.from(parent.getContext()).inflate(layout, parent, false);
        return new MessageViewHolder(view);
    }

    /**
     * Lie les données de l'entité message aux composants graphiques et applique le style stylistique dynamique.
     * <p>
     * <b>Rendu asymétrique :</b> Calcule dynamiquement la densité de l'écran pour convertir les rayons dp 
     * en pixels. Applique un dégradé de couleurs géométrique (TL_BR) pour les messages sortants, et ajuste 
     * les masques d'angles (Corner Radii) pour former la flèche d'ancrage de la bulle selon la direction de l'échange.
     * </p>
     *
     * @param holder   Le ViewHolder devant être mis à jour.
     * @param position L'index de l'élément ciblé dans l'ensemble des données.
     */
    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        Message msg = messages.get(position);
        holder.tvContenu.setText(msg.getContenu());
        holder.tvHeure.setText(msg.getDate());

        // Conversion des unités dp en pixels physiques selon la densité de l'appareil screen
        float d     = holder.itemView.getContext().getResources().getDisplayMetrics().density;
        float large = RADIUS_LARGE * d;
        float small = RADIUS_SMALL  * d;

        if (msg.isEnvoyerParMoi()) {
            // Configuration d'un arrière-plan dégradé moderne pour l'émetteur
            GradientDrawable grad = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[]{ Color.parseColor("#9B59B6"), Color.parseColor("#E91E8C") }
            );
            // Tableau de 8 valeurs représentant les 4 angles (X,Y) : l'angle supérieur droit est réduit (small)
            grad.setCornerRadii(new float[]{ large, large, small, small, large, large, large, large });
            holder.bubbleContainer.setBackground(grad);
        } else {
            // Restitution d'une teinte unie et modification des contrastes textuels pour le récepteur
            int bubbleColor = holder.itemView.getContext().getColor(R.color.bubble_received);
            int textColor   = holder.itemView.getContext().getColor(R.color.bubble_received_text);
            GradientDrawable shape = new GradientDrawable();
            shape.setColor(bubbleColor);
            // L'angle supérieur gauche est réduit (small) pour marquer la réception
            shape.setCornerRadii(new float[]{ small, small, large, large, large, large, large, large });
            holder.bubbleContainer.setBackground(shape);
            holder.tvContenu.setTextColor(textColor);
            holder.tvHeure.setTextColor(textColor);
        }

        // Assignation de l'écouteur d'appui long pour propager l'événement vers la couche supérieure
        holder.itemView.setOnLongClickListener(v -> {
            if (onLongClick != null) onLongClick.accept(msg);
            return true;
        });
    }

    /**
     * Retourne la taille de la collection de données gérée par l'adaptateur.
     *
     * @return Le nombre total d'éléments de type message.
     */
    @Override
    public int getItemCount() {
        return messages.size();
    }

    /**
     * Cellule de mémorisation (ViewHolder) encapsulant les références des composants d'affichage 
     * d'une ligne de message pour optimiser le recyclage des vues de la liste.
     */
    static class MessageViewHolder extends RecyclerView.ViewHolder {
        TextView     tvContenu;
        TextView     tvHeure;
        LinearLayout bubbleContainer;

        /**
         * Associe les variables d'affichage aux widgets correspondants du layout XML.
         *
         * @param itemView La vue racine gonflée de la cellule.
         */
        MessageViewHolder(@NonNull View itemView) {
            super(itemView);
            tvContenu       = itemView.findViewById(R.id.tvMessageContenu);
            tvHeure         = itemView.findViewById(R.id.tvMessageHeure);
            bubbleContainer = itemView.findViewById(R.id.bubbleContainer);
        }
    }
}