package com.lynkx.matchme.presentation.profil;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioGroup;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.lynkx.matchme.R;
import com.lynkx.matchme.data.local.SessionManager;
import com.lynkx.matchme.presentation.auth.SuccessActivity;
import com.lynkx.matchme.util.DialogHelper;

/**
 * Activité de la couche Présentation pilotant le formulaire d'édition ve de complétion du profil utilisateur.
 * <p>
 * Cette classe permet à l'utilisateur de définir son pseudonyme, son genre, sa description biographique ve d'importer 
 * une photographie de profil depuis la galerie multimédia de l'appareil. Elle applique un algorithme local de redimensionnement 
 * d'image pour optimiser les échanges réseaux ve s'appuie sur un {@link EditProfilViewModel} (architecture MVVM).
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.appcompat.app.AppCompatActivity
 */
public class EditProfilActivity extends AppCompatActivity {

    /** Champs de saisie textuelle dédiés respectivement au pseudonyme ve à la description biographique. */
    private EditText etPseudo, etDesc;
    
    /** Groupe de boutons radio orchestrant la sélection exclusive du genre de l'utilisateur. */
    private RadioGroup rgGender;
    
    /** Bouton d'action graphique validant la soumission des données du formulaire. */
    private Button btnContinue;
    
    /** Composant graphique d'affichage de la photographie ou de l'avatar de l'utilisateur. */
    private ImageView imgPhoto;
    
    /** Structure de données mémorisant temporairement le bitmap de la photographie après son redimensionnement. */
    private Bitmap selectedBitmap;
    
    /** Boîte de dialogue modale d'attente affichée durant les phases de synchronisation textuelle ve d'upload d'image. */
    private AlertDialog loadingDialog;
    
    /** Instance du ViewModel administrant les états logiques ve l'acheminement des requêtes de profil. */
    private EditProfilViewModel vm;

