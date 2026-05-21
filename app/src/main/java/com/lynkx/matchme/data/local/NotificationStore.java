package com.lynkx.matchme.data.local;

import java.util.ArrayList;
import java.util.List;

/**
 * Gestionnaire centralisé pour le stockage et la diffusion des notifications locales de l'application Lynkx.
 * Cette classe centrale implémente le pattern <b>Singleton</b> pour garantir un état unique des compteurs,
 * ainsi que le pattern <b>Observer</b> (via des {@link Runnable} écouteurs) pour notifier dynamiquement
 * l'interface utilisateur lors de la réception ou de la réinitialisation des notifications.
 * <p>
 * Elle intègre également un système de contrôle de génération (versioning) pour éviter les incohérences
 * de données liées aux réponses asynchrones concurrentes (Race Conditions).
 * </p>
 *
 * @author LYNKX Development Team
 */
public class NotificationStore {

    /**
     * Structure de données interne représentant un élément de notification individuel.
     */
    public static class NotificationItem {
        /**
         * Le type de la notification (ex: {@code 2} pour un message, {@code 6} pour une demande d'ami).
         */
        public final int  type;

        /**
         * Le repère temporel (Timestamp en millisecondes) de la création de la notification.
         */
        public final long timestamp;

        /**
         * Initialise un nouvel élément de notification avec le type spécifié et capture l'heure système actuelle.
         *
         * @param type Le code d'identification du type de notification.
         */
        public NotificationItem(int type) {
            this.type      = type;
            this.timestamp = System.currentTimeMillis();
        }
    }

    private static NotificationStore instance;

    private int unreadMessages        = 0;
    private int unreadContactRequests = 0;

    /**
     * Liste des notifications actuellement actives et non lues.
     */
    private final List<NotificationItem> items     = new ArrayList<>();

    /**
     * Liste des écouteurs inscrits pour recevoir des rappels (callbacks) lors d'un changement d'état.
     */
    private final List<Runnable>         listeners = new ArrayList<>();

    /**
     * Compteur de génération pour les messages, utilisé pour valider la fraîcheur des requêtes asynchrones.
     */
    private int msgGeneration     = 0;

    /**
     * Compteur de génération pour les demandes de contact, utilisé pour invalider les anciens flux réseau.
     */
    private int contactGeneration = 0;

    /**
     * Constructeur privé restrictif pour empêcher l'instanciation directe (Pattern Singleton).
     */
    private NotificationStore() {}

    /**
     * Fournit l'accès à l'instance unique et thread-safe du magasin de notifications.
     *
     * @return L'instance unique de {@link NotificationStore}.
     */
    public static synchronized NotificationStore getInstance() {
        if (instance == null) instance = new NotificationStore();
        return instance;
    }

    /**
     * @return L'indice de génération actuel pour le flux de messages.
     */
    public synchronized int getMsgGeneration()     { return msgGeneration; }

    /**
     * @return L'indice de génération actuel pour le flux de demandes de contact.
     */
    public synchronized int getContactGeneration() { return contactGeneration; }

    /**
     * Incrémente directement le compteur de notifications non lues selon le type spécifié
     * et propage l'événement aux écouteurs enregistrés.
     *
     * @param type Le type de notification à ajouter ({@code 2} ou {@code 6}).
     */
    public synchronized void addUnread(int type) {
        if (type == 2) {
            unreadMessages++;
            items.add(new NotificationItem(type));
            notifyListeners();
        } else if (type == 6) {
            unreadContactRequests++;
            items.add(new NotificationItem(type));
            notifyListeners();
        }
    }

    /**
     * Tente d'ajouter une notification non lue uniquement si les jetons de génération réseau
     * correspondent aux générations locales actuelles. Permet d'ignorer les réponses obsolètes.
     *
     * @param type       Le type de notification.
     * @param msgGen     La génération de message attendue.
     * @param contactGen La génération de contact attendue.
     */
    public synchronized void addUnreadIfValid(int type, int msgGen, int contactGen) {
        if (type == 2 && msgGeneration != msgGen) return;
        if (type == 6 && contactGeneration != contactGen) return;
        addUnread(type);
    }

    /**
     * @return Le nombre total de messages non lus en attente.
     */
    public synchronized int getUnreadMessages()        { return unreadMessages; }

    /**
     * @return Le nombre total de demandes de contact non lues en attente.
     */
    public synchronized int getUnreadContactRequests() { return unreadContactRequests; }

    /**
     * Récupère une copie isolée de la liste des éléments de notification.
     *
     * @return Une nouvelle {@link List} contenant les {@link NotificationItem}.
     */
    public synchronized List<NotificationItem> getItems() {
        return new ArrayList<>(items);
    }

    /**
     * Réinitialise le compteur des messages non lus, nettoie la liste interne
     * et incrémente l'indice de génération pour invalider les processus réseau en cours.
     */
    public synchronized void clearMessages() {
        unreadMessages = 0;
        items.removeIf(item -> item.type == 2);
        msgGeneration++;
        notifyListeners();
    }

    /**
     * Réinitialise le compteur des demandes de contact non lues, nettoie la liste interne
     * et incrémente sa génération pour rejeter les anciennes requêtes asynchrones.
     */
    public synchronized void clearContactRequests() {
        unreadContactRequests = 0;
        items.removeIf(item -> item.type == 6);
        contactGeneration++;
        notifyListeners();
    }

    /**
     * Efface l'intégralité des compteurs et des listes de notifications locales,
     * puis force une mise à jour globale de la génération.
     */
    public synchronized void clearAll() {
        unreadMessages        = 0;
        unreadContactRequests = 0;
        items.clear();
        msgGeneration++;
        contactGeneration++;
        notifyListeners();
    }

    /**
     * Enregistre un nouvel écouteur (callback) pour suivre les mutations de l'état des notifications.
     * Évite les doublons d'inscription.
     *
     * @param r Le bloc de code {@link Runnable} à exécuter à chaque mise à jour.
     */
    public synchronized void addListener(Runnable r) {
        if (!listeners.contains(r)) listeners.add(r);
    }

    /**
     * Supprime un écouteur préalablement enregistré.
     *
     * @param r L'écouteur {@link Runnable} à désinscrire.
     */
    public synchronized void removeListener(Runnable r) {
        listeners.remove(r);
    }

    /**
     * Déclenche séquentiellement l'exécution de tous les écouteurs actifs
     * pour propager les changements d'état à la vue (UI).
     */
    private void notifyListeners() {
        for (Runnable r : new ArrayList<>(listeners)) r.run();
    }
}