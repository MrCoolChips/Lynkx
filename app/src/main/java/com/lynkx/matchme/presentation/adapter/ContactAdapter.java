package com.lynkx.matchme.presentation.adapter;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.lynkx.matchme.R;
import com.lynkx.matchme.util.PhotoLoader;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Adaptateur de la couche Présentation gérant l'affichage, le filtrage dynamique
 * et la sélection multiple de la liste des contacts au sein d'un RecyclerView.
 * <p>
 * Cet adaptateur interagit directement avec des structures de données JSON semi-structurées
 * provenant de la passerelle réseau Lynkx et pilote le chargement asynchrone des images de profil d'utilisateurs.
 * </p>
 *
 * @author LYNKX Development Team
 * @version 1.0
 * @since 2026-05
 * @see androidx.recyclerview.widget.RecyclerView.Adapter
 */
public class ContactAdapter extends RecyclerView.Adapter<ContactAdapter.ContactViewHolder> {

    /**
     * Interface de programmation (Callback) permettant de notifier la couche supérieure
     * lors d'une action d'ouverture du canal de messagerie avec un contact.
     */
    public interface OnMessageClickListener {
        /**
         * Déclenché lors du clic sur l'action de messagerie d'un contact spécifié.
         *
         * @param contactId L'identifiant public unique du contact destinataire.
         * @param pseudo    Le pseudonyme d'affichage du contact.
         */
        void onMessage(String contactId, String pseudo);
    }

    /** Flux de données JSON actuellement visible à l'écran (potentiellement filtré). */
    private JSONArray contactsArray;

    /** Copie de sauvegarde immuable contenant l'intégralité du cache des contacts pour l'algorithme de recherche. */
    private final JSONArray contactsArrayFull;

    /** Registre interne mémorisant les index des positions sélectionnées par l'utilisateur (Sélection Multiple). */
    private final List<Integer> selectedPositions = new ArrayList<>();

    /** Instance du listener délégué pour la transmission des événements de clics. */
    private final OnMessageClickListener messageListener;

    /**
     * Constructeur secondaire initialisant l'adaptateur sans écouteur d'action pour la messagerie.
     *
     * @param contactsArray Le tableau {@link JSONArray} brut des contacts retournés par l'infrastructure.
     */
    public ContactAdapter(JSONArray contactsArray) {
        this(contactsArray, null);
    }

    /**
     * Constructeur principal initialisant la collection de données et le callback d'interaction.
     * Enregistre une copie miroir des données pour assurer l'intégrité des opérations de filtrage.
     *
     * @param contactsArray   Le tableau {@link JSONArray} brut des contacts retournés par l'infrastructure.
     * @param messageListener L'implémentation du contrat d'écoute de messagerie {@link OnMessageClickListener}.
     */
    public ContactAdapter(JSONArray contactsArray, OnMessageClickListener messageListener) {
        this.contactsArray   = contactsArray;
        this.contactsArrayFull = contactsArray;
        this.messageListener = messageListener;
    }

    /**
     * Exécute un algorithme de filtrage textuel synchrone sur la liste complète des contacts.
     * <p>
     * <b>Algorithme de recherche :</b> Si la requête est vide, la liste réintègre l'état nominal.
     * Sinon, la méthode parcourt la structure {@code contactsArrayFull}, isole l'attribut {@code pseudo},
     * et applique une validation par sous-chaîne insensible à la casse (Case-Insensitive).
     * Réinitialise également le registre des sélections courantes.
     * </p>
     *
     * @param query La chaîne textuelle recherchée saisie par l'utilisateur.
     */
    public void filter(String query) {
        if (query == null || query.isEmpty()) {
            contactsArray = contactsArrayFull;
        } else {
            JSONArray filtered = new JSONArray();
            String pattern = query.toLowerCase().trim();

            for (int i = 0; i < contactsArrayFull.length(); i++) {
                JSONObject obj = contactsArrayFull.optJSONObject(i);
                if (obj != null) {
                    String pseudo = obj.optString("pseudo", "").toLowerCase();
                    if (pseudo.contains(pattern)) {
                        filtered.put(obj);
                    }
                }
            }
            contactsArray = filtered;
        }

        selectedPositions.clear();
        notifyDataSetChanged();
    }

