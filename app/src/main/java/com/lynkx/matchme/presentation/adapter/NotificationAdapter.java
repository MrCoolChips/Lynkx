package com.lynkx.matchme.presentation.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.lynkx.matchme.R;
import com.lynkx.matchme.data.local.NotificationStore;

import java.util.List;
import java.util.function.Consumer;

/**
 * Adaptateur de la couche Présentation orchestrant l'affichage et le traitement des notifications applicatives dans un RecyclerView.
 * Cette classe adapte dynamiquement les styles visuels (teintes, icônes, libellés) selon la nature sémantique de l'événement (Message ou Demande de contact)
 * et intègre un algorithme de calcul temporel relatif pour exprimer l'ancienneté des notifications.
 *
 * @author LYNKX Development Team
 * @see androidx.recyclerview.widget.RecyclerView.Adapter
 */
public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.VH> {

    /** Liste contenant les entités de notifications persistées localement au format {@link NotificationStore.NotificationItem}. */
    private final List<NotificationStore.NotificationItem> items;
    
    /** Callback d'action (Consumer) déclenché lors d'un clic sur une ligne de notification pour orienter la navigation. */
    private final Consumer<NotificationStore.NotificationItem> onClick;

    /**
     * Initialise l'adaptateur avec la collection de notifications et son écouteur d'interactions dédié.
     *
     * @param items   La liste des instances de notifications à cartographier.
     * @param onClick Le traitement fonctionnel à appliquer lors de la sélection d'une ligne (redirection vers la messagerie ou les invitations).
     */
    public NotificationAdapter(List<NotificationStore.NotificationItem> items,
                               Consumer<NotificationStore.NotificationItem> onClick) {
        this.items   = items;
        this.onClick = onClick;
    }

    /**
     * Gonfle le layout XML représentatif d'une ligne de notification et instancie son ViewHolder associé.
     *
     * @param parent   Le conteneur de groupe parent.
     * @param viewType Le type de vue de l'élément de liste.
     * @return Une nouvelle instance de {@link VH} initialisée sur sa vue racine.
     */
    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_notification, parent, false);
        return new VH(view);
    }

    /**
     * Lie les propriétés de l'entité notification aux widgets graphiques et applique le style contextuel.
     * <p>
     * <b>Commutation Thématique :</b> Évalue le type de notification. Si l'attribut vaut {@code 2} (Nouveau Message), 
     * l'adaptateur injecte des teintes bleutées et des ressources textuelles de messagerie. Si l'attribut vaut {@code 6} 
     * (Demande de Contact), il applique des contrastes rosés. Calcule également la chronologie relative de l'élément.
     * </p>
     *
     * @param h        Le conteneur de vue (ViewHolder) à mettre à jour.
     * @param position L'index absolu de l'élément ciblé au sein du jeu de données actif.
     */
    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        NotificationStore.NotificationItem item = items.get(position);

        Context ctx = h.itemView.getContext();
        
        // Polymorphisme visuel basé sur le code d'événement technique du système Lynkx
        if (item.type == 2) {
            // Configuration visuelle thématique pour l'arrivée d'un message textuel
            h.icon.setImageResource(R.drawable.ic_chat);
            h.iconBg.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#E3F2FD")));
            h.icon.setImageTintList(ColorStateList.valueOf(Color.parseColor("#1976D2")));
            h.title.setText(ctx.getString(R.string.notif_new_message));
            h.subtitle.setText(ctx.getString(R.string.notif_tap_messages));
        } else if (item.type == 6) {
            // Configuration visuelle thématique pour la réception d'une invitation de mise en relation
            h.icon.setImageResource(R.drawable.ic_contacts);
            h.iconBg.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FCE4EC")));
            h.icon.setImageTintList(ColorStateList.valueOf(Color.parseColor("#C2185B")));
            h.title.setText(ctx.getString(R.string.notif_new_contact_request));
            h.subtitle.setText(ctx.getString(R.string.notif_tap_contact));
        }

        // Application de la chaîne chronologique relative calculée
        h.time.setText(formatTime(ctx, item.timestamp));
        h.itemView.setOnClickListener(v -> onClick.accept(item));
    }

    /**
     * Détermine la quantité d'éléments présents au sein de la collection gérée par l'adaptateur.
     *
     * @return Le nombre total de notifications actives à l'écran.
     */
    @Override
    public int getItemCount() {
        return items.size();
    }

    /**
     * Calcule de façon dynamique l'intervalle temporel écoulé entre l'émission de la notification et l'instant courant.
     * Traduit cette différence en unités de temps sémantiques adaptées à l'expérience utilisateur.
     * <p>
     * <b>Algorithme Chronologique :</b> Évalue l'écart en millisecondes. Convertit ce delta en minutes : 
     * moins d'une minute retourne une formulation instantanée, moins d'une heure retourne une valeur en minutes, 
     * moins de 24 heures retourne un libellé en heures, au-delà l'affichage bascule en jours cumulés.
     * </p>
     *
     * @param ctx       Le contexte Android requis pour la résolution des chaînes de caractères internationalisées (i18n).
     * @param timestamp Le repère temporel brut (Timestamp Unix en ms) lié à la création de la notification.
     * @return Une chaîne de caractères formatée décrivant l'ancienneté relative de l'élément.
     */
    private String formatTime(Context ctx, long timestamp) {
        long diffMs  = System.currentTimeMillis() - timestamp;
        long minutes = diffMs / 60_000;
        if (minutes < 1)  return ctx.getString(R.string.notif_just_now);
        if (minutes < 60) return ctx.getString(R.string.notif_minutes_ago, (int) minutes);
        long hours = minutes / 60;
        if (hours < 24)   return ctx.getString(R.string.notif_hours_ago, (int) hours);
        return ctx.getString(R.string.notif_days_ago, (int) (hours / 24));
    }

    /**
     * Cache de composants graphiques (ViewHolder) mémorisant les références des widgets XML 
     * d'une ligne de notification afin d'optimiser les performances de défilement de la liste.
     */
    static class VH extends RecyclerView.ViewHolder {
        View       iconBg;
        ImageView  icon;
        TextView   title, subtitle, time;

        /**
         * Lie et initialise les pointeurs des widgets décrits au sein du layout XML.
         *
         * @param v La vue racine de la cellule de notification.
         */
        VH(@NonNull View v) {
            super(v);
            iconBg   = v.findViewById(R.id.notif_icon_bg);
            icon     = v.findViewById(R.id.notif_icon);
            title    = v.findViewById(R.id.notif_title);
            subtitle = v.findViewById(R.id.notif_subtitle);
            time     = v.findViewById(R.id.notif_time);
        }
    }
}