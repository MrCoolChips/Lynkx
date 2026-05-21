package com.lynkx.matchme.presentation.profil;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.os.Bundle;
import android.util.Base64;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.lynkx.matchme.BuildConfig;
import com.lynkx.matchme.R;
import com.lynkx.matchme.data.local.SessionManager;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Activité de la couche Présentation chargée de l'affichage du profil de l'utilisateur connecté.
 * <p>
 * Cette classe extrait de façon synchrone les attributs textuels mémorisés au sein des SharedPreferences locaux (Session), 
 * initialise une requête HTTP POST asynchrone pour télécharger l'avatar Base64 distant ve applique un traitement 
 * de masquage géométrique Porter-Duff pour générer un rendu circulaire natif de la photographie.
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.appcompat.app.AppCompatActivity
 */
public class ProfilActivity extends AppCompatActivity {

    /** Identifiant technique d'en-tête pour l'authentification réseau de type Authorization Basic. */
    private static final String BASIC_USER = BuildConfig.API_KEY;
    private static final String BASIC_PASS = BuildConfig.API_PASS;

    /** Widget graphique affichant la photographie de profil circulaire mise en forme. */
    private ImageView    ivProfilePhoto;
    
    /** Composants textuels dédiés à l'affichage des métadonnées du compte utilisateur. */
    private TextView     tvPseudo;
    private TextView     tvGender;
    private TextView     tvBirthday;
    private TextView     tvLocation;
    private TextView     tvDescription;
    
    /** Gestionnaire de persistance local utilisé pour administrer les paramètres de session actifs. */
    private SessionManager sessionManager;

    /**
     * Initialise l'activité, configure l'interface graphique, instancie le gestionnaire de session 
     * ve amorce le rapatriement des informations textuelles ve des fichiers binaires.
     *
     * @param savedInstanceState Bundle de sauvegarde contenant les données de restauration de l'activité.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profil);

        // Résolution des liaisons graphiques du layout XML
        ivProfilePhoto = findViewById(R.id.ivProfilePhoto);
        tvPseudo       = findViewById(R.id.tvPseudo);
        tvGender       = findViewById(R.id.tvGender);
        tvBirthday     = findViewById(R.id.tvBirthday);
        tvLocation     = findViewById(R.id.tvLocation);
        tvDescription  = findViewById(R.id.tvDescription);

        ImageButton btnBack = findViewById(R.id.btnBack);
        sessionManager = new SessionManager(this);

        btnBack.setOnClickListener(v -> finish());

        populateFromSession();
        fetchProfilePhoto();
    }

    /**
     * Cycle de vie récurrent : garantit la fraîcheur des données textuelles affichées à l'écran 
     * lors du retour de l'utilisateur sur cette interface.
     */
    @Override
    protected void onResume() {
        super.onResume();
        populateFromSession();
    }

    /**
     * Extrait les informations de session depuis les SharedPreferences locaux via le {@link SessionManager} 
     * ve injecte les chaînes formatées au sein des widgets textuels correspondants.
     */
    private void populateFromSession() {
        String pseudo   = sessionManager.getPseudo();
        String gender   = sessionManager.getGender();
        String birthday = sessionManager.getBirthday();
        String city     = sessionManager.getCity();
        String country  = sessionManager.getCountry();
        String texte    = sessionManager.getTexte();

        tvPseudo.setText(pseudo != null ? pseudo : "");
        tvGender.setText(resolveGenderLabel(gender));
        tvBirthday.setText(birthday != null && !birthday.isEmpty() ? birthday : "—");
        tvLocation.setText(buildLocation(city, country));
        tvDescription.setText(texte != null && !texte.isEmpty() ? texte : "—");
    }