    /**
     * Gonfle le layout XML représentatif d'une cellule de contact et instancie son ViewHolder associé.
     *
     * @param parent   Le conteneur de groupe parent.
     * @param viewType Le type de vue de l'élément de liste.
     * @return Un conteneur de cellule {@link ContactViewHolder} initialisé.
     */
    @NonNull
    @Override
    public ContactViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_contact, parent, false);
        return new ContactViewHolder(view);
    }

    /**
     * Lie les propriétés d'un nœud JSON de contact aux éléments graphiques de l'interface utilisateur.
     * <p>
     * <b>Gestion asynchrone des médias :</b> Configure un état initial sécurisé (Placeholder)
     * via un filtre de teinte monochrome, puis délègue le chargement asynchrone de l'image de profil
     * circulaire au composant utilitaire {@link PhotoLoader}. Gère également les variations visuelles
     * d'arrière-plan liées à l'état de sélection de l'élément.
     * </p>
     *
     * @param holder   Le conteneur de vue à mettre à jour.
     * @param position L'index absolu de l'élément ciblé au sein du tableau de données actif.
     */
    @Override
    public void onBindViewHolder(@NonNull ContactViewHolder holder, int position) {
        JSONObject contact = contactsArray.optJSONObject(position);
        if (contact == null) return;

        holder.txtPseudo.setText(contact.optString("pseudo", "Inconnu"));

        // Configuration du conteneur d'image temporaire (Placeholder)
        holder.imgProfile.setImageResource(R.drawable.ic_user);
        holder.imgProfile.setPadding(20, 20, 20, 20);
        holder.imgProfile.setScaleType(ImageView.ScaleType.FIT_CENTER);
        holder.imgProfile.setImageTintList(
                android.content.res.ColorStateList.valueOf(Color.parseColor("#E9E7E7")));

        String contactId = contact.optString("id_contacte", "");
        // Amorce du chargement réseau distant de la photo de profil réelle
        PhotoLoader.loadCircular(
                holder.itemView.getContext(),
                contactId,
                holder.imgProfile,
                null
        );

        // Application d'une rétroaction visuelle (Visual Feedback) selon l'état de sélection
        if (selectedPositions.contains(position)) {
            holder.layoutContainer.setBackgroundColor(Color.parseColor("#FFEDFD"));
        } else {
            holder.layoutContainer.setBackgroundColor(Color.TRANSPARENT);
        }

        holder.itemView.setOnClickListener(v -> toggleSelection(position));

        holder.btnMessage.setOnClickListener(v -> {
            if (messageListener != null) {
                messageListener.onMessage(contactId, contact.optString("pseudo", ""));
            }
        });
    }

    /**
     * Alterne l'état de sélection (activation/désactivation) d'une ligne de contact spécifique.
     * Rafraîchit de manière ciblée la ligne affectée pour optimiser le rendu graphique.
     *
     * @param position L'index de la cellule devant basculer d'état.
     */
    private void toggleSelection(int position) {
        if (selectedPositions.contains(position)) {
            selectedPositions.remove(Integer.valueOf(position));
        } else {
            selectedPositions.add(position);
        }
        notifyItemChanged(position);
    }

    /**
     * Évalue le nombre total d'éléments JSON valides injectés au sein de l'adaptateur.
     *
     * @return La taille actuelle du jeu de données actif.
     */
    @Override
    public int getItemCount() {
        return (contactsArray != null) ? contactsArray.length() : 0;
    }

    /**
     * Extrait la liste ordonnée des identifiants uniques correspondant aux éléments sélectionnés.
     * Utile pour orchestrer des opérations par lot (Batch Operations) telles que la suppression ou le blocage groupé.
     *
     * @return Une {@link List} contenant les clés d'identification réseau des contacts cochés.
     */
    public List<String> getSelectedIds() {
        List<String> ids = new ArrayList<>();
        for (int pos : selectedPositions) {
            JSONObject obj = contactsArray.optJSONObject(pos);
            if (obj != null) {
                String id = obj.optString("id_contacte");
                if (!id.isEmpty()) ids.add(id);
            }
        }
        return ids;
    }

    /**
     * Cartographie les correspondances identifiants-pseudonymes des profils cochés.
     *
     * @return Une structure {@link Map} associant l'identifiant technique (clé) au pseudonyme d'affichage (valeur).
     */
    public Map<String, String> getSelectedPseudos() {
        Map<String, String> pseudos = new HashMap<>();
        for (int pos : selectedPositions) {
            JSONObject obj = contactsArray.optJSONObject(pos);
            if (obj != null) {
                String id = obj.optString("id_contacte", "");
                String pseudo = obj.optString("pseudo", "");
                if (!id.isEmpty()) {
                    pseudos.put(id, pseudo);
                }
            }
        }
        return pseudos;
    }

    /**
     * Réinitialise intégralement le registre des sélections et force le rafraîchissement global de la vue.
     */
    public void clearSelection() {
        selectedPositions.clear();
        notifyDataSetChanged();
    }

    /**
     * Cache de composants (ViewHolder) mémorisant les pointeurs vers les widgets XML 
     * d'une ligne de contact pour s'affranchir de requêtes répétées de résolution d'identifiants.
     */
    public static class ContactViewHolder extends RecyclerView.ViewHolder {
        final ImageView   imgProfile;
        final TextView    txtPseudo;
        final LinearLayout layoutContainer;
        final ImageButton btnMessage;

        /**
         * Lie et initialise les composants graphiques internes de la cellule.
         *
         * @param itemView La vue racine associée à la ligne.
         */
        public ContactViewHolder(@NonNull View itemView) {
            super(itemView);
            imgProfile      = itemView.findViewById(R.id.img_contact_profile);
            txtPseudo       = itemView.findViewById(R.id.txt_contact_name);
            layoutContainer = itemView.findViewById(R.id.layout_container);
            btnMessage      = itemView.findViewById(R.id.btn_message_contact);
        }
    }
}