package com.lynkx.matchme.presentation.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.util.Base64;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.lynkx.matchme.BuildConfig;
import com.lynkx.matchme.R;
import com.lynkx.matchme.data.local.SessionManager;
import com.lynkx.matchme.presentation.home.HomeActivity;
import com.lynkx.matchme.util.DialogHelper;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Activité de la couche Présentation orchestrant l'écran d'authentification (Connexion) de l'application.
 * <p>
 * Cette classe prend en charge la vérification des identifiants locaux, l'intégration du fournisseur d'identité
 * tiers Google Sign-In, la réinitialisation des mots de passe oubliés, ainsi que la configuration des préférences
 * de session locale via le composant {@link SessionManager}.
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.appcompat.app.AppCompatActivity
 */
public class LoginActivity extends AppCompatActivity {

    /** Composants de saisie textuelle pour l'identifiant et le mot de passe de l'utilisateur. */
    EditText etUsername, etPassword;

    /** Bouton de validation pour déclencher la soumission du formulaire d'authentification. */
    Button btnLogin;

    /** Bouton de retour permettant de clore l'activité courante et de revenir à l'écran précédent. */
    ImageButton btnBack;

    /** Commutateur graphique (icône d'œil) permettant d'alterner le masquage ou l'affichage du mot de passe. */
    ImageView ivTogglePassword;

    /** Éléments textuels interactifs redirigeant vers l'inscription ou la récupération de compte. */
    TextView tvGoToSignup, tvForgotPassword;

    /** Indicateur logique d'état qualifiant la visibilité en clair du mot de passe. */
    boolean isPasswordVisible = false;

    /** Identifiant technique pour la construction de l'en-tête de sécurité réseau Authorization Basic. */
    private final String BASIC_USER = BuildConfig.API_KEY;
    private final String BASIC_PASS = BuildConfig.API_PASS;

    /** Client applicatif requis pour configurer et initialiser le workflow d'authentification Google. */
    private GoogleSignInClient googleSignInClient;

    /**
     * Lanceur d'activité asynchrone (Activity Result API) interceptant le retour du flux d'authentification Google.
     * Extrait le compte connecté, isole les pivots d'identification et délègue la validation finale au serveur Lynkx.
     * <p>
     * Les codes d'erreur Google sont convertis en messages explicites pour l'utilisateur.
     * Le code 12501 (annulation volontaire) est silencieux — aucune alerte n'est affichée.
     * </p>
     */
    private final ActivityResultLauncher<Intent> googleSignInLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                Task<GoogleSignInAccount> task =
                        GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                try {
                    GoogleSignInAccount account = task.getResult(ApiException.class);
                    String email    = account.getEmail();
                    String googleId = account.getId();

                    if (email == null || googleId == null) {
                        DialogHelper.showError(this, getString(R.string.error_google_title),
                                getString(R.string.error_google_no_account));
                        return;
                    }

                    // Exécution de la requête réseau sur un thread d'arrière-plan dédié
                    new Thread(() -> loginToServer(email, googleId)).start();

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
     * Initialise l'interface graphique de l'activité, lie les composants graphiques et configure les écouteurs d'événements.
     *
     * @param savedInstanceState État de l'instance sauvegardé contenant les données d'identification ou de restauration de l'activité.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Liaison des widgets décrits au sein du fichier de mise en page XML (Layout)
        etUsername       = findViewById(R.id.etUsername);
        etPassword       = findViewById(R.id.etPassword);
        ivTogglePassword = findViewById(R.id.ivTogglePassword);
        btnLogin         = findViewById(R.id.btnLogin);
        btnBack          = findViewById(R.id.btn_back);
        tvGoToSignup     = findViewById(R.id.tv_go_to_signup);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);
        LinearLayout btnGoogleLogin = findViewById(R.id.btn_google_login);

        // Configuration des options d'authentification Google pour demander le profil de base et l'adresse e-mail
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .requestId()
                .build();
        googleSignInClient = GoogleSignIn.getClient(this, gso);

