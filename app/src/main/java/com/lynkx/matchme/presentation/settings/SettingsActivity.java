package com.lynkx.matchme.presentation.settings;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;
import androidx.lifecycle.ViewModelProvider;
import java.util.Locale;

import com.lynkx.matchme.MainActivity;
import com.lynkx.matchme.R;
import com.lynkx.matchme.data.local.SearchResultStore;
import com.lynkx.matchme.presentation.questionnaire.definition.DefProfilActivity;
import com.lynkx.matchme.data.local.SessionManager;
import com.lynkx.matchme.presentation.contact.liste.ContactsBloquesActivity;
import com.lynkx.matchme.presentation.profil.EditInfosActivity;
import com.lynkx.matchme.presentation.profil.EditMdpActivity;
import com.lynkx.matchme.util.DialogHelper;

/**
 * Activité de la couche Présentation pilotant le panneau des réglages généraux et des configurations de l'application.
 * <p>
 * Cette classe orchestre les changements dynamiques de thèmes visuels (Clair/Sombre) et de ressources linguistiques 
 * (Français/Anglais), assure le routage explicite vers les sous-activités de modification de profil, et sécurise 
 * les procédures critiques d'effacement de données, de déconnexion et de suppression de compte via des fenêtres modales.
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.appcompat.app.AppCompatActivity
 */
public class SettingsActivity extends AppCompatActivity {

    /** Instance du ViewModel administrant les requêtes applicatives et les validations de sécurité. */
    private SettingsViewModel viewModel;
    
    /** Identifiant public unique de l'utilisateur connecté extrait de la session active. */
    private String idUser;
    
    /** Gestionnaire de persistance local utilisé pour administrer et purger les paramètres de session. */
    private SessionManager sessionManager;

    /**
     * Initialise l'activité, valide la session active, câble le ViewModel, configure la navigation 
     * et synchronise l'état visuel des boutons de langues et de thèmes.
     *
     * @param savedInstanceState Bundle de sauvegarde contenant les données de restauration de l'activité.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        sessionManager = new SessionManager(this);
        idUser = sessionManager.getIdUser();

        // Interception de sécurité : clôture immédiate de l'écran si l'identifiant utilisateur est altéré ou absent
        if (idUser == null || idUser.isEmpty()) {
            finish();
            return;
        }

        viewModel = new ViewModelProvider(this).get(SettingsViewModel.class);
        
        initNavigation();
        initThemeToggle();
        initLanguageToggle();
    }

    /**
     * Associe les écouteurs de clics tactiles sur l'ensemble des lignes d'options pour piloter le routage explicite.
     */
    private void initNavigation() {
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        findViewById(R.id.row_edit_infos).setOnClickListener(v -> navigateTo(EditInfosActivity.class));
        findViewById(R.id.row_redo_survey).setOnClickListener(v -> navigateTo(DefProfilActivity.class));
        findViewById(R.id.row_edit_mdp).setOnClickListener(v -> navigateTo(EditMdpActivity.class));
        findViewById(R.id.row_contacts_blq).setOnClickListener(v -> navigateTo(ContactsBloquesActivity.class));

        findViewById(R.id.row_delete_account).setOnClickListener(v -> confirmDeletion());

        findViewById(R.id.row_logout).setOnClickListener(v -> {
            DialogHelper.showConfirmation(this,
                    getString(R.string.dialog_logout_title),
                    getString(R.string.dialog_logout_message),
                    this::performLogout);
        });
    }

    /**
     * Résout le mode d'affichage persistant actuel et initialise les écouteurs du commutateur de thèmes.
     */
    private void initThemeToggle() {
        TextView btnLight = findViewById(R.id.btn_theme_light);
        TextView btnDark  = findViewById(R.id.btn_theme_dark);

        int current = sessionManager.prefs.getInt("night_mode", AppCompatDelegate.MODE_NIGHT_NO);
        applyThemeButtonState(btnLight, btnDark, current == AppCompatDelegate.MODE_NIGHT_YES);

        btnLight.setOnClickListener(v -> setTheme(btnLight, btnDark, AppCompatDelegate.MODE_NIGHT_NO));
        btnDark.setOnClickListener(v  -> setTheme(btnLight, btnDark, AppCompatDelegate.MODE_NIGHT_YES));
    }

