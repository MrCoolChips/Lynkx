package com.lynkx.matchme.presentation.adapter;

import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.lynkx.matchme.BuildConfig;
import com.lynkx.matchme.R;
import com.lynkx.matchme.domain.model.ContactBloque;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Adapter gérant l'affichage de la liste des contacts bloqués.
 * <p>
 * Cette classe assure la liaison entre la liste de modèles {@link ContactBloque}
 * et les composants graphiques du RecyclerView. Elle intègre un mécanisme
 * autonome de récupération d'images de profil via des requêtes HTTP asynchrones.
 * </p>
 * <p>
 * <b>Note :</b> Le bouton de déblocage est masqué faute de support côté API.
 * Il sera réactivé dès qu'un endpoint dédié sera exposé par le serveur LYNKX.
 * </p>
 */
public class ContactBloqueAdapter extends RecyclerView.Adapter<ContactBloqueAdapter.ViewHolder> {

    /** Liste contenant les instances de profils restreints au format {@link ContactBloque}. */
    private final List<ContactBloque> contacts;

    /** Identifiant de sécurité système pour l'en-tête d'authentification réseau Basic. */
    private final String BASIC_USER = BuildConfig.API_KEY;
    private final String BASIC_PASS = BuildConfig.API_PASS;

    /**
     * Initialise l'adaptateur avec la collection de contacts bloqués.
     *
     * @param contacts La liste de départ contenant les profils bloqués à cartographier.
     */
    public ContactBloqueAdapter(List<ContactBloque> contacts) {
        this.contacts = contacts;
    }

    /**
     * Instancie le ViewHolder en gonflant le layout XML représentant la ligne d'un contact bloqué.
     *
     * @param parent   Le conteneur ViewGroup parent.
     * @param viewType Le type de vue de l'élément.
     * @return Une nouvelle instance de {@link ViewHolder} ancrée sur sa vue racine.
     */
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_contact_bloque, parent, false);
        return new ViewHolder(v);
    }

    /**
     * Assigne les données de l'entité aux widgets d'affichage et amorce le cycle de chargement d'image.
     * <p>
     * Le bouton de déblocage est masqué car l'API LYNKX ne dispose pas encore
     * d'endpoint permettant de lever un blocage côté serveur.
     * </p>
     *
     * @param holder   Le conteneur de vue de la cellule à mettre à jour.
     * @param position L'index de position de l'élément courant.
     */
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ContactBloque contact = contacts.get(position);
        holder.tvPseudo.setText(contact.getPseudo());

        // 1. Réinitialisation systématique (évite les bugs visuels dus au recyclage des vues)
        setDefaultPhoto(holder.ivAvatar);

        // 2. Déclenchement du chargement réseau de la photo de profil
        loadProfilePhoto(contact.getId(), holder.ivAvatar);
        
    }

    /**
     * Retourne le volume d'éléments métiers présents dans le jeu de données.
     *
     * @return Le nombre total d'utilisateurs bloqués.
     */
    @Override
    public int getItemCount() { return contacts.size(); }

    /**
     * Récupère la photo de profil depuis le serveur de manière asynchrone.
     * <p>
     * <b>Logique technique :</b>
     * <ul>
     * <li>Instancie un nouveau Thread pour ne pas bloquer l'UI Thread pendant l'appel réseau.</li>
     * <li>Envoie une requête POST avec authentification Basic et un body JSON.</li>
     * <li>Décode la chaîne Base64 reçue en {@link Bitmap}.</li>
     * <li>Met à jour l'ImageView sur le Thread principal via {@code post()}.</li>
     * </ul>
     * </p>
     *
     * @param userId    L'identifiant de l'utilisateur cible.
     * @param imageView Le composant ImageView à mettre à jour.
     */
    private void loadProfilePhoto(String userId, ImageView imageView) {
        new Thread(() -> {
            try {
                // Configuration de la connexion HTTP
                URL url = new URL("https://www.nicolas-denis.net/lynkx/Scripts/LY-recup_photo.php");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);

                // Construction du header Authorization (Basic Auth)
                String auth = Base64.encodeToString(
                        (BASIC_USER + ":" + BASIC_PASS).getBytes(StandardCharsets.UTF_8),
                        Base64.NO_WRAP);
                conn.setRequestProperty("Authorization", "Basic " + auth);
                conn.setRequestProperty("Content-Type", "application/json");

                // Préparation du paramètre JSON (id_user_9x9R)
                JSONObject jsonParam = new JSONObject();
                jsonParam.put("id_user_9x9R", userId);

                // Envoi des données
                OutputStream os = conn.getOutputStream();
                os.write(jsonParam.toString().getBytes(StandardCharsets.UTF_8));
                os.close();

                // Analyse de la réponse du serveur
                if (conn.getResponseCode() == HttpURLConnection.HTTP_OK) {
                    BufferedReader br = new BufferedReader(
                            new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                    br.close();

                    JSONObject res = new JSONObject(sb.toString());
                    // Le serveur renvoie agree=0 pour valider la réussite
                    if (res.has("agree") && res.getInt("agree") == 0) {
                        String imgBase64 = res.optString("photo", "");
                        if (!imgBase64.isEmpty()) {
                            // Décodage de la String Base64 en tableau d'octets puis en Bitmap
                            byte[] decoded = Base64.decode(imgBase64, Base64.DEFAULT);
                            Bitmap bitmap = BitmapFactory.decodeByteArray(decoded, 0, decoded.length);

                            // Retour sur l'UI Thread pour modifier les composants graphiques
                            imageView.post(() -> {
                                imageView.setPadding(0, 0, 0, 0);
                                imageView.setImageTintList(null);
                                imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                                // Utilisation de Glide pour la transformation circulaire finale
                                Glide.with(imageView.getContext())
                                        .load(bitmap)
                                        .circleCrop()
                                        .into(imageView);
                            });
                        }
                    }
                }
            } catch (Exception e) {
                // Journalisation en cas d'erreur de flux ou de réseau
                e.printStackTrace();
            }
        }).start();
    }

    /**
     * Configure les propriétés visuelles par défaut pour l'avatar (état vide/chargement).
     *
     * @param imageView L'image à configurer.
     */
    private void setDefaultPhoto(ImageView imageView) {
        imageView.setPadding(15, 15, 15, 15);
        imageView.setImageTintList(ColorStateList.valueOf(Color.parseColor("#E9E7E7")));
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imageView.setImageResource(R.drawable.ic_user);
    }

    /**
     * ViewHolder : Conteneur des vues pour optimiser le défilement et éviter
     * les appels répétitifs à findViewById.
     */
    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvPseudo;
        ImageButton btnDebloquer;
        ImageView ivAvatar;

        /**
         * Associe les variables aux widgets correspondants décrits dans le layout XML.
         *
         * @param itemView La vue racine de la cellule de liste.
         */
        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvPseudo = itemView.findViewById(R.id.tvPseudoBloque);
            ivAvatar = itemView.findViewById(R.id.img_contact_profile);
        }
    }
}