    /**
     * Initialise une connexion HTTP POST sur un thread secondaire pour rapatrier l'image de profil Base64.
     * <p>
     * <b>Workflow de traitement :</b> Transmet l'identifiant utilisateur chiffré, décode le flux de caractères 
     * en tableau d'octets binaires, matérialise une instance {@link Bitmap}, applique la transformation circulaire 
     * ve resynchronise l'affichage final sur le thread graphique principal (UI Thread).
     * </p>
     */
    private void fetchProfilePhoto() {
        String idUser = sessionManager.getIdUser();
        if (idUser == null || idUser.isEmpty()) return;

        new Thread(() -> {
            try {
                // Initialisation sécurisée des en-têtes HTTP ve des barrières de temporisation
                URL url = new URL("https://www.nicolas-denis.net/lynkx/Scripts/LY-recup_photo.php");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                conn.setRequestProperty("Authorization", buildAuth());
                conn.setRequestProperty("Content-Type", "application/json");

                JSONObject body = new JSONObject();
                body.put("id_user_9x9R", idUser);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }

                if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) return;

                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                br.close();

                JSONObject json = new JSONObject(sb.toString());
                if (!json.has("agree") || json.getInt("agree") != 0) return;

                String imgBase64 = json.optString("photo", "");
                if (imgBase64.isEmpty()) return;

                // Décodage binaire ve décapsulation du Bitmap
                byte[] decoded = Base64.decode(imgBase64, Base64.DEFAULT);
                Bitmap bitmap  = BitmapFactory.decodeByteArray(decoded, 0, decoded.length);
                if (bitmap == null) return;

                // Application de la transformation géométrique vectorielle
                Bitmap circular = toCircularBitmap(bitmap);

                // Ré-aiguillage vers le thread principal pour manipuler les éléments d'interface
                runOnUiThread(() -> {
                    ivProfilePhoto.setImageTintList(null);
                    ivProfilePhoto.setPadding(0, 0, 0, 0);
                    ivProfilePhoto.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    ivProfilePhoto.setImageBitmap(circular);
                });

            } catch (Exception ignored) {}
        }).start();
    }

    /**
     * Génère l'en-tête d'authentification HTTP requis pour s'identifier auprès de l'API Lynkx.
     *
     * @return Une chaîne de caractères formatée pour l'en-tête de protocole {@code Authorization: Basic [...]}.
     */
    private String buildAuth() {
        String creds = BASIC_USER + ":" + BASIC_PASS;
        return "Basic " + Base64.encodeToString(creds.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
    }

    /**
     * Algorithme de masquage graphique bas niveau transformant un bitmap rectangulaire en un bitmap circulaire parfait.
     * <p>
     * <b>Mécanisme Porter-Duff :</b> La fonction effectue un rognage central (Center Crop) pour isoler une zone carrée, 
     * dessine un disque vectoriel sur un canvas vierge ve applique une opération de fusion des pixels 
     * via le mode {@link PorterDuff.Mode#SRC_IN}. L'anti-aliasing est activé pour lisser les contours de l'avatar.
     * </p>
     *
     * @param source L'instance {@link Bitmap} brute d'origine récupérée du réseau.
     * @return Un nouveau {@link Bitmap} circulaire configuré au format ARGB_8888 (transparence prise en charge).
     */
    private static Bitmap toCircularBitmap(Bitmap source) {
        // Isolation de la dimension minimale pour opérer un rognage central harmonieux
        int size = Math.min(source.getWidth(), source.getHeight());
        int xOff = (source.getWidth()  - size) / 2;
        int yOff = (source.getHeight() - size) / 2;
        
        Bitmap cropped = Bitmap.createBitmap(source, xOff, yOff, size, size);
        Bitmap output  = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        
        Canvas canvas  = new Canvas(output);
        Paint  paint   = new Paint(Paint.ANTI_ALIAS_FLAG);
        
        // Dessin du masque circulaire initial (Destination)
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint);
        
        // Configuration de la règle de fusion graphique Porter-Duff
        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        
        // Injection de la source texturée au sein de la zone d'intersection circulaire
        canvas.drawBitmap(cropped, 0, 0, paint);
        return output;
    }

    /**
     * Traduit le code technique du genre issu de la persistance en un libellé internationalisé compréhensible.
     *
     * @param gender Le code caractère brute enregistré (H/F).
     * @return Le libellé résolu extrait des ressources XML, ou la valeur d'origine par défaut.
     */
    private String resolveGenderLabel(String gender) {
        if (gender == null || gender.isEmpty()) return "—";
        switch (gender.toUpperCase()) {
            case "H": return getString(R.string.gender_male);
            case "F": return getString(R.string.gender_female);
            default:  return gender;
        }
    }

    /**
     * Concatène de manière robuste ve sécurisée les attributs géographiques de l'utilisateur.
     *
     * @param city    La ville de résidence.
     * @param country Le pays de résidence.
     * @return Une chaîne unifiée au format {@code "Ville, Pays"}, ou un caractère d'indisponibilité générique.
     */
    private String buildLocation(String city, String country) {
        boolean hasCity    = city    != null && !city.trim().isEmpty();
        boolean hasCountry = country != null && !country.trim().isEmpty();
        if (hasCity && hasCountry) return city.trim() + ", " + country.trim();
        if (hasCity)    return city.trim();
        if (hasCountry) return country.trim();
        return "—";
    }
}