    /**
     * Écrit le nouveau mode thématique dans le cache local et applique le changement visuel à l'écosystème applicatif.
     *
     * @param btnLight Widget TextView représentant l'option du mode clair.
     * @param btnDark  Widget TextView représentant l'option du mode sombre.
     * @param mode     La constante technique du mode de destination ({@code MODE_NIGHT_NO} ou {@code MODE_NIGHT_YES}).
     */
    private void setTheme(TextView btnLight, TextView btnDark, int mode) {
        sessionManager.prefs.edit().putInt("night_mode", mode).apply();
        applyThemeButtonState(btnLight, btnDark, mode == AppCompatDelegate.MODE_NIGHT_YES);
        AppCompatDelegate.setDefaultNightMode(mode);
    }

    /**
     * Modifie l'aspect graphique, les couleurs et les graisses typographiques des boutons d'options du thème.
     *
     * @param btnLight   Le widget TextView du mode clair.
     * @param btnDark    Le widget TextView du mode sombre.
     * @param darkActive {@code true} si le thème sombre est actif, {@code false} s'il s'agit du thème clair.
     */
    private void applyThemeButtonState(TextView btnLight, TextView btnDark, boolean darkActive) {
        if (darkActive) {
            btnDark.setBackgroundResource(R.drawable.bg_lang_active);
            btnDark.setTextColor(Color.WHITE);
            btnDark.setTypeface(null, Typeface.BOLD);
            
            btnLight.setBackgroundResource(R.drawable.bg_lang_inactive);
            btnLight.setTextColor(Color.parseColor("#4A5568"));
            btnLight.setTypeface(null, Typeface.NORMAL);
        } else {
            btnLight.setBackgroundResource(R.drawable.bg_lang_active);
            btnLight.setTextColor(Color.WHITE);
            btnLight.setTypeface(null, Typeface.BOLD);
            
            btnDark.setBackgroundResource(R.drawable.bg_lang_inactive);
            btnDark.setTextColor(Color.parseColor("#4A5568"));
            btnDark.setTypeface(null, Typeface.NORMAL);
        }
    }

    /**
     * Évalue les configurations linguistiques locales et initialise les écouteurs de clics pour la bascule de langue.
     */
    private void initLanguageToggle() {
        TextView btnEn = findViewById(R.id.btn_lang_en);
        TextView btnFr = findViewById(R.id.btn_lang_fr);

        applyLanguageButtonState(btnEn, btnFr, isFrenchActive());

        btnEn.setOnClickListener(v ->
                AppCompatDelegate.setApplicationLocales(
                        LocaleListCompat.forLanguageTags("en")));

        btnFr.setOnClickListener(v ->
                AppCompatDelegate.setApplicationLocales(
                        LocaleListCompat.forLanguageTags("fr")));
    }

    /**
     * Analyse si la langue française est actuellement définie comme l'alternative active du système ou de l'application.
     *
     * @return {@code true} si le français est appliqué, {@code false} dans le cas contraire.
     */
    private boolean isFrenchActive() {
        LocaleListCompat appLocales = AppCompatDelegate.getApplicationLocales();
        if (!appLocales.isEmpty()) {
            return "fr".equals(appLocales.get(0).getLanguage());
        }
        return "fr".equals(Locale.getDefault().getLanguage());
    }

