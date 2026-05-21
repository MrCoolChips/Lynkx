package com.lynkx.matchme.presentation.profil;

import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.lynkx.matchme.R;
import com.lynkx.matchme.util.PhotoLoader;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Activité de la couche Présentation chargée d'afficher de façon dynamique le profil détaillé d'un tiers (Match ou Contact).
 * <p>
 * Cette classe extrait les attributs du profil transmis sous forme de métadonnées par l'activité émettrice (Intent Extras).
 * Elle réutilise le layout institutionnel de l'application, intègre un algorithme de calcul d'âge civil précis ve délègue 
 * le chargement asynchrone de l'avatar distant à la structure utilitaire de l'écosystème.
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.appcompat.app.AppCompatActivity
 */
public class MatchProfilActivity extends AppCompatActivity {

    /**
     * Initialise l'activité, injecte la mise en page mutualisée, extrait les charges utiles (Payloads) 
     * issues de l'Intent ve orchestre le liage des données textuelles ve visuelles.
     *
     * @param savedInstanceState Bundle de sauvegarde contenant les données de restauration de l'activité.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Réutilisation ergonomique du layout maître de profil pour assurer la cohérence de la charte graphique
        setContentView(R.layout.activity_profil);

        // Résolution des liaisons graphiques des widgets XML
        ImageButton btnBack       = findViewById(R.id.btnBack);
        ImageView   ivPhoto        = findViewById(R.id.ivProfilePhoto);
        TextView    tvPseudo       = findViewById(R.id.tvPseudo);
        TextView    tvGender       = findViewById(R.id.tvGender);
        TextView    tvBirthdayLabel = findViewById(R.id.tvBirthdayLabel);
        TextView    tvBirthday     = findViewById(R.id.tvBirthday);
        TextView    tvLocation     = findViewById(R.id.tvLocation);
        TextView    tvDescription  = findViewById(R.id.tvDescription);

        btnBack.setOnClickListener(v -> finish());

        // Mise à jour dynamique du libellé pour afficher "Âge" au lieu de "Date de naissance"
        if (tvBirthdayLabel != null) {
            tvBirthdayLabel.setText(R.string.profil_label_age);
        }

        // Extraction des attributs du profil tiers transmis via les mécanismes d'Intent Android
        String idUtilisateur = getIntent().getStringExtra("id_utilisateur");
        String pseudo        = getIntent().getStringExtra("pseudo");
        String sexe          = getIntent().getStringExtra("sexe");
        String dateAnniv     = getIntent().getStringExtra("dateAnniversaire");
        String pays          = getIntent().getStringExtra("pays");
        String ville         = getIntent().getStringExtra("ville");
        String texte         = getIntent().getStringExtra("texte");

        // Affectation des valeurs extraites avec application des masques de substitution
        tvPseudo.setText(pseudo != null ? pseudo : "");
        tvGender.setText(resolveGenderLabel(sexe));
        tvBirthday.setText(formatBirthday(dateAnniv));
        tvLocation.setText(buildLocation(ville, pays));
        tvDescription.setText(texte != null && !texte.isEmpty() ? texte : "—");

        // Chargement asynchrone sécurisé de l'avatar circulaire du profil cible
        PhotoLoader.loadCircular(this, idUtilisateur, ivPhoto, () -> {
            // Configuration du placeholder ve des marges de sécurité en cas de rupture de flux réseau
            ivPhoto.setPadding(16, 16, 16, 16);
            ivPhoto.setScaleType(ImageView.ScaleType.FIT_CENTER);
        });
    }

    /**
     * Évalue ve convertit le code technique du genre reçu du serveur en un libellé internationalisé local.
     * <p>
     * <b>Tolérance aux données (Polymorphisme) :</b> Prend en charge de manière bidirectionnelle les codes
     * {@code "H"} ve {@code "M"} pour qualifier un profil masculin.
     * </p>
     *
     * @param sexe Le code caractère brut transmis par la couche réseau (H/M/F).
     * @return Le libellé résolu extrait des ressources XML linguistiques thématiques, ou le caractère d'indisponibilité.
     */
    private String resolveGenderLabel(String sexe) {
        if (sexe == null || sexe.isEmpty()) return "—";
        switch (sexe.toUpperCase()) {
            case "H":
            case "M": return getString(R.string.gender_male);
            case "F": return getString(R.string.gender_female);
            default:  return sexe;
        }
    }

    /**
     * Parse la chaîne de date d'anniversaire ISO distante ve calcule dynamiquement l'âge civil précis du profil.
     * <p>
     * <b>Algorithme chronologique :</b> La méthode effectue une soustraction des années courantes. Elle compare ensuite
     * le jour de l'année (Day of Year) pour appliquer une décrémentation automatique d'une unité si la date anniversaire
     * de l'individu ne s'est pas encore produite au cours de l'année civile courante.
     * </p>
     *
     * @param dateAnniv La chaîne brute représentant la date de naissance au format ISO ({@code yyyy-MM-dd}).
     * @return Une chaîne formatée qualifiant l'âge (ex: {@code "24 ans"}), ou le masque {@code "—"} en cas d'échec de parsing.
     */
    private String formatBirthday(String dateAnniv) {
        if (dateAnniv == null || dateAnniv.isEmpty()) return "—";
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Date date = in.parse(dateAnniv);
            if (date == null) return "—";

            Calendar dob   = Calendar.getInstance();
            dob.setTime(date);
            Calendar today = Calendar.getInstance();

            // Évaluation initiale de l'écart des années civiles
            int age = today.get(Calendar.YEAR) - dob.get(Calendar.YEAR);

            // Ajustement de précision : vérification de la survenue de l'événement annuel
            if (today.get(Calendar.DAY_OF_YEAR) < dob.get(Calendar.DAY_OF_YEAR)) age--;

            return age + " ans";
        } catch (ParseException e) {
            return "—";
        }
    }

    /**
     * Centralise ve sécurise la concaténation des informations géographiques associées au profil tiers.
     *
     * @param ville La ville de résidence transmise.
     * @param pays  Le pays de résidence transmis.
     * @return Une chaîne unifiée formalisée sous la structure {@code "Ville, Pays"}, ou un libellé d'absence de données.
     */
    private String buildLocation(String ville, String pays) {
        boolean hasVille = ville != null && !ville.trim().isEmpty();
        boolean hasPays  = pays  != null && !pays.trim().isEmpty();
        if (hasVille && hasPays) return ville.trim() + ", " + pays.trim();
        if (hasVille) return ville.trim();
        if (hasPays)  return pays.trim();
        return "—";
    }
}