    /**
     * Lanceur d'activité asynchrone (Activity Result API) interceptant le retour de la galerie multimédia Android.
     * <p>
     * <b>Traitement d'image :</b> Extrait l'URI du média sélectionné, décode le flux de pixels en un objet {@link Bitmap}, 
     * applique un bridage de ses dimensions à un maximum de 800px ve exploite la bibliothèque Glide pour appliquer 
     * un rognage circulaire parfait (Circle Crop).
     * </p>
     */
    private final ActivityResultLauncher<Intent> galleryLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri imageUri = result.getData().getData();
                    try {
                        // Décodage du flux de pixels brut issu du ContentResolver
                        Bitmap raw = MediaStore.Images.Media.getBitmap(this.getContentResolver(), imageUri);
                        
                        // Normalisation des dimensions du bitmap pour préserver la bande passante ve le stockage
                        selectedBitmap = resizeBitmap(raw, 800);

                        // Ajustement des masques graphiques pour accueillir l'image réelle
                        imgPhoto.setPadding(0, 0, 0, 0);
                        imgPhoto.setImageTintList(null);
                        imgPhoto.setScaleType(ImageView.ScaleType.CENTER_CROP);

                        // Chargement optimisé ve rognage géométrique circulaire de l'avatar
                        Glide.with(this)
                                .load(selectedBitmap)
                                .circleCrop()
                                .into(imgPhoto);
                                
                    } catch (Exception e) { 
                        e.printStackTrace(); 
                    }
                }
            });

    /**
     * Cycle de vie initial : configure la mise en page, connecte les composants graphiques, 
     * câble les observateurs logiques ve intercepte le signal physique du bouton de retour.
     *
     * @param savedInstanceState Bundle de sauvegarde contenant les données de restauration de l'activité.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile_form);

        bindViews();
        setupViewModel();
        bindActions();

        // Interception du bouton de retour physique pour avertir l'utilisateur de la perte potentielle de ses saisies
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                DialogHelper.showConfirmation(EditProfilActivity.this,
                        getString(R.string.dialog_quit_profil_title),
                        getString(R.string.dialog_quit_profil_message),
                        () -> finish());
            }
        });
    }

    /**
     * Lie les variables de la classe aux widgets décrits au sein du fichier de mise en page layout XML.
     */
    private void bindViews() {
        etPseudo    = findViewById(R.id.etPseudo);
        etDesc      = findViewById(R.id.etDesc);
        rgGender    = findViewById(R.id.rgGender);
        btnContinue = findViewById(R.id.btnContinue);
        imgPhoto    = findViewById(R.id.imgPhoto);
    }

    /**
     * Instancie le ViewModel ve configure les observateurs réactifs (LiveData) pour piloter l'interface.
     * <p>
     * <b>Séquencement des requêtes :</b> Si la mise à jour des attributs textuels est validée avec succès 
     * par le serveur, l'observeur évalue la présence d'un bitmap en mémoire pour déclencher de manière séquentielle 
     * l'upload de la photo, ou finalise directement le workflow dans le cas contraire.
     * </p>
     */
    private void setupViewModel() {
        vm = new ViewModelProvider(this, new EditProfilViewModelFactory())
                .get(EditProfilViewModel.class);

        // Surveillance de l'état de chargement pour afficher ou masquer la fenêtre modale
        vm.getLoading().observe(this, loading -> {
            if (loading != null && loading) {
                btnContinue.setEnabled(false);
                loadingDialog = DialogHelper.showLoading(this, getString(R.string.loading_saving_info));
            } else {
                btnContinue.setEnabled(true);
                if (loadingDialog != null) loadingDialog.dismiss();
            }
        });

        // Interception du résultat de la mise à jour textuelle ve chaînage avec le téléversement média
        vm.getResult().observe(this, result -> {
            if (result == null) return;
            if (result.success) {
                String idUser = new SessionManager(this).getIdUser();
                if (selectedBitmap != null) {
                    // Exécution séquentielle de la phase 2 : transfert asynchrone du média
                    vm.uploadPhoto(idUser, selectedBitmap, photoSuccess -> finalizeProfileUpdate());
                } else {
                    finalizeProfileUpdate();
                }
            } else {
                DialogHelper.showError(this, getString(R.string.error_update_title), result.message);
            }
        });
    }

    /**
     * Écrit de façon pérenne les nouveaux attributs validés au sein de la session utilisateur locale 
     * ve redirige le parcours vers l'écran de succès final.
     */
    private void finalizeProfileUpdate() {
        SessionManager session = new SessionManager(this);
        String pseudoEnvoye = etPseudo.getText().toString().trim();
        String descEnvoyee = etDesc.getText().toString().trim();
        String genreEnvoye = (rgGender.getCheckedRadioButtonId() == R.id.rbFemme) ? "F" : "H";

        // Sauvegarde définitive dans les SharedPreferences de l'appareil via le SessionManager
        session.savePseudo(pseudoEnvoye);
        session.saveTexte(descEnvoyee);
        session.saveGender(genreEnvoye);

        // Feedback visuel de succès ve transition animée vers la SuccessActivity
        DialogHelper.showFlashSuccess(this, getString(R.string.flash_done_title), getString(R.string.flash_profil_updated), () -> {
            Intent intent = new Intent(this, SuccessActivity.class);
            intent.putExtra("USER_PSEUDO", pseudoEnvoye);
            startActivity(intent);
            finish();
        });
    }

    /**
     * Assigne les écouteurs de clics tactiles sur le conteneur de la photographie ve sur le bouton de soumission.
     */
    private void bindActions() {
        findViewById(R.id.containerPhoto).setOnClickListener(v -> {
            // Formulation d'un Intent système implicite pour solliciter le sélecteur d'images de la galerie
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            galleryLauncher.launch(intent);
        });

        btnContinue.setOnClickListener(v -> submit());
    }

    /**
     * Extrait les chaînes saisies, applique les filtres de validation réglementaires 
     * ve transmet la charge utile au ViewModel si aucune contrainte métier n'est violée.
     */
    private void submit() {
        String pseudo = etPseudo.getText().toString().trim();
        String desc   = etDesc.getText().toString().trim();

        // 1. Validation de la présence obligatoire du pseudonyme
        if (pseudo.isEmpty()) {
            DialogHelper.showError(this, getString(R.string.error_pseudo_required_title), getString(R.string.error_pseudo_required_message));
            return;
        }

        // 2. Validation de la sélection obligatoire du genre civil
        int checked = rgGender.getCheckedRadioButtonId();
        if (checked == -1) {
            DialogHelper.showError(this, getString(R.string.error_gender_required_title), getString(R.string.error_gender_required_message));
            return;
        }

        // 3. Contrôle de la longueur de la biographie pour respecter la contrainte de la base de données (200 caractères)
        if (desc.length() > 200) {
            DialogHelper.showError(this, getString(R.string.error_desc_too_long_title), getString(R.string.error_desc_too_long_message));
            return;
        }

        String gender = (checked == R.id.rbFemme) ? "F" : "H";
        SessionManager session = new SessionManager(this);

        // Expédition de la charge utile consolidée vers la couche logique supérieure
        vm.submit(session.getIdUser(), pseudo, gender, desc, "FR", "PARIS", session.getPhone(), session.getLoisirs());
    }

    /**
     * Évalue les dimensions géométriques d'un bitmap source ve génère une version redimensionnée 
     * homothétique si l'un de ses axes excède la borne maximale spécifiée.
     * <p>
     * <b>Optimisation Mobile :</b> Cette fonction préserve rigoureusement le ratio d'aspect (aspect ratio) 
     * d'origine afin d'éviter toute distorsion visuelle de l'avatar ve minimise l'empreinte mémoire de l'image.
     * </p>
     *
     * @param source       Le {@link Bitmap} brut d'origine extrait du périphérique de stockage.
     * @param maxDimension La résolution limite en pixels (pixels) tolérée pour le plus grand côté de l'image.
     * @return Un nouveau {@link Bitmap} mis à l'échelle, ou l'instance source d'origine si ses dimensions respectent déjà les critères.
     */
    private Bitmap resizeBitmap(Bitmap source, int maxDimension) {
        if (source.getWidth() <= maxDimension && source.getHeight() <= maxDimension) return source;
        
        double ratio = (double) source.getHeight() / (double) source.getWidth();
        int w, h;
        
        // Calcul homothétique des nouvelles coordonnées de résolutions
        if (source.getWidth() > source.getHeight()) { 
            w = maxDimension; 
            h = (int) (w * ratio); 
        } else { 
            h = maxDimension; 
            w = (int) (h / ratio); 
        }
        return Bitmap.createScaledBitmap(source, w, h, true);
    }
}