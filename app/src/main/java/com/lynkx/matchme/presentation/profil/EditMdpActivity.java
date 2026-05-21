package com.lynkx.matchme.presentation.profil;

import android.os.Bundle;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.textfield.TextInputEditText;
import com.lynkx.matchme.R;
import com.lynkx.matchme.data.local.SessionManager;
import com.lynkx.matchme.util.DialogHelper;
import android.widget.Button;

/**
 * Activité dédiée au changement sécurisé du mot de passe utilisateur.
 * <p>
 * <b>Fonctionnalités clés :</b>
 * <ul>
 * <li>Validation stricte des règles de sécurité (longueur entre 8 et 20 caractères).</li>
 * <li>Vérification de la correspondance entre le nouveau mot de passe et sa confirmation.</li>
 * <li>Gestion des états de chargement via un dialogue de progression.</li>
 * <li>Protection contre la fermeture accidentelle si des champs sont remplis.</li>
 * </ul>
 * </p>
 * * @author LYNKX Development Team
 */
public class EditMdpActivity extends AppCompatActivity {
    // Composants de saisie (Material Design)
    private TextInputEditText etAncienMdp, etNouveauMdp, etConfirmerMdp;
    private Button btnValiderMdp;
    // Logique métier et session
    private EditMdpViewModel viewModel;
    private AlertDialog loadingDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_modifier_mdp);
        // --- 1. INITIALISATION DES VUES ---
        etAncienMdp = findViewById(R.id.etAncienMdp);
        etNouveauMdp = findViewById(R.id.etNouveauMdp);
        etConfirmerMdp = findViewById(R.id.etConfirmerMdp);
        btnValiderMdp = findViewById(R.id.btnValiderMdp);

        viewModel = new ViewModelProvider(this).get(EditMdpViewModel.class);
        SessionManager session = new SessionManager(this);
        // --- 2. GESTION DU BOUTON RETOUR SYSTÈME ---
        // Empêche de quitter par erreur si l'utilisateur a commencé à saisir des informations
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                handleBackAction();
            }
        });
        // Bouton retour personnalisé dans la Toolbar
        findViewById(R.id.btn_back_messagerie).setOnClickListener(v -> handleBackAction());
        // --- 3. LOGIQUE DE VALIDATION ET MISE À JOUR ---
        btnValiderMdp.setOnClickListener(v -> {
            String ancien = etAncienMdp.getText().toString().trim();
            String nouveau = etNouveauMdp.getText().toString().trim();
            String confirmation = etConfirmerMdp.getText().toString().trim();
            // Vérification de présence des données
            if (ancien.isEmpty() || nouveau.isEmpty() || confirmation.isEmpty()) {
                DialogHelper.showError(this, getString(R.string.error_incomplete_fields_title), getString(R.string.error_incomplete_fields_message));
                return;
            }
            // Règle de sécurité : Longueur du mot de passe
            if (nouveau.length() < 8 || nouveau.length() > 20) {
                DialogHelper.showError(this, getString(R.string.error_password_too_short_title), getString(R.string.error_password_too_short_message));
                return;
            }
            // Vérification de la cohérence de la confirmation
            if (!nouveau.equals(confirmation)) {
                DialogHelper.showError(this, getString(R.string.error_password_mismatch_title), getString(R.string.error_password_mismatch_message));
                return;
            }
            // Feedback visuel : désactivation du bouton et affichage du loader
            btnValiderMdp.setEnabled(false);
            loadingDialog = DialogHelper.showLoading(this, getString(R.string.title_change_password));
            /**
             * Appel au ViewModel pour valider l'ancien mot de passe et enregistrer le nouveau.
             * Note : On transmet l'intégralité du profil (exigé par le script de mise à jour global).
             */
            viewModel.validateAndUpdate(
                    session.getEmail(),
                    ancien,
                    session.getIdUser(),
                    nouveau,
                    session.getPseudo(),
                    session.getGender(),
                    session.getTexte(),
                    session.getCountry(),
                    session.getCity(),
                    session.getPhone(),
                    session.getLoisirs(),
                    (success, message) -> {
                        // Réactivation de l'interface sur retour serveur
                        btnValiderMdp.setEnabled(true);
                        if (loadingDialog != null) loadingDialog.dismiss();

                        if (success) {
                            // Succès : Notification flash et fermeture de l'écran
                            DialogHelper.showFlashSuccess(this, getString(R.string.flash_done_title), getString(R.string.flash_profil_updated), this::finish);
                        } else {
                            // Échec : Affichage de l'erreur retournée par l'API (ex: "Ancien mot de passe incorrect")
                            DialogHelper.showError(this, getString(R.string.error_update_title), message);
                        }
                    }
            );
        });
    }

    /**
     * Vérifie si l'utilisateur a commencé à remplir l'un des champs de saisie.
     * @return true si au moins un champ n'est pas vide.
     */
    private boolean hasUnsavedChanges() {
        return !etAncienMdp.getText().toString().isEmpty() ||
                !etNouveauMdp.getText().toString().isEmpty() ||
                !etConfirmerMdp.getText().toString().isEmpty();
    }

    /**
     * Gère l'action de retour en proposant une confirmation si des changements sont détectés.
     */
    private void handleBackAction() {
        if (hasUnsavedChanges()) {
            DialogHelper.showConfirmation(this,
                    getString(R.string.dialog_unsaved_title),
                    getString(R.string.dialog_unsaved_message),
                    this::finish
            );
        } else {
            finish();
        }
    }
}