        // Alternance de la visibilité des caractères du mot de passe avec repositionnement du curseur
        ivTogglePassword.setOnClickListener(v -> {
            if (isPasswordVisible) {
                etPassword.setTransformationMethod(PasswordTransformationMethod.getInstance());
                ivTogglePassword.setImageResource(R.drawable.ic_eye_open);
                isPasswordVisible = false;
            } else {
                etPassword.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
                ivTogglePassword.setImageResource(R.drawable.ic_eye_closed);
                isPasswordVisible = true;
            }
            etPassword.setSelection(etPassword.getText().length());
        });

        btnBack.setOnClickListener(v -> finish());

        tvGoToSignup.setOnClickListener(v ->
                startActivity(new Intent(this, SignupActivity.class)));

        // Traitement de la demande de réinitialisation de mot de passe autonome
        tvForgotPassword.setOnClickListener(v -> {
            String email = etUsername.getText().toString().trim();
            if (email.isEmpty()) {
                DialogHelper.showError(this,
                        getString(R.string.error_email_required_title),
                        getString(R.string.error_email_required_message));
                return;
            }
            new Thread(() -> forgotPassword(email)).start();
        });

        // Déclenchement du processus classique d'authentification après validation des champs
        btnLogin.setOnClickListener(v -> {
            String username = etUsername.getText().toString().trim();
            String password = etPassword.getText().toString().trim();
            if (username.isEmpty() || password.isEmpty()) {
                DialogHelper.showError(this,
                        getString(R.string.error_incomplete_fields_title),
                        getString(R.string.error_incomplete_fields_message));
                return;
            }
            new Thread(() -> loginToServer(username, password)).start();
        });

