package com.lynkx.matchme.presentation.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.lynkx.matchme.R;
import com.lynkx.matchme.presentation.recherche.RechercheHistorique;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/**
 * Adaptateur de la couche Présentation orchestrant l'affichage et la gestion de l'historique des recherches dans un RecyclerView.
 * Cette classe formate dynamiquement les lignes d'historique en y injectant un index incrémentiel, le volume de correspondances 
 * trouvées ainsi qu'une conversion sémantique locale des repères temporels ISO vers un format textuel fluide.
 *
 * @author LYNKX Development Team
 * @see androidx.recyclerview.widget.RecyclerView.Adapter
 */
public class RechercheHistoriqueAdapter extends RecyclerView.Adapter<RechercheHistoriqueAdapter.ViewHolder> {

    /** Liste dynamique contenant les entités d'historique au format {@link RechercheHistorique}. */
    ArrayList<RechercheHistorique> liste;
    
    /** Écouteur délégué gérant les intentions de suppression d'une entrée de l'historique. */
    OnDeleteClickListener  onDelete;
    
    /** Callback d'action (Callback) déclenché lors du clic sur une recherche pour réappliquer ses filtres. */
    OnItemClickListener    onItemClick;

    /**
     * Interface de programmation (Callback) formalisant le contrat d'écoute 
     * pour l'action de suppression d'une recherche enregistrée.
     */
    public interface OnDeleteClickListener {
        /**
         * Déclenché lors du clic explicite sur l'action de suppression de la cellule.
         *
         * @param recherche L'entité {@link RechercheHistorique} ciblée par le retrait.
         */
        void onDelete(RechercheHistorique recherche);
    }

    /**
     * Interface de programmation (Callback) formalisant le contrat d'écoute 
     * pour la réactivation d'un filtre de recherche de l'historique.
     */
    public interface OnItemClickListener {
        /**
         * Déclenché lors de la sélection d'une ligne d'historique pour relancer la requête associée.
         *
         * @param recherche L'entité {@link RechercheHistorique} sélectionnée par l'utilisateur.
         */
        void onItemClick(RechercheHistorique recherche);
    }

    /**
     * Constructeur secondaire initialisant l'adaptateur sans gestionnaire de clic de réplication.
     *
     * @param liste    La collection d'éléments d'historique à lier.
     * @param onDelete L'écouteur d'interactions de suppression {@link OnDeleteClickListener}.
     */
    public RechercheHistoriqueAdapter(ArrayList<RechercheHistorique> liste,
                                      OnDeleteClickListener onDelete) {
        this(liste, onDelete, null);
    }

    /**
     * Constructeur principal initialisant l'ensemble des structures de données et des écouteurs d'événements.
     *
     * @param liste       La collection d'éléments d'historique à lier.
     * @param onDelete    L'écouteur d'interactions de suppression.
     * @param onItemClick L'écouteur d'interactions de sélection et de réplication des requêtes.
     */
    public RechercheHistoriqueAdapter(ArrayList<RechercheHistorique> liste,
                                      OnDeleteClickListener onDelete,
                                      OnItemClickListener onItemClick) {
        this.liste       = liste;
        this.onDelete    = onDelete;
        this.onItemClick = onItemClick;
    }

    /**
     * Gonfle le layout XML représentatif d'une cellule d'historique et instancie son ViewHolder associé.
     *
     * @param parent   Le conteneur ViewGroup parent.
     * @param viewType Le type de vue de l'élément de liste.
     * @return Une nouvelle instance de {@link ViewHolder} initialisée sur sa vue racine.
     */
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_recherche_historique, parent, false);
        return new ViewHolder(view);
    }

    /**
     * Lie les propriétés de l'entité historique aux composants graphiques et configure les écouteurs de clics.
     * <p>
     * <b>Formatage Dynamique :</b> Calcule l'index visuel naturel (base 1) de la cellule. Évalue la présence 
     * d'un compteur de correspondances valides pour enrichir le titre de la cellule, et convertit le repère chronologique.
     * </p>
     *
     * @param holder   Le conteneur de vue (ViewHolder) à mettre à jour.
     * @param position L'index absolu de l'élément courant au sein de la liste.
     */
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        RechercheHistorique r = liste.get(position);

        // Assignation de l'index visuel incrémenté pour l'affichage utilisateur
        holder.txtNumero.setText(String.valueOf(position + 1));

        String base = holder.itemView.getContext().getString(R.string.lbl_search);
        
        // Enrichissement sémantique du titre si des données de comptage sont disponibles
        if (r.getNbMatchs() >= 0) {
            holder.txtTitre.setText(base + " (" + r.getNbMatchs() + ")");
        } else {
            holder.txtTitre.setText(base);
        }

        // Traduction et affichage de la date locale formatée
        holder.txtDate.setText(formatDate(r.getDate()));

        holder.btnDelete.setOnClickListener(v -> {
            if (onDelete != null) onDelete.onDelete(r);
        });

        holder.itemView.setOnClickListener(v -> {
            if (onItemClick != null) onItemClick.onItemClick(r);
        });
    }

    /**
     * Parse une chaîne de caractères temporelle brute au format ISO et la convertit en une date 
     * littérale formatée selon les conventions linguistiques françaises.
     * <p>
     * <b>Algorithme de parsing robuste :</b> La méthode applique un masque de sous-chaîne (Trimming) pour isoler 
     * la composante date (10 premiers caractères) et s'affranchir d'éventuels résidus d'heures (Timestamps), 
     * puis applique le motif cible {@code d MMMM yyyy}.
     * </p>
     *
     * @param rawDate La chaîne brute représentant la date issue de la persistance (ex: {@code yyyy-MM-dd}).
     * @return La chaîne convertie localisée (ex: {@code 16 mai 2026}), ou la valeur brute d'origine en cas d'exception.
     */
    private String formatDate(String rawDate) {
        if (rawDate == null || rawDate.isEmpty()) return "";
        try {
            SimpleDateFormat input = new SimpleDateFormat("yyyy-MM-dd", Locale.FRENCH);
            // Isolation de la composante jour/mois/année pour écarter les données horaires
            Date date = input.parse(rawDate.length() > 10 ? rawDate.substring(0, 10) : rawDate);
            if (date == null) return rawDate;
            return new SimpleDateFormat("d MMMM yyyy", Locale.FRENCH).format(date);
        } catch (Exception ignored) {}
        return rawDate;
    }

    /**
     * Détermine la taille de la collection d'historique actuellement prise en charge par l'adaptateur.
     *
     * @return Le nombre total d'entrées d'historique actives.
     */
    @Override
    public int getItemCount() {
        return liste != null ? liste.size() : 0;
    }

    /**
     * Cache de composants graphiques (ViewHolder) mémorisant les pointeurs vers les widgets XML 
     * d'une cellule pour optimiser la fluidité du défilement et s'affranchir d'appels répétés à {@code findViewById}.
     */
    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView  txtNumero;
        TextView  txtTitre;
        TextView  txtDate;
        ImageView btnDelete;

        /**
         * Associe les variables d'affichage aux widgets correspondants du layout XML.
         *
         * @param itemView La vue racine gonflée associée à la ligne de la liste.
         */
        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            txtNumero = itemView.findViewById(R.id.txt_numero);
            txtTitre  = itemView.findViewById(R.id.txt_titre);
            txtDate   = itemView.findViewById(R.id.txt_date);
            btnDelete = itemView.findViewById(R.id.btn_delete);
        }
    }
}