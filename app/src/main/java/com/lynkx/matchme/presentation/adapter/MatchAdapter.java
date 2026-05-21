package com.lynkx.matchme.presentation.adapter;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.text.InputFilter;
import android.text.InputType;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.lynkx.matchme.presentation.profil.MatchProfilActivity;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.lynkx.matchme.R;
import com.lynkx.matchme.data.local.SentRequestStore;
import com.lynkx.matchme.data.local.SessionManager;
import com.lynkx.matchme.domain.model.Match;
import com.lynkx.matchme.util.PhotoLoader;

import java.util.List;

/**
 * Adaptateur de la couche Présentation orchestrant l'affichage des correspondances (Matches) éligibles.
 * Cette classe gère le recyclage des cellules au sein d'un RecyclerView, l'affichage asynchrone des avatars,
 * les actions de suppression avec gestion de l'état vide (Empty State), ainsi que l'affichage d'une boîte de dialogue 
 * interactive pour l'envoi de demandes de contact personnalisées ou prédéfinies.
 *
 * @author LYNKX Development Team
 * @see androidx.recyclerview.widget.RecyclerView.Adapter
 */
public class MatchAdapter extends RecyclerView.Adapter<MatchAdapter.MatchViewHolder> {

    /**
     * Interface de programmation (Callback) formalisant le contrat d'écoute 
     * pour les actions d'interaction sur un profil de correspondance.
     */
    public interface OnMatchActionListener {
        /**
         * Déclenché lors de la validation de l'envoi d'une invitation à un contact.
         *
         * @param match   L'entité {@link Match} concernée.
         * @param message Le texte d'introduction rédigé ou sélectionné pour la prise de contact.
         */
        void onAddContact(Match match, String message);

        /**
         * Déclenché lors de la suppression d'un match de la liste suggérée.
         *
         * @param match    L'entité {@link Match} supprimée.
         * @param position L'index absolu de l'élément au sein de la liste avant son retrait.
         */
        void onRemoveMatch(Match match, int position);
    }

    /** Liste contenant les profils de correspondances (Matches) à cartographier à l'écran. */
    private final List<Match> matchList;
    
    /** Vue alternative (Empty State) affichée automatiquement lorsque la collection de données devient vide. */
    private final View emptyStateView;
    
    /** Référence vers le RecyclerView conteneur pour manipuler dynamiquement sa visibilité. */
    private final RecyclerView recyclerView;
    
    /** Instance du listener délégué pour propager les événements métiers vers la couche supérieure. */
    private final OnMatchActionListener listener;

    /**
     * Constructeur global permettant d'initialiser l'adaptateur de correspondances avec ses composants de contrôle.
     *
     * @param matchList      La collection initiale de profils {@link Match}.
     * @param emptyStateView La vue d'état vide à afficher en cas de liste épuisée.
     * @param recyclerView   Le widget de liste conteneur associé.
     * @param listener       L'implémentation du contrat d'écoute {@link OnMatchActionListener}.
     */
    public MatchAdapter(List<Match> matchList, View emptyStateView, RecyclerView recyclerView, OnMatchActionListener listener) {
        this.matchList = matchList;
        this.emptyStateView = emptyStateView;
        this.recyclerView = recyclerView;
        this.listener = listener;
    }

