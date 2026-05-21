package com.lynkx.matchme.util;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.widget.ProgressBar;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.lynkx.matchme.R;

/**
 * Classe utilitaire centralisant la création et l'affichage des boîtes de dialogue.
 * <p>
 * <b>Avantages de cette centralisation :</b>
 * <ul>
 * <li><b>Cohérence visuelle :</b> Toutes les pop-ups utilisent le style {@code ModernDialog}.</li>
 * <li><b>Maintenance simplifiée :</b> Un changement de couleur ou de rayon d'angle s'applique à toute l'app.</li>
 * <li><b>Simplicité :</b> Permet d'afficher des alertes complexes (chargement, flash) en une seule ligne de code.</li>
 * </ul>
 * </p>
 */
public class DialogHelper {
    /** Style Material thémé pour garantir le fond blanc et les coins arrondis */
    private static final int DIALOG_STYLE = R.style.ModernDialog;

    /**
     * Affiche une boîte de dialogue de succès bloquante.
     * @param onConfirm Action à exécuter après le clic sur "D'accord".
     */
    public static void showSuccess(Context context, String title, String message, Runnable onConfirm) {
        new MaterialAlertDialogBuilder(context, DIALOG_STYLE)
                .setTitle(title)
                .setMessage(message)
                .setCancelable(false)
                .setPositiveButton(context.getString(R.string.btn_ok), (dialog, which) -> {
                    if (onConfirm != null) onConfirm.run();
                })
                .show();
    }

    /**
     * Affiche une boîte de dialogue d'erreur standard.
     */
    public static void showError(Context context, String title, String message) {
        new MaterialAlertDialogBuilder(context, DIALOG_STYLE)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(context.getString(R.string.btn_close), null)
                .show();
    }

    /**
     * Affiche une demande de confirmation avec deux options (Annuler/Confirmer).
     * @param onConfirm Action exécutée uniquement si l'utilisateur valide.
     */
    public static void showConfirmation(Context context, String title, String message, Runnable onConfirm) {
        new MaterialAlertDialogBuilder(context, DIALOG_STYLE)
                .setTitle(title)
                .setMessage(message)
                .setNegativeButton(context.getString(R.string.btn_cancel), null)
                .setPositiveButton(context.getString(R.string.btn_confirm), (dialog, which) -> {
                    if (onConfirm != null) onConfirm.run();
                })
                .show();
    }

    /**
     * Affiche un indicateur de progression circulaire non-annulable.
     * @return L'instance de l'AlertDialog pour pouvoir la fermer via {@code .dismiss()} après l'action réseau.
     */
    public static AlertDialog showLoading(Context context, String message) {
        ProgressBar progressBar = new ProgressBar(context);
        progressBar.setPadding(0, 64, 0, 64);

        AlertDialog dialog = new MaterialAlertDialogBuilder(context, DIALOG_STYLE)
                .setTitle(context.getString(R.string.dialog_loading_title))
                .setMessage(message)
                .setView(progressBar)
                .setCancelable(false)
                .create();
        dialog.show();
        return dialog;
    }

    /**
     * Affiche un pop-up temporaire ("Flash") qui disparaît automatiquement.
     * <p>Idéal pour confirmer une action rapide (envoi de demande, mise à jour réussie) sans forcer un clic.</p>
     * @param onComplete Action exécutée après la disparition de la pop-up (ex: {@code finish()}).
     */
    public static void showFlashSuccess(Context context, String title, String message, Runnable onComplete) {
        AlertDialog dialog = new MaterialAlertDialogBuilder(context, DIALOG_STYLE)
                .setTitle(title)
                .setMessage(message)
                .setCancelable(false)
                .create();

        dialog.show();
        // Fermeture automatique après 1600ms
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            try {
                if (dialog.isShowing()) {
                    dialog.dismiss();
                    if (onComplete != null) onComplete.run();
                }
            } catch (Exception e) {
                // Sécurité : si l'activité est fermée avant le délai, on exécute quand même le callback
                if (onComplete != null) onComplete.run();
            }
        }, 1600);
    }
}
