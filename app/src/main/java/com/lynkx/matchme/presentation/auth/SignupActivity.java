package com.lynkx.matchme.presentation.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.lynkx.matchme.R;
import com.lynkx.matchme.data.local.SessionManager;
import com.lynkx.matchme.presentation.profil.EditProfilActivity;
import com.lynkx.matchme.util.DialogHelper;

import java.util.Calendar;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Activité de la couche Présentation orchestrant l'écran d'inscription (Création de compte) de l'application.
 * <p>
 * Cette classe collabore avec un {@link SignupViewModel} conformément au patron d'architecture MVVM. 
 * Elle valide les entrées utilisateur, gère l'authentification déléguée Google, contrôle l'éligibilité 
 * légale de l'âge de l'utilisateur (majorité requise) et initialise la session en cas de succès.
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.appcompat.app.AppCompatActivity
 */
public class SignupActivity extends AppCompatActivity {

    /** Constante technique définissant la borne inférieure de l'année de naissance sélectionnable. */
    private static final int MIN_YEAR = 1920;

    /** Instance du ViewModel gérant l'état logique et le traitement asynchrone de l'inscription. */
    private SignupViewModel      vm;

    /** Boîte de dialogue d'attente bloquante affichée lors des communications asynchrones avec le serveur. */
    private AlertDialog        loadingDialog;

    /** Client applicatif requis pour configurer et initialiser le flux d'inscription Google. */
    private GoogleSignInClient googleSignInClient;

    /** Chaîne de caractères mémorisant la date de naissance validée au format {@code JJ/MM/AAAA}. */
    private String   selectedBirthDate = null;

    /** Composants textuels d'affichage de la date de naissance et des messages d'erreur contextuels. */
    private TextView tvBirthday;
    private TextView tvBirthdayError;

    /** Case à cocher matérialisant le consentement explicite aux Conditions Générales d'Utilisation. */
    private CheckBox cbTerms;

    /** Champs de saisie textuelle du formulaire d'inscription. */
    private EditText etEmail, etPassword, etConfirmPass;

    /**
     * Lanceur d'activité asynchrone (Activity Result API) capturant le retour du flux d'authentification Google.
     * Extrait les informations du compte tiers et amorce le traitement ou l'affichage de l'erreur associée.
     * <p>
     * Les codes d'erreur Google sont convertis en messages explicites pour l'utilisateur.
     * Le code 12501 (annulation volontaire) est silencieux — aucune alerte n'est affichée.
     * </p>
     */
    private final ActivityResultLauncher<Intent> googleSignUpLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                Task<GoogleSignInAccount> task =
                        GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                try {
                    GoogleSignInAccount account = task.getResult(ApiException.class);
                    handleGoogleAccount(account);
                } catch (ApiException e) {
                    // Conversion du code d'erreur Google en message explicite pour l'utilisateur
                    String errorMessage;
                    switch (e.getStatusCode()) {
                        case 12500:
                            // Google Play Services non disponible ou version trop ancienne
                            errorMessage = getString(R.string.error_google_play_services);
                            break;
                        case 12501:
                            // Annulation volontaire par l'utilisateur — aucune alerte nécessaire
                            return;
                        case 12502:
                            // Erreur réseau pendant le flux Google
                            errorMessage = getString(R.string.error_google_network);
                            break;
                        case 7:
                            // Absence de connectivité réseau
                            errorMessage = getString(R.string.error_google_network);
                            break;
                        case 10:
                            // Mauvaise configuration (SHA-1 manquant dans la Google Console)
                            errorMessage = getString(R.string.error_google_config);
                            break;
                        default:
                            // Erreur inconnue — message générique
                            errorMessage = getString(R.string.error_google_signin_generic);
                            break;
                    }
                    DialogHelper.showError(this, getString(R.string.error_google_title), errorMessage);
                }
            });

    /**
     * Cycle de vie initial : configure la mise en page, lie les composants graphiques, 
     * initialise le ViewModel et abonne l'activité aux flux de données observables (LiveData).
     *
     * @param savedInstanceState État de l'instance sauvegardé pour la restauration de l'activité.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        // Résolution et liaison des composants graphiques du layout XML
        ImageButton  btnBack        = findViewById(R.id.btn_back);
        LinearLayout layoutBirthday = findViewById(R.id.layout_birthday);
        LinearLayout btnGoogleSignup  = findViewById(R.id.btn_google_signup);
        Button       btnSignUp      = findViewById(R.id.btn_signup_submit);
        TextView     tvLoginLink    = findViewById(R.id.tv_login_link);

        etEmail         = findViewById(R.id.et_email);
        etPassword      = findViewById(R.id.et_password);
        etConfirmPass   = findViewById(R.id.et_password_confirm);
        tvBirthday      = findViewById(R.id.tv_birthday);
        tvBirthdayError = findViewById(R.id.tv_birthday_error);
        cbTerms         = findViewById(R.id.cb_terms);

        // Instanciation du ViewModel via une fabrique personnalisée injectant le contexte applicatif
        vm = new ViewModelProvider(this, new SignupViewModelFactory(getApplicationContext()))
                .get(SignupViewModel.class);

        // Configuration du client Google Sign-In
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .requestId()
                .build();
        googleSignInClient = GoogleSignIn.getClient(this, gso);

        btnBack.setOnClickListener(v -> finish());

        tvLoginLink.setOnClickListener(v -> {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });

        layoutBirthday.setOnClickListener(v ->
                showBirthdayPicker(date -> {
                    selectedBirthDate = date;
                    tvBirthday.setText(date);
                    tvBirthday.setTextColor(0xFF212121);
                    tvBirthdayError.setVisibility(View.GONE);
                })
        );

        btnGoogleSignup.setOnClickListener(v ->
                googleSignInClient.signOut().addOnCompleteListener(this, task ->
                        googleSignUpLauncher.launch(googleSignInClient.getSignInIntent())
                )
        );

        // Écoute de l'état de chargement pour afficher ou masquer la boîte de dialogue modale
        vm.getLoading().observe(this, isLoading -> {
            if (isLoading != null && isLoading) {
                btnSignUp.setEnabled(false);
                if (loadingDialog == null)
                    loadingDialog = DialogHelper.showLoading(this, getString(R.string.dialog_loading_title));
            } else {
                btnSignUp.setEnabled(true);
                if (loadingDialog != null) {
                    loadingDialog.dismiss();
                    loadingDialog = null;
                }
            }
        });

        // Écoute du résultat métier renvoyé par la couche domaine (Use Case)
        vm.getResult().observe(this, result -> {
            if (result == null) return;
            if (result.success) {
                // Initialisation persistante de la session locale et routage vers l'édition de profil
                new SessionManager(this).saveSession(result.idUser, vm.getLastEmail());
                DialogHelper.showFlashSuccess(this, getString(R.string.signup_success), getString(R.string.signup_success), () -> {
                    startActivity(new Intent(this, EditProfilActivity.class));
                    finish();
                });
            } else {
                DialogHelper.showError(this, getString(R.string.error_server_title), result.message);
            }
        });

        btnSignUp.setOnClickListener(v -> submitManualForm());
    }

    /**
     * Extrait les chaînes du formulaire manuel, applique les filtres de validation 
     * et transmet la charge utile au ViewModel si toutes les contraintes métier sont satisfaites.
     */
    private void submitManualForm() {
        String email       = etEmail.getText().toString().trim();
        String pass        = etPassword.getText().toString();
        String confirmPass = etConfirmPass.getText().toString();

        // 1. Validation de la vacuité des champs
        if (email.isEmpty() || pass.isEmpty() || confirmPass.isEmpty()) {
            DialogHelper.showError(this, getString(R.string.error_empty_fields_title), getString(R.string.error_empty_fields_message));
            return;
        }
        // 2. Validation structurelle de l'adresse e-mail (Regex de l'infrastructure)
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            DialogHelper.showError(this, getString(R.string.error_invalid_email_title), getString(R.string.error_invalid_email_message));
            return;
        }
        // 3. Contrôle de la robustesse minimale du mot de passe
        if (pass.length() < 8) {
            DialogHelper.showError(this, getString(R.string.error_password_too_short_title), getString(R.string.error_password_too_short_message));
            return;
        }
        // 4. Contrôle de l'intégrité de la confirmation
        if (!pass.equals(confirmPass)) {
            DialogHelper.showError(this, getString(R.string.error_password_mismatch_title), getString(R.string.error_password_mismatch_message));
            return;
        }
        // 5. Validation de la présence de la date de naissance
        if (selectedBirthDate == null) {
            tvBirthdayError.setText(getString(R.string.error_birthday_required));
            tvBirthdayError.setVisibility(View.VISIBLE);
            return;
        }
        // 6. Validation de l'éligibilité légale de l'âge (Majorité numérique)
        if (!isAtLeast18(selectedBirthDate)) {
            tvBirthdayError.setText(getString(R.string.error_age_minimum));
            tvBirthdayError.setVisibility(View.VISIBLE);
            return;
        }
        // 7. Contrôle de l'approbation réglementaire des CGU
        if (!cbTerms.isChecked()) {
            DialogHelper.showError(this, getString(R.string.error_terms_title), getString(R.string.error_terms_message));
            return;
        }

        // Transmission des données validées à la couche logique
        vm.setLastEmail(email);
        vm.register(email, pass, selectedBirthDate, "fr", "Utilisateur");
    }

    /**
     * Traite les informations extraites du compte d'identité tiers Google. Si le compte est valide, 
     * force l'affichage du sélecteur de date de naissance pour compléter les exigences de l'API Lynkx.
     *
     * @param account L'instance {@link GoogleSignInAccount} contenant les informations de l'utilisateur.
     */
    private void handleGoogleAccount(GoogleSignInAccount account) {
        String email    = account.getEmail();
        String googleId = account.getId();
        String pseudo   = (account.getDisplayName() != null && !account.getDisplayName().isEmpty())
                ? account.getDisplayName()
                : "Utilisateur";

        if (email == null || googleId == null) {
            DialogHelper.showError(this, getString(R.string.error_google_title),
                    getString(R.string.error_google_no_account));
            return;
        }

        // Affichage obligatoire du picker de naissance pour satisfaire la contrainte d'âge de l'infrastructure
        showBirthdayPicker(birthday -> {
            vm.setLastEmail(email);
            vm.register(email, googleId, birthday, "fr", pseudo);
        });
    }

    /**
     * Génère et affiche une boîte de dialogue modale personnalisée contenant trois structures {@link NumberPicker}
     * interconnectées pour composer de façon robuste et assistée une date de naissance valide.
     * <p>
     * <b>Mécanisme dynamique :</b> L'année maximale sélectionnable est bridée dynamiquement à l'année courante 
     * moins 18 ans. Un écouteur de changement (OnValueChangeListener) recalcule à chaque modification le nombre 
     * réel de jours du mois cible (gestion des années bissextiles incluse) pour empêcher la saisie de dates impossibles.
     * </p>
     *
     * @param onConfirm Le callback d'action (Consumer) propageant la date validée au format {@code JJ/MM/AAAA}.
     */
    private void showBirthdayPicker(Consumer<String> onConfirm) {
        View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.dialog_birthday_picker, null);

        NumberPicker pickerDay   = dialogView.findViewById(R.id.picker_day);
        NumberPicker pickerMonth = dialogView.findViewById(R.id.picker_month);
        NumberPicker pickerYear  = dialogView.findViewById(R.id.picker_year);

        // Calcul dynamique du repère d'âge limite légal à l'instant T (Année en cours - 18)
        Calendar max = Calendar.getInstance();
        max.add(Calendar.YEAR, -18);

        pickerYear.setMinValue(MIN_YEAR);
        pickerYear.setMaxValue(max.get(Calendar.YEAR));
        pickerYear.setValue(max.get(Calendar.YEAR));
        pickerYear.setWrapSelectorWheel(false);

        pickerMonth.setMinValue(0);
        pickerMonth.setMaxValue(11);
        pickerMonth.setDisplayedValues(getResources().getStringArray(R.array.months));
        pickerMonth.setValue(max.get(Calendar.MONTH));
        pickerMonth.setWrapSelectorWheel(true);

        pickerDay.setMinValue(1);
        pickerDay.setMaxValue(daysInMonth(max.get(Calendar.YEAR), max.get(Calendar.MONTH)));
        pickerDay.setValue(max.get(Calendar.DAY_OF_MONTH));
        pickerDay.setWrapSelectorWheel(false);

        // Écouteur de synchronisation pour recalculer dynamiquement la borne des jours
        NumberPicker.OnValueChangeListener refreshDays = (p, o, n) -> {
            int maxD = daysInMonth(pickerYear.getValue(), pickerMonth.getValue());
            pickerDay.setMaxValue(maxD);
            if (pickerDay.getValue() > maxD) pickerDay.setValue(maxD);
        };
        pickerMonth.setOnValueChangedListener(refreshDays);
        pickerYear.setOnValueChangedListener(refreshDays);

        new AlertDialog.Builder(this)
                .setView(dialogView)
                .setPositiveButton(getString(R.string.dialog_birthday_positive), (dialog, which) -> {
                    int day   = pickerDay.getValue();
                    int month = pickerMonth.getValue() + 1; // Ajustement du décalage base 0 vers calendrier civil
                    int year  = pickerYear.getValue();
                    String date = String.format(Locale.FRANCE, "%02d/%02d/%04d", day, month, year);

                    if (!isAtLeast18(date)) {
                        tvBirthdayError.setText(getString(R.string.error_age_minimum));
                        tvBirthdayError.setVisibility(View.VISIBLE);
                        return;
                    }
                    onConfirm.accept(date);
                })
                .setNegativeButton(getString(R.string.dialog_birthday_negative), null)
                .show();
    }

    /**
     * Détermine le nombre maximal exact de jours contenus dans un mois spécifique pour une année donnée.
     *
     * @param year         L'année civile de contrôle.
     * @param month0based  L'index du mois exprimé en base 0 (0 = Janvier, 11 = Décembre).
     * @return La valeur entière maximale de jours pour cette configuration temporelle.
     */
    private int daysInMonth(int year, int month0based) {
        Calendar c = Calendar.getInstance();
        c.set(year, month0based, 1);
        return c.getActualMaximum(Calendar.DAY_OF_MONTH);
    }

    /**
     * Valide de façon chronologique si la date de naissance soumise confère un âge supérieur ou égal à 18 ans 
     * par rapport à la date système actuelle de l'appareil.
     *
     * @param ddMMyyyy La chaîne représentant la date formattée sous le motif {@code JJ/MM/AAAA}.
     * @return {@code true} si l'utilisateur est majeur, {@code false} s'il est mineur ou si le parsing échoue.
     */
    private boolean isAtLeast18(String ddMMyyyy) {
        try {
            String[] p = ddMMyyyy.split("/");
            Calendar birth = Calendar.getInstance();
            birth.set(Integer.parseInt(p[2]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[0]));

            Calendar limit = Calendar.getInstance();
            limit.add(Calendar.YEAR, -18);

            return !birth.after(limit); // Vrai si la date de naissance se situe avant ou sur la limite des 18 ans écoulés
        } catch (Exception e) {
            return false;
        }
    }
}