    /**
     * Gonfle le layout XML représentatif d'une cellule de match et instancie son ViewHolder associé.
     *
     * @param parent   Le conteneur ViewGroup parent.
     * @param viewType Le type de vue de l'élément de liste.
     * @return Une nouvelle instance de {@link MatchViewHolder} initialisée.
     */
    @NonNull
    @Override
    public MatchViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_match, parent, false);
        return new MatchViewHolder(view);
    }

    /**
     * Lie les propriétés de l'entité de correspondance aux composants graphiques de l'interface utilisateur.
     * <p>
     * <b>Animations et Workflow :</b> Gère l'affichage immédiat d'un placeholder neutre avant d'amorcer le 
     * chargement circulaire asynchrone de l'image de profil réelle. Configure également les intentions de navigation 
     * vers l'activité de détail du profil et encapsule la logique de nettoyage synchrone lors de la suppression d'une cellule.
     * </p>
     *
     * @param holder   Le conteneur de vue de la cellule à mettre à jour.
     * @param position L'index absolu de l'élément courant au sein de la liste.
     */
    @Override
    public void onBindViewHolder(@NonNull MatchViewHolder holder, int position) {
        Match match = matchList.get(position);

        holder.txtPseudo.setText(match.getPseudo());
        holder.txtInfo.setText(match.getAge() + " ans");
        
        // Initialisation sécurisée du conteneur d'image temporaire (Placeholder)
        holder.imgProfile.setImageResource(R.drawable.ic_user);
        holder.imgProfile.setPadding(30, 30, 30, 30);
        holder.imgProfile.setScaleType(ImageView.ScaleType.FIT_CENTER);
        holder.imgProfile.setImageTintList(
                android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#E9E7E7")));

        // Chargement à distance asynchrone de la photo de profil réelle
        PhotoLoader.loadCircular(
                holder.itemView.getContext(),
                match.getId_utilisateur(),
                holder.imgProfile,
                null
        );

        // Traitement de l'ouverture du profil détaillé avec transmission des métadonnées via un Intent
        holder.btnViewProfile.setOnClickListener(v -> {
            Context ctx = holder.itemView.getContext();
            Intent intent = new Intent(ctx, MatchProfilActivity.class);
            intent.putExtra("id_utilisateur",   match.getId_utilisateur());
            intent.putExtra("pseudo",           match.getPseudo());
            intent.putExtra("sexe",             match.getSexe());
            intent.putExtra("dateAnniversaire", match.getDateAnniversaire());
            intent.putExtra("pays",             match.getPays());
            intent.putExtra("ville",            match.getVille());
            intent.putExtra("bio",              match.getTexte());
            intent.putExtra("description",      match.getTexte());
            intent.putExtra("texte",            match.getTexte());
            ctx.startActivity(intent);
        });

        // Traitement de la suppression dynamique d'un élément avec mise à jour des états de visibilité
        holder.btnRemove.setOnClickListener(v -> {
            int currentPos = holder.getAdapterPosition();
            if (currentPos != RecyclerView.NO_POSITION) {
                Match removed = matchList.remove(currentPos);
                notifyItemRemoved(currentPos);
                if (listener != null) listener.onRemoveMatch(removed, currentPos);
                
                // Basculement vers l'état vide (Empty State View) si la liste est épuisée
                if (matchList.isEmpty()) {
                    recyclerView.setVisibility(View.GONE);
                    emptyStateView.setVisibility(View.VISIBLE);
                }
            }
        });

        holder.btnAdd.setOnClickListener(v ->
                showContactRequestDialog(holder.itemView.getContext(), match, holder));
    }

    /**
     * Génère et affiche une boîte de dialogue dynamique (AlertDialog) permettant de composer un message 
     * d'accompagnement ou de sélectionner un texte prédéfini (Preset) extrait des ressources système.
     * <p>
     * <b>Persistance locale :</b> Lors de la validation positive, le message est stocké au sein du gestionnaire 
     * local {@link SentRequestStore} pour assurer la traçabilité des invitations expédiées et l'élément d'action 
     * visuel est désactivé (Visual Feedback) pour interdire les soumissions redondantes.
     * </p>
     *
     * @param ctx    Le contexte Android actif rattaché à la vue.
     * @param match  L'entité {@link Match} bénéficiaire de l'invitation.
     * @param holder Le ViewHolder de la cellule courante pour modifier l'état graphique des boutons.
     */
    private void showContactRequestDialog(Context ctx, Match match, MatchViewHolder holder) {
        float dp = ctx.getResources().getDisplayMetrics().density;
        int p16 = (int) (16 * dp);
        int p8  = (int) (8 * dp);

        // Construction programmatique du conteneur graphique de la boîte de dialogue
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(p16, p8, p16, p8);

        // Configuration de la zone d'édition textuelle multi-ligne
        EditText etMessage = new EditText(ctx);
        etMessage.setHint(ctx.getString(R.string.match_hint_message));
        etMessage.setMinLines(2);
        etMessage.setMaxLines(4);
        etMessage.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        
        // Limitation stricte de la longueur textuelle à 200 caractères (spécification technique de l'API)
        etMessage.setFilters(new InputFilter[]{ new InputFilter.LengthFilter(200) });
        LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        etLp.bottomMargin = p8;
        etMessage.setLayoutParams(etLp);
        root.addView(etMessage);

        TextView labelPresets = new TextView(ctx);
        labelPresets.setText(ctx.getString(R.string.match_or_choose));
        labelPresets.setTextSize(12f);
        labelPresets.setTextColor(0xFFA0AEC0);
        labelPresets.setGravity(android.view.Gravity.CENTER);
        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        labelLp.topMargin = p8;
        labelLp.bottomMargin = p8;
        labelPresets.setLayoutParams(labelLp);
        root.addView(labelPresets);

        ScrollView scrollView = new ScrollView(ctx);
        scrollView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, (int) (200 * dp)));

        LinearLayout presetContainer = new LinearLayout(ctx);
        presetContainer.setOrientation(LinearLayout.VERTICAL);

        // Résolution dynamique de l'attribut d'effet visuel de clic natif
        TypedValue typedValue = new TypedValue();
        ctx.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, typedValue, true);

        // Extraction et injection des messages prédéfinis configurés dans les ressources XML
        String[] presetMessages = ctx.getResources().getStringArray(R.array.preset_contact_messages);
        for (int i = 0; i < presetMessages.length; i++) {
            String preset = presetMessages[i];

            TextView tv = new TextView(ctx);
            tv.setText(preset);
            tv.setTextSize(13f);
            tv.setTextColor(0xFF2D3748);
            tv.setPadding(p8, p8, p8, p8);
            tv.setBackgroundResource(typedValue.resourceId);
            tv.setClickable(true);
            tv.setFocusable(true);
            tv.setOnClickListener(click -> etMessage.setText(preset));
            presetContainer.addView(tv);

            if (i < presetMessages.length - 1) {
                View divider = new View(ctx);
                divider.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 1));
                divider.setBackgroundColor(0xFFEEEEEE);
                presetContainer.addView(divider);
            }
        }

        scrollView.addView(presetContainer);
        root.addView(scrollView);

        AlertDialog dialog = new AlertDialog.Builder(ctx)
                .setTitle(ctx.getString(R.string.match_contact_title, match.getPseudo()))
                .setView(root)
                .setPositiveButton(ctx.getString(R.string.btn_send), null)
                .setNegativeButton(ctx.getString(R.string.btn_cancel), null)
                .create();

        dialog.show();

        // Surcharge de l'écouteur du bouton positif pour valider la non-vacuité du message avant fermeture
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(btn -> {
            String message = etMessage.getText().toString().trim();
            if (message.isEmpty()) {
                Toast.makeText(ctx, ctx.getString(R.string.match_error_empty_message), Toast.LENGTH_SHORT).show();
                return;
            }
            if (listener != null) {
                listener.onAddContact(match, message);
                String myId = new SessionManager(ctx).getIdUser();
                
                // Enregistrement de l'historique dans le Store local de l'application
                SentRequestStore.getInstance(ctx).add(
                        myId, match.getId_utilisateur(), match.getPseudo(), message);
                
                // Application d'un retour visuel de désactivation (Visual Feedback)
                holder.btnAdd.setEnabled(false);
                holder.btnAdd.setAlpha(0.5f);
            }
            dialog.dismiss();
        });
    }

    /**
     * Retourne la taille globale de la collection de données métiers actuellement liée à l'adaptateur.
     *
     * @return Le nombre total d'entités de correspondances valides.
     */
    @Override
    public int getItemCount() {
        return matchList != null ? matchList.size() : 0;
    }

    /**
     * Cache de composants graphiques (ViewHolder) mémorisant les références des widgets de la cellule 
     * afin d'optimiser le recyclage visuel des lignes et d'éliminer les appels répétés à {@code findViewById}.
     */
    public static class MatchViewHolder extends RecyclerView.ViewHolder {
        ImageView   imgProfile;
        TextView    txtPseudo, txtInfo;
        ImageButton btnAdd, btnRemove, btnViewProfile;

        /**
         * Associe les variables d'affichage aux widgets correspondants du layout XML.
         *
         * @param itemView La vue racine gonflée associée à la cellule de correspondance.
         */
        public MatchViewHolder(@NonNull View itemView) {
            super(itemView);
            imgProfile    = itemView.findViewById(R.id.img_match_player);
            txtPseudo     = itemView.findViewById(R.id.txt_match_pseudo);
            txtInfo       = itemView.findViewById(R.id.txt_match_info);
            btnAdd        = itemView.findViewById(R.id.btn_add_match);
            btnRemove     = itemView.findViewById(R.id.btn_remove_match);
            btnViewProfile= itemView.findViewById(R.id.btn_view_profile);
        }
    }
}