    /**
     * Modifie l'aspect graphique, les couleurs et les graisses typographiques des boutons d'options linguistiques.
     *
     * @param btnEn    Le widget TextView rattaché à la langue anglaise.
     * @param btnFr    Le widget TextView rattaché à la langue française.
     * @param frActive {@code true} si le français est l'alternative active, {@code false} pour l'anglais.
     */
    private void applyLanguageButtonState(TextView btnEn, TextView btnFr, boolean frActive) {
        if (frActive) {
            btnFr.setBackgroundResource(R.drawable.bg_lang_active);
            btnFr.setTextColor(Color.WHITE);
            btnFr.setTypeface(null, Typeface.BOLD);

            btnEn.setBackgroundResource(R.drawable.bg_lang_inactive);
            btnEn.setTextColor(Color.parseColor("#4A5568"));
            btnEn.setTypeface(null, Typeface.NORMAL);
        } else {
            btnEn.setBackgroundResource(R.drawable.bg_lang_active);
            btnEn.setTextColor(Color.WHITE);
            btnEn.setTypeface(null, Typeface.BOLD);

            btnFr.setBackgroundResource(R.drawable.bg_lang_inactive);
            btnFr.setTextColor(Color.parseColor("#4A5568"));
            btnFr.setTypeface(null, Typeface.NORMAL);
        }
    }

    /**
     * Exécute la procédure de déconnexion : purge l'historique local, efface les SharedPreferences 
     * de session et redirige l'utilisateur vers la passerelle d'authentification en nettoyant la pile d'activités.
     */
    private void performLogout() {
        new SearchResultStore(this).clearAll();
        sessionManager.clear();
        Intent intent = new Intent(this, MainActivity.class);
        // Nettoyage complet de la pile des tâches (Task Stack Clear)
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    /**
     * Instancie un Intent explicite enrichi des identifiants de session pour piloter le routage.
     *
     * @param target La classe de l'activité cible.
     */
    private void navigateTo(Class<?> target) {
        Intent intent = new Intent(this, target);
        intent.putExtra("id_user", idUser);
        startActivity(intent);
    }

    /**
     * Érige une boîte de dialogue d'alerte hautement sécurisée exigeant la saisie du mot de passe 
     * avant d'autoriser et de propager la demande de suppression définitive du compte utilisateur.
     * <p>
     * <b>Workflow d'effacement :</b> Si le mot de passe est validé par l'infrastructure distante, 
     * la méthode purge l'ensemble des caches persistants du terminal et redirige le parcours vers l'écran d'accueil général.
     * </p>
     */
    private void confirmDeletion() {
        com.google.android.material.dialog.MaterialAlertDialogBuilder builder =
                new com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.ModernDialog);

        final EditText inputPassword = new EditText(this);
        inputPassword.setHint(getString(R.string.hint_delete_account_password));
        inputPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        inputPassword.setTypeface(Typeface.DEFAULT);

        // Configuration d'un conteneur d'affichage dynamique pour appliquer des marges de sécurité à l'EditText
        FrameLayout container = new FrameLayout(this);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT);

        int margin = (int) (24 * getResources().getDisplayMetrics().density);
        params.leftMargin = margin;
        params.rightMargin = margin;
        inputPassword.setLayoutParams(params);
        container.addView(inputPassword);

        builder.setTitle(getString(R.string.dialog_delete_account_title))
                .setMessage(getString(R.string.dialog_delete_account_message))
                .setView(container)
                .setPositiveButton(getString(R.string.dialog_delete_account_positive), (dialog, which) -> {
                    String password = inputPassword.getText().toString().trim();

                    if (password.isEmpty()) {
                        DialogHelper.showError(this, getString(R.string.error_password_empty_title),
                                getString(R.string.error_password_empty_message));
                        return;
                    }

                    // Transmission asynchrone de la charge utile de destruction au ViewModel
                    viewModel.deleteAccount(idUser, password, success -> {
                        if (success) {
                            // Purge intégrale de l'arborescence des bases de données ve fichiers de configuration locaux
                            new SearchResultStore(this).clearAll();
                            sessionManager.clear();
                            
                            DialogHelper.showFlashSuccess(this,
                                    getString(R.string.flash_account_deleted_title),
                                    getString(R.string.flash_account_deleted_message), () -> {
                                        Intent intent = new Intent(this, MainActivity.class);
                                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                        startActivity(intent);
                                        finish();
                                    });
                        } else {
                            DialogHelper.showError(this, getString(R.string.error_delete_failed_title),
                                    getString(R.string.error_delete_failed_message));
                        }
                    });
                })
                .setNegativeButton(getString(R.string.dialog_delete_account_negative), null)
                .show();
    }
}