        // Déclenchement du processus d'authentification Google (déconnexion préalable forcée pour le choix du compte)
        btnGoogleLogin.setOnClickListener(v ->
                googleSignInClient.signOut().addOnCompleteListener(this, task ->
                        googleSignInLauncher.launch(googleSignInClient.getSignInIntent())
                )
        );
    }

    /**
     * Génère l'en-tête de protocole HTTP requis pour s'authentifier auprès de l'infrastructure de l'API Lynkx.
     *
     * @return Une chaîne de caractères formatée pour l'en-tête de sécurité {@code Authorization: Basic [...]}.
     */
    private String basicAuthHeader() {
        String credentials = BASIC_USER + ":" + BASIC_PASS;
        return "Basic " + Base64.encodeToString(
                credentials.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
    }

    /**
     * Initialise une requête réseau POST asynchrone pour soumettre une demande de récupération de mot de passe.
     * <p>
     * <b>Comportement de l'API :</b> Transmet l'e-mail cible au script sécurisé {@code LY-oubli_mdp.php}
     * accompagné du code langue de l'appareil pour formater le courriel de retour. Les réponses applicatives
     * sont interceptées et sémantisées sur le thread graphique principal.
     * </p>
     *
     * @param email L'adresse électronique associée au compte à restaurer.
     */
    private void forgotPassword(String email) {
        try {
            URL url = new URL("https://www.nicolas-denis.net/lynkx/Scripts/LY-oubli_mdp.php");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Authorization", basicAuthHeader());
            conn.setRequestProperty("Content-Type", "application/json");

            JSONObject jsonBody = new JSONObject();
            jsonBody.put("mail_user_Gw95", email);
            jsonBody.put("langue_h97E", Locale.getDefault().getLanguage());

            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.toString().getBytes(StandardCharsets.UTF_8));
            }

            InputStream is = conn.getInputStream();
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(is, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
            reader.close();
            String response = sb.toString();

            Log.d("FORGOT_PASSWORD", "Response = " + response);

            // Resynchronisation obligatoire sur le thread de l'interface utilisateur pour la mise à jour des dialogues
            runOnUiThread(() -> {
                if (response == null || response.trim().isEmpty()) {
                    DialogHelper.showFlashSuccess(this,
                            getString(R.string.flash_email_sent_title),
                            getString(R.string.flash_email_sent_message), () -> {});
                    return;
                }
                try {
                    JSONObject json = new JSONObject(response);
                    if (json.getInt("agree") == 0) {
                        DialogHelper.showFlashSuccess(this,
                                getString(R.string.flash_email_sent_title),
                                getString(R.string.flash_email_sent_message), () -> {});
                    } else {
                        DialogHelper.showError(this,
                                getString(R.string.flash_email_sent_title),
                                getString(R.string.error_no_account_for_email));
                    }
                } catch (Exception e) {
                    DialogHelper.showFlashSuccess(this,
                            getString(R.string.flash_email_sent_title),
                            getString(R.string.flash_email_sent_message), () -> {});
                }
            });

        } catch (Exception e) {
            runOnUiThread(() -> DialogHelper.showError(this,
                    getString(R.string.error_network_title),
                    getString(R.string.error_server_unreachable)));
            e.printStackTrace();
        }
    }

    /**
     * Soumet une intention d'authentification auprès de la passerelle réseau distante Lynkx.
     * <p>
     * <b>Cycle d'authentification :</b> Envoie la charge utile JSON chiffrée en Basic Auth au script
     * {@code LY-connexion.php}. Si l'attribut de réponse {@code agree} est égal à {@code "0"}, l'activité extrait
     * l'ensemble du profil utilisateur, initialise de manière persistante la session applicative locale et
     * redirige l'utilisateur vers le tableau de bord principal (HomeActivity).
     * </p>
     *
     * @param username L'identifiant réseau (adresse de courrier électronique) soumis.
     * @param password Le mot de passe associé en clair.
     */
    private void loginToServer(String username, String password) {
        try {
            URL url = new URL("https://www.nicolas-denis.net/lynkx/Scripts/LY-connexion.php");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Authorization", basicAuthHeader());
            conn.setRequestProperty("Content-Type", "application/json");

            JSONObject jsonBody = new JSONObject();
            jsonBody.put("mail_user_4Wb3", username);
            jsonBody.put("pwd_user_x5X8", password);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.toString().getBytes(StandardCharsets.UTF_8));
            }

            InputStream is = conn.getInputStream();
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(is, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
            reader.close();
            String response = sb.toString();

            Log.d("LOGIN", response);

            runOnUiThread(() -> {
                try {
                    JSONObject json = new JSONObject(response);
                    if (json.getString("agree").equals("0")) {
                        // Extraction et mapping complet des attributs du profil utilisateur connecté
                        String idUser   = json.getString("id_user");
                        String pseudo   = json.getString("pseudo_user");
                        String gender   = json.optString("gender_user",  "H");
                        String birthday = json.optString("birthday_user", "");
                        String country  = json.optString("country_user",  "FR");
                        String city     = json.optString("city_user",     "");
                        String texte    = json.optString("texte",         "");
                        String loisirs  = json.optString("loisirs",       "");

                        // Persistance locale définitive des attributs au sein des SharedPreferences (SessionManager)
                        new SessionManager(this).saveFullSession(
                                idUser, username, pseudo, gender, city, country,
                                birthday, texte, loisirs, "");

                        // Notification de succès graphique (Flash Success) et routage vers la HomeActivity
                        DialogHelper.showFlashSuccess(this,
                                getString(R.string.flash_login_success_title),
                                getString(R.string.flash_login_success_message, pseudo), () -> {
                                    startActivity(new Intent(this, HomeActivity.class));
                                    finish();
                                });
                    } else {
                        DialogHelper.showError(this,
                                getString(R.string.error_network_title),
                                getString(R.string.error_login_wrong_credentials));
                    }
                } catch (Exception e) {
                    DialogHelper.showError(this,
                            getString(R.string.error_network_title),
                            getString(R.string.error_network_message));
                }
            });

        } catch (Exception e) {
            runOnUiThread(() -> DialogHelper.showError(this,
                    getString(R.string.error_network_title),
                    getString(R.string.error_network_message)));
        }
    }
}