package com.lynkx.matchme.presentation.recherche;

/**
 * Modèle de données (POJO) de la couche Présentation représentant une entrée d'archive dans l'historique des recherches.
 * <p>
 * Cette classe encapsule les métadonnées structurelles d'une session de filtrage passée (identifiant, libellé, chronologie 
 * et volume de correspondances). Elle applique un principe de conception immuable pour sécuriser le liage des données 
 * et optimiser les performances d'affichage au sein des composants de listes (RecyclerView).
 * </p>
 *
 * @author LYNKX Development Team
 */
public class RechercheHistorique {

    /** Identifiant unique et immuable de la session de recherche enregistré en base de données. */
    private final int id;
    
    /** Libellé textuel ou étiquette descriptive qualifiant la session de recherche. */
    private final String titre;
    
    /** Repère chronologique formalisé représentant la date d'exécution ou de mise à jour de la recherche. */
    private final String date;
    
    /** Compteur numérique totalisant le nombre de profils (matchs) qualifiés capturés lors de cette session. */
    private final int nbMatchs;

    /**
     * Initialise l'entité d'historique de recherche avec l'ensemble de ses attributs obligatoires.
     *
     * @param id       L'identifiant public unique de la recherche.
     * @param titre    Le libellé ou titre thématique attribué à la session.
     * @param date     La date d'enregistrement formatée.
     * @param nbMatchs Le volume total de profils correspondants trouvés.
     */
    public RechercheHistorique(int id, String titre, String date, int nbMatchs) {
        this.id = id;
        this.titre = titre;
        this.date = date;
        this.nbMatchs = nbMatchs;
    }

    /**
     * Récupère l'identifiant public unique rattaché à la session de recherche.
     *
     * @return L'identifiant numérique entier (ID).
     */
    public int getId() { 
        return id; 
    }

    /**
     * Récupère le libellé textuel descriptif associé à cette recherche.
     *
     * @return Le titre de la recherche.
     */
    public String getTitre() { 
        return titre; 
    }

    /**
     * Récupère le repère chronologique d'enregistrement de la session.
     *
     * @return La date au format textuel.
     */
    public String getDate() { 
        return date; 
    }

    /**
     * Récupère le volume de profils correspondants identifiés lors de la recherche.
     *
     * @return Le nombre total de matchs calculés.
     */
    public int getNbMatchs() { 
        return nbMatchs; 
    }
}