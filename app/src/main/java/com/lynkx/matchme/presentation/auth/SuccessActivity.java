package com.lynkx.matchme.presentation.auth;

import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.lynkx.matchme.presentation.questionnaire.definition.DefProfilActivity;
import com.lynkx.matchme.R;

/**
 * Activité de transition "Interstitielle" affichée après une inscription réussie.
 * <p>
 * <b>Rôle de l'écran :</b>
 * <ul>
 * <li>Confirmer visuellement la réussite de la création du compte.</li>
 * <li>Personnaliser l'accueil avec le pseudo récupéré de l'activité précédente.</li>
 * <li>Gérer une attente pédagogique via une barre de progression animée (9 secondes).</li>
 * <li>Rediriger automatiquement l'utilisateur vers la définition de son profil ({@link DefProfilActivity}).</li>
 * </ul>
 * </p>
 * * @author LYNKX Development Team
 */
public class SuccessActivity extends AppCompatActivity {
    /** Composant visuel indiquant le temps de lecture restant avant la redirection */
    private ProgressBar progressBar;
    /** Handler permettant de planifier la redirection automatique après le délai imparti */
    private final Handler handler = new Handler();
    /** Durée totale de la transition en millisecondes (9000ms = 9s) */
    private final int DURATION = 9000;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_success);
        // --- 1. INITIALISATION DES VUES ---
        TextView tvWelcome = findViewById(R.id.tvWelcome);
        progressBar = findViewById(R.id.progressBar);
        View btnStart = findViewById(R.id.btnStartNow);
        // --- 2. PERSONNALISATION DYNAMIQUE ---
        // Récupération de l'Extra transmis via l'Intent de l'écran d'inscription
        String pseudo = getIntent().getStringExtra("USER_PSEUDO");
        if (pseudo != null && !pseudo.isEmpty()) {
            // Mise à jour du message d'accueil avec le nom de l'utilisateur
            tvWelcome.setText(getString(R.string.flash_login_success_message, pseudo));
        }

        // --- 3. GESTION DES ACTIONS UTILISATEUR ---
        if (btnStart != null) {
            // Permet à l'utilisateur de passer l'animation s'il ne souhaite pas attendre
            btnStart.setOnClickListener(v -> startNextActivity());
        }

        // --- 4. ANIMATION ET TIMING ---
        // Déclenchement de l'animation fluide de la barre
        animateProgressBar();

        // Planification de la redirection automatique (callback) à la fin de DURATION
        handler.postDelayed(this::startNextActivity, DURATION);
    }

    /**
     * Pilote l'animation de la ProgressBar de 0 à 100%.
     * <p>
     * <b>Détails techniques :</b>
     * Utilisation d'un {@link ObjectAnimator} avec un {@link LinearInterpolator} pour
     * garantir un mouvement constant et parfaitement synchronisé avec le délai du {@link Handler}.
     * </p>
     */
    private void animateProgressBar() {
        if (progressBar != null) {
            // Animation de la propriété "progress" native de la ProgressBar
            ObjectAnimator animation = ObjectAnimator.ofInt(progressBar, "progress", 0, 100);
            animation.setDuration(DURATION);
            animation.setInterpolator(new LinearInterpolator());
            animation.start();
        }
    }

    /**
     * Orchestre la navigation vers l'étape suivante du questionnaire de profil.
     * <p>
     * <b>Sécurité :</b> Cette méthode nettoie les callbacks du Handler pour éviter
     * une redirection en double si l'utilisateur clique manuellement sur le bouton.
     * </p>
     */
    private void startNextActivity() {
        // Annulation de toutes les tâches planifiées dans la file d'attente du Handler
        handler.removeCallbacksAndMessages(null);
        // Navigation vers l'étape de définition du profil
        Intent intent = new Intent(this, DefProfilActivity.class);
        startActivity(intent);
        // Transition visuelle douce (Fade In / Fade Out)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        // Destruction de l'activité actuelle pour l'enlever de la pile d'historique (Back Stack)
        finish();
    }

    /**
     * Nettoyage des ressources lors de la destruction de l'activité.
     * Prévient les fuites de mémoire (Memory Leaks) liées aux tâches asynchrones.
     */
    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Garantie absolue que le callback de redirection est supprimé si l'utilisateur quitte l'app
        handler.removeCallbacksAndMessages(null);
    }
}
