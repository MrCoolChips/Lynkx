package com.lynkx.matchme.presentation.profil;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.util.Log;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioGroup;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.lynkx.matchme.BuildConfig;
import com.lynkx.matchme.R;
import com.lynkx.matchme.data.local.SessionManager;
import com.lynkx.matchme.util.DialogHelper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Activité permettant à l'utilisateur de modifier ses informations personnelles.
 * <p>
 * <b>Fonctionnalités :</b>
 * <ul>
 * <li>Modification du pseudo, de la description et du genre.</li>
 * <li>Changement de photo de profil avec sélection dans la galerie.</li>
 * <li>Détection intelligente des modifications non enregistrées lors du retour.</li>
 * <li>Traitement séquentiel : Enregistrement des textes puis Upload de l'image.</li>
 * </ul>
 * </p>
 */
public class EditInfosActivity extends AppCompatActivity {

    private EditText etPseudo, etDesc;
    private RadioGroup rgGender;
    private ImageView imgPhoto;
    private EditInfosViewModel vm;
    private SessionManager session;
    /** Stocke l'image sélectionnée avant l'upload */
    private Bitmap selectedBitmap;
    /** Référence du dialogue de progression pour fermeture asynchrone */
    private AlertDialog loadingDialog;

    /**
     * Gère le résultat de la sélection d'image dans la galerie Android.
     * Utilise Glide pour transformer l'URI en Bitmap circulaire.
     */
    private final ActivityResultLauncher<Intent> galleryLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    // Réinitialisation du style de l'ImageView pour la photo réelle
                    imgPhoto.setPadding(0, 0, 0, 0);
                    imgPhoto.setImageTintList(null);
                    imgPhoto.setScaleType(ImageView.ScaleType.CENTER_CROP);

