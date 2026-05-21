package com.lynkx.matchme.domain.model;

/**
 * Modèle de données représentant un utilisateur bloqué.
 * <p>
 * Cette classe est utilisée pour structurer les informations affichées dans la liste des
 * contacts bloqués. Elle permet à l'utilisateur d'identifier visuellement qui il a banni
 * afin de pouvoir éventuellement procéder à un déblocage.
 * </p>
 * * @author LYNKX Development Team
 */
public class ContactBloque {

    /** Identifiant unique de l'utilisateur bloqué (id_user) */
    private String id;

    /** Nom d'affichage de l'utilisateur */
    private String pseudo;

    /** Chaîne Base64 ou URL représentant la photo de profil */
    private String photo;

    /**
     * Constructeur complet pour initialiser un contact bloqué.
     * @param id     L'identifiant technique (20 caractères).
     * @param pseudo Le pseudonyme de l'utilisateur.
     * @param photo  La photo associée (souvent récupérée via le script de profil).
     */
    public ContactBloque(String id, String pseudo, String photo) {
        this.id = id;
        this.pseudo = pseudo;
        this.photo = photo;
    }

    // --- Getters ---

    /** @return L'identifiant unique nécessaire pour les opérations de déblocage API. */
    public String getId() { return id; }

    /** @return Le pseudo à afficher dans la liste (RecyclerView). */
    public String getPseudo() { return pseudo; }

    /** @return La photo (Base64) à décoder pour l'affichage via Glide ou Bitmap. */
    public String getPhoto() { return photo; }
}