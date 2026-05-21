package com.lynkx.matchme.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;

import com.lynkx.matchme.BuildConfig;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Classe utilitaire d'infrastructure responsable du chargement asynchrone, de la résolution d'arborescence 
 * et de la mise en forme géométrique circulaire des avatars des utilisateurs.
 * <p>
 * Cette classe implémente un algorithme de partitionnement de fichiers (Sharding) pour optimiser les performances 
 * de lecture I/O côté serveur, intègre un en-tête d'authentification Basic Auth persistant et applique un masquage 
 * Porter-Duff bas niveau pour le rendu visuel sans dépendance externe.
 * </p>
 *
 * @author LYNKX Development Team
 */
public class PhotoLoader {

    /** Étiquette textuelle (Tag) standardisée exploitée pour la journalisation des opérations de chargement. */
    private static final String TAG      = "PhotoLoader";
    
    /** URL absolue pointant vers le conteneur racine des photographies stockées sur le serveur sécurisé Lynkx. */
    private static final String BASE_URL = "https://www.nicolas-denis.net/lynkx/Photos/";
    
    /** Chaîne d'en-tête technique chiffrée requise pour l'authentification réseau de type Authorization Basic. */
    private static final String BASIC_AUTH;

    // Bloc d'initialisation statique pour forger la clé d'authentification unique lors du chargement en mémoire de la classe
    static {
        BASIC_AUTH = "Basic " + Base64.encodeToString(
                (BuildConfig.API_KEY + ":" + BuildConfig.API_PASS).getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
    }

    /**
     * Amorce le chargement asynchrone et le rendu circulaire de l'avatar d'un utilisateur au sein d'un composant ImageView.
     * <p>
     * <b>Thread-Safety et Cycle de vie :</b> Valide défensivement la non-vacuité des paramètres, exécute la requête de téléchargement 
     * synchrone sur un thread de travail secondaire, puis ré-aiguille le flux finalisé sur le thread d'interface principal 
     * (UI Thread) via un Handler pour appliquer les modifications graphiques ou déclencher la routine de secours en cas d'échec.
     * </p>
     *
     * @param context   Le contexte Android de l'activité ou de l'application appelante.
     * @param userId    L'identifiant textuel de l'utilisateur dont on requiert la photo.
     * @param imageView Le composant récepteur ImageView devant accueillir le rendu graphique.
     * @param fallback  La routine exécutable (Runnable) de secours à appeler en cas d'erreur de parsing, d'ID invalide ou d'absence d'image.
     */
    public static void loadCircular(Context context, String userId,
                                    ImageView imageView, Runnable fallback) {

        // Contrôle d'intégrité défensif initial sur les références passées
        if (userId == null || userId.trim().isEmpty() || imageView == null) {
            if (fallback != null) new Handler(Looper.getMainLooper()).post(fallback);
            return;
        }

        int numericId;
        try {
            numericId = Integer.parseInt(userId.trim());
        } catch (NumberFormatException e) {
            Log.w(TAG, "loadCircular: non-numeric userId=" + userId + " → fallback");
            if (fallback != null) new Handler(Looper.getMainLooper()).post(fallback);
            return;
        }

        if (numericId <= 0) {
            Log.w(TAG, "loadCircular: invalid numericId=" + numericId + " → fallback");
            if (fallback != null) new Handler(Looper.getMainLooper()).post(fallback);
            return;
        }

        // Déportation du traitement lourd sur un Worker Thread indépendant
        new Thread(() -> {
            Bitmap bitmap = fetchBitmap(numericId);
            
            // Resynchronisation impérative sur la boucle d'événements principale d'Android (Main Looper)
            new Handler(Looper.getMainLooper()).post(() -> {
                if (bitmap != null) {
                    // Restitution de la configuration graphique nominale de la cellule image
                    imageView.setImageTintList(null);
                    imageView.setPadding(0, 0, 0, 0);
                    imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    imageView.setVisibility(View.VISIBLE);
                    
                    // Rendu du Bitmap circularisé via l'API graphique Canvas
                    imageView.setImageBitmap(toCircularBitmap(bitmap));
                } else {
                    // Invocation de la stratégie de secours si le décodage ou la récupération a échoué
                    if (fallback != null) fallback.run();
                }
            });
        }).start();
    }

    /**
     * Calcule le partitionnement arborescent de l'identifiant et effectue une requête HTTP GET synchrone pour acquérir le fichier image.
     * <p>
     * <b>Mécanisme de Directory Sharding :</b> Pour contourner la baisse de performances des systèmes de fichiers Linux lorsque 
     * le nombre de fichiers par dossier devient critique, l'identifiant est éclaté mathématiquement en un sous-chemin à 3 niveaux 
     * (ex: {@code 123456} devient {@code "001/234/56.jpg"}).
     * </p>
     *
     * @param numericId L'identifiant numérique entier de l'utilisateur cible.
     * @return L'instance {@link Bitmap} de l'image décodée en cas de succès réseau, ou {@code null} en cas d'erreur ou de code HTTP restrictif.
     */
    private static Bitmap fetchBitmap(int numericId) {
        // Algorithme de calcul du partitionnement d'arborescence (Sharding Index)
        int repPrincipal  = numericId / 100_000;
        int repSecondaire = (numericId / 100) % 1_000;
        int nomPhoto      = numericId % 100;

        // Formatage de la chaîne d'URL avec application de masques de zéros significatifs
        String photoUrl = String.format(
                "%s%03d/%03d/%02d.jpg",
                BASE_URL, repPrincipal, repSecondaire, nomPhoto);

        Log.d(TAG, "fetchBitmap → GET " + photoUrl);

        try {
            URL url = new URL(photoUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(6000);   // Seuil de coupure d'établissement de connexion (6 secondes)
            conn.setReadTimeout(10000);     // Seuil de coupure de lecture du flux binaire (10 secondes)
            conn.setRequestProperty("Authorization", BASIC_AUTH);

            int httpCode = conn.getResponseCode();
            Log.d(TAG, "fetchBitmap → HTTP " + httpCode + " for id=" + numericId);

            if (httpCode == HttpURLConnection.HTTP_OK) {
                // Ouverture du flux et décodage matériel en grille de pixels Bitmap
                try (InputStream is = conn.getInputStream()) {
                    Bitmap bmp = BitmapFactory.decodeStream(is);
                    if (bmp != null) {
                        Log.d(TAG, "fetchBitmap → OK " + bmp.getWidth() + "x" + bmp.getHeight() + " for id=" + numericId);
                    } else {
                        Log.w(TAG, "fetchBitmap → decodeStream returned null for id=" + numericId);
                    }
                    return bmp;
                }
            } else {
                Log.w(TAG, "fetchBitmap → no photo (HTTP " + httpCode + ") for id=" + numericId);
            }
        } catch (Exception e) {
            Log.e(TAG, "fetchBitmap → exception for id=" + numericId + ": " + e.getMessage());
        }
        return null;
    }

    /**
     * Transforme géométriquement un Bitmap rectangulaire en un Bitmap circulaire parfait à l'aide des primitives graphiques natives.
     * <p>
     * <b>Masquage Porter-Duff :</b> Calcule un rognage carré central (Center Crop) basé sur la plus petite dimension de la source, 
     * génère un disque vectoriel anti-aliasé sur un canvas vierge et fusionne les pixels de la texture originale 
     * via la règle d'intersection {@link PorterDuff.Mode#SRC_IN}.
     * </p>
     *
     * @param source L'instance {@link Bitmap} brute d'origine extraite du flux réseau.
     * @return Un nouveau {@link Bitmap} circulaire configuré au format ARGB_8888 (gestion de la couche alpha transparente).
     */
    private static Bitmap toCircularBitmap(Bitmap source) {
        // Isolation de la dimension minimale pour opérer un rognage central harmonieux
        int size = Math.min(source.getWidth(), source.getHeight());
        int xOff = (source.getWidth()  - size) / 2;
        int yOff = (source.getHeight() - size) / 2;

        Bitmap cropped = Bitmap.createBitmap(source, xOff, yOff, size, size);
        Bitmap output  = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);

        Canvas canvas = new Canvas(output);
        Paint  paint  = new Paint(Paint.ANTI_ALIAS_FLAG); // Activation de l'anti-aliasing pour lisser les bords de l'avatar

        // Dessin du disque de masquage initial (Destination)
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint);
        
        // Application de la règle de transfert d'intersection Porter-Duff
        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        
        // Dessin du fragment d'image carré (Source) au sein du disque d'intersection
        canvas.drawBitmap(cropped, 0, 0, paint);
        paint.setXfermode(null); // Réinitialisation du mode de transfert pour libérer le Paint

        return output;
    }
}