                    Glide.with(this)
                            .asBitmap()
                            .load(uri)
                            .circleCrop()
                            .into(new CustomTarget<Bitmap>() {
                                @Override
                                public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                                    imgPhoto.setImageBitmap(resource); 
                                    selectedBitmap = resource; // Mise en mémoire pour l'upload futur
                                }
                                @Override
                                public void onLoadCleared(@Nullable Drawable placeholder) {}
                            });
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profil);

        session = new SessionManager(this);
        vm = new ViewModelProvider(this).get(EditInfosViewModel.class);

        etPseudo = findViewById(R.id.etEditPseudo);
        etDesc = findViewById(R.id.etEditDesc);
        rgGender = findViewById(R.id.rgGender);
        imgPhoto = findViewById(R.id.imgPhoto);
        // Gestion moderne du bouton retour via le Dispatcher
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                handleBackAction();
            }
        });

        loadInitialData();
        bindActions();
    }

    /**
     * Pré-remplit les champs avec les données stockées en session et charge la photo serveur.
     */
    private void loadInitialData() {
        etPseudo.setText(session.getPseudo());
        etDesc.setText(session.getTexte());
        String g = session.getGender();
        if ("H".equals(g)) rgGender.check(R.id.rbHomme);
        else if ("F".equals(g)) rgGender.check(R.id.rbFemme);
        // Appel réseau sur thread séparé pour récupérer l'image actuelle
        new Thread(this::fetchCurrentPhotoFromServer).start();
    }

    /**
     * Initialise les écouteurs de clics pour la photo, le retour et l'enregistrement.
     */
    private void bindActions() {
        findViewById(R.id.btn_back).setOnClickListener(v -> handleBackAction());
        // Clic sur l'avatar pour ouvrir la galerie
        findViewById(R.id.containerPhoto).setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            galleryLauncher.launch(i);
        });
        // Logique de sauvegarde globale
        findViewById(R.id.btnSaveProfil).setOnClickListener(v -> {
            String pseudo = etPseudo.getText().toString().trim();
            String desc = etDesc.getText().toString().trim();
            String gender = (rgGender.getCheckedRadioButtonId() == R.id.rbFemme) ? "F" : "H";
            // Validation de la présence du pseudo
            if (pseudo.isEmpty()) {
                DialogHelper.showError(this, getString(R.string.error_pseudo_required_title), getString(R.string.error_pseudo_required_message));
                return;
            }
            // UI Feedback : Désactivation et Loader
            v.setEnabled(false);
            loadingDialog = DialogHelper.showLoading(this, getString(R.string.loading_saving_profile));
            // 1. Mise à jour des textes via le ViewModel
            vm.updateProfil(session.getIdUser(), pseudo, gender, desc, success -> {
                if (success) {
                    // Maj session locale
                    session.savePseudo(pseudo);
                    session.saveTexte(desc);
                    session.saveGender(gender);

                    if (selectedBitmap != null) {
                        vm.uploadPhoto(session.getIdUser(), selectedBitmap, res -> {
                            if (loadingDialog != null) loadingDialog.dismiss();
                            DialogHelper.showFlashSuccess(this, getString(R.string.flash_profil_updated_title), getString(R.string.flash_profil_updated_message), this::finish);
                        });
                    } else {

                        if (loadingDialog != null) loadingDialog.dismiss();
                        DialogHelper.showFlashSuccess(this, getString(R.string.flash_profil_updated_title), getString(R.string.flash_profil_updated_message), this::finish);
                    }
                } else {
                    v.setEnabled(true);
                    if (loadingDialog != null) loadingDialog.dismiss();
                    DialogHelper.showError(this, getString(R.string.error_update_title), getString(R.string.error_update_message));
                }
            });
        });
    }

    private boolean hasUnsavedChanges() {
        String currentPseudo = etPseudo.getText().toString().trim();
        String currentDesc = etDesc.getText().toString().trim();
        String currentGender = (rgGender.getCheckedRadioButtonId() == R.id.rbFemme) ? "F" : "H";

        boolean pseudoChanged = !currentPseudo.equals(session.getPseudo());
        boolean descChanged = !currentDesc.equals(session.getTexte());
        boolean genderChanged = !currentGender.equals(session.getGender());
        boolean photoChanged = (selectedBitmap != null);

        return pseudoChanged || descChanged || genderChanged || photoChanged;
    }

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

    private void fetchCurrentPhotoFromServer() {
        try {
            URL url = new URL("http://www.nicolas-denis.net/lynkx/Scripts/LY-recup_photo.php");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);

            String auth = Base64.encodeToString((BuildConfig.API_KEY + ":" + BuildConfig.API_PASS).getBytes(), Base64.NO_WRAP);
            conn.setRequestProperty("Authorization", "Basic " + auth);
            conn.setRequestProperty("Content-Type", "application/json");

            JSONObject body = new JSONObject().put("id_user_9x9R", session.getIdUser());
            try (OutputStream os = conn.getOutputStream()) { os.write(body.toString().getBytes()); }

            if (conn.getResponseCode() == 200) {
                BufferedReader r = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String l; while ((l = r.readLine()) != null) sb.append(l);

                JSONObject res = new JSONObject(sb.toString());
                if (res.optInt("agree") == 0) {

                    String base64 = res.optString("photo").replaceAll("\\s+", "");
                    if (!base64.isEmpty()) {
                        byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
                        runOnUiThread(() -> {
                            imgPhoto.setPadding(0,0,0,0);
                            imgPhoto.setImageTintList(null);
                            imgPhoto.setScaleType(ImageView.ScaleType.CENTER_CROP);
                            Glide.with(this).asBitmap().load(bytes).circleCrop().into(imgPhoto);
                        });
                    }
                } else { runOnUiThread(this::setDefaultPhoto); }
            }
        } catch (Exception e) {
            Log.e("FETCH_PHOTO", "Erreur lors de la récupération initiale", e);
            runOnUiThread(this::setDefaultPhoto);
        }
    }

    private void setDefaultPhoto() {
        int p = (int) (15 * getResources().getDisplayMetrics().density);
        imgPhoto.setPadding(p, p, p, p);
        imgPhoto.setImageTintList(ColorStateList.valueOf(Color.parseColor("#E9E7E7")));
        imgPhoto.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imgPhoto.setImageResource(R.drawable.ic_user);
    }
}
