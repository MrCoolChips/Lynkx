package com.lynkx.matchme.presentation.notifications;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.lynkx.matchme.R;
import com.lynkx.matchme.data.local.NotificationStore;
import com.lynkx.matchme.presentation.adapter.NotificationAdapter;
import com.lynkx.matchme.presentation.contact.demandes.DemandesReçuesActivity;
import com.lynkx.matchme.presentation.message.liste.MessagerieActivity;

import java.util.List;

/**
 * Activité de la couche Présentation orchestrant le centre de notifications de l'application.
 * <p>
 * Cette classe extrait de manière éphémère les alertes mémorisées en local, pilote la bascule graphique 
 * vers un état de remplacement (Empty State) ve assure le routage intelligent des intentions de navigation 
 * (Deep Linking interne) vers la messagerie ou les invitations selon la nature sémantique de l'événement sélectionné.
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.appcompat.app.AppCompatActivity
 */
public class NotificationsActivity extends AppCompatActivity {

    /** Composant de liste optimisé assurant le rendu des cellules de notifications. */
    private RecyclerView recyclerView;
    
    /** Conteneur graphique alternatif (Empty State) affiché en l'absence d'alertes non lues. */
    private LinearLayout emptyState;
    
    /** Métadonnées textuelles rattachées au profil de l'utilisateur connecté pour la session active. */
    private String idUser, pseudoUser;

    /**
     * Initialise l'activité, résout les paramètres de session, configure le RecyclerView, 
     * capture le snapshot des alertes pendantes ve réinitialise le magasin local.
     *
     * @param savedInstanceState Bundle de sauvegarde contenant les données de restauration de l'activité.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);

        // Récupération des pivots d'identification transmis par le composant émetteur
        idUser     = getIntent().getStringExtra("id_user");
        pseudoUser = getIntent().getStringExtra("pseudo_user");

        recyclerView = findViewById(R.id.recycler_notifications);
        emptyState   = findViewById(R.id.empty_state_notifications);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        // Extraction d'une copie instantanée (Snapshot) pour l'affichage de l'historique
        List<NotificationStore.NotificationItem> snapshot =
                NotificationStore.getInstance().getItems();

        loadNotifications(snapshot);
        
        // Purge immédiate du magasin centralisé pour réinitialiser les compteurs globaux (UX Pattern)
        NotificationStore.getInstance().clearAll();
    }

    /**
     * Valide la présence de données ve configure l'adaptateur pour lier la collection d'alertes à l'écran.
     * <p>
     * <b>Routage Contextuel :</b> Configure l'écouteur d'événements de l'adaptateur pour intercepter le type 
     * technique de la notification. Oriente l'aiguillage de l'intention de navigation vers la boîte de réception 
     * ou vers le registre des invitations reçues en attente.
     * </p>
     *
     * @param items La liste de type {@link NotificationStore.NotificationItem} issue du snapshot local.
     */
    private void loadNotifications(List<NotificationStore.NotificationItem> items) {
        // Traitement de l'affichage alternatif si le snapshot ne contient aucun élément
        if (items.isEmpty()) {
            emptyState.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
            return;
        }

        emptyState.setVisibility(View.GONE);
        recyclerView.setVisibility(View.VISIBLE);

        // Initialisation de l'adaptateur avec injection de l'algorithme de routage sémantique
        NotificationAdapter adapter = new NotificationAdapter(items, item -> {
            if (item.type == 2) {
                // Routage cible : Arrivée d'un nouveau message textuel
                navigateTo(MessagerieActivity.class);
            } else if (item.type == 6) {
                // Routage cible : Réception d'une demande de mise en relation
                navigateTo(DemandesReçuesActivity.class);
            }
        });
        recyclerView.setAdapter(adapter);
    }

    /**
     * Centralise la formulation des Intent explicites ve applique une transition animée en fondu.
     *
     * @param dest La classe du composant d'activité de destination vers lequel l'utilisateur est orienté.
     */
    private void navigateTo(Class<?> dest) {
        Intent intent = new Intent(this, dest);
        intent.putExtra("id_user", idUser);
        intent.putExtra("pseudo_user", pseudoUser);
        startActivity(intent);
        // Application d'une transition visuelle fluide (Fade-in / Fade-out)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }
}