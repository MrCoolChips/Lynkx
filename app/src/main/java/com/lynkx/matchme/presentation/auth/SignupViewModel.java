package com.lynkx.matchme.presentation.auth;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.lynkx.matchme.domain.model.AuthResult;
import com.lynkx.matchme.domain.usecase.auth.RegisterUseCase;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Composant de la couche Présentation orchestrant les états logiques et les flux de données de l'écran d'inscription.
 * <p>
 * Ce ViewModel encapsule les variables observables (LiveData) requises pour notifier l'interface graphique 
 * des changements d'état de chargement et des résultats de traitement, tout en isolant l'exécution des requêtes 
 * réseau sur un thread de travail asynchrone (Worker Thread).
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.lifecycle.ViewModel
 */
public class SignupViewModel extends ViewModel {

    /** Cas d'utilisation métier (Use Case) gérant la logique d'enregistrement des comptes. */
    private final RegisterUseCase registerUseCase;
    
    /** Service d'exécution à thread unique (Pool) découplant les requêtes bloquantes du thread principal (UI Thread). */
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    /** Structure LiveData mutable notifiant la vue de l'activation ou de la désactivation du marqueur de chargement. */
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    
    /** Structure LiveData mutable propageant le résultat sémantisé de l'inscription (Succès ou Échec). */
    private final MutableLiveData<AuthResult> result = new MutableLiveData<>();

    /** Variable cache conservant localement la dernière adresse de courrier électronique soumise. */
    private String lastEmail = "";

    /**
     * Initialise le ViewModel en y injectant le cas d'utilisation métier requis par l'architecture propre.
     *
     * @param registerUseCase Le cas d'utilisation {@link RegisterUseCase} du domaine.
     */
    public SignupViewModel(RegisterUseCase registerUseCase) {
        this.registerUseCase = registerUseCase;
    }

    /**
     * Fournit un canal observable immuable sur l'état d'avancement de la tâche asynchrone (Chargement).
     *
     * @return Une instance immuable de {@link LiveData} encapsulant le booléen de contrôle.
     */
    public LiveData<Boolean> getLoading() { return loading; }

    /**
     * Fournit un canal observable immuable sur le diagnostic final de la soumission du formulaire (Résultat).
     *
     * @return Une instance immuable de {@link LiveData} encapsulant l'entité {@link AuthResult}.
     */
    public LiveData<AuthResult> getResult() { return result; }

    /**
     * Met à jour le cache de sauvegarde de l'adresse de courrier électronique.
     *
     * @param email La chaîne de caractères représentant l'e-mail saisi.
     */
    public void setLastEmail(String email) { this.lastEmail = email; }

    /**
     * Récupère la dernière adresse e-mail mise en cache pour pré-remplir la session en cas de succès.
     *
     * @return La chaîne contenant l'adresse électronique sauvegardée.
     */
    public String getLastEmail() { return lastEmail; }

    /**
     * Déclenche l'exécution asynchrone du scénario métier de création de compte.
     * <p>
     * <b>Mécanisme de Threading :</b> Cette méthode bascule instantanément l'état de chargement à {@code true} 
     * sur le thread principal, puis soumet une tâche de traitement au service d'exécution. Le cas d'utilisation 
     * est exécuté de manière synchrone en arrière-plan, puis les résultats et les indicateurs graphiques 
     * sont notifiés en toute sécurité à l'interface via l'invocation de {@code postValue()}.
     * </p>
     *
     * @param email    L'adresse de courrier électronique validée de l'utilisateur.
     * @param pass     Le mot de passe associé au compte.
     * @param birthday La date de naissance au format jj/mm/aaaa.
     * @param langue   Le code ISO de la langue de l'application sur 2 caractères.
     * @param pseudo   Le pseudonyme d'affichage public revendiqué.
     */
    public void register(String email, String pass, String birthday, String langue, String pseudo) {
        loading.postValue(true);
        executor.execute(() -> {
            // Exécution du Use Case sur le thread de travail secondaire (Background Thread)
            AuthResult r = registerUseCase.execute(email, pass, birthday, langue, pseudo);
            
            // Propagation asynchrone et sécurisée des structures vers le thread UI
            result.postValue(r);
            loading.postValue(false);
        });
    }

    /**
     * Cycle de vie terminal du ViewModel : invoqué automatiquement par le framework Android lorsque l'activité 
     * abonnée est définitivement détruite.
     * <p>
     * <b>Gestion des ressources :</b> Force l'arrêt immédiat et l'extinction ordonnée (Shutdown) du service 
     * d'exécution afin d'interrompre les processus d'arrière-plan résiduels et de prévenir toute fuite de mémoire.
     * </p>
     */
    @Override
    protected void onCleared() {
        super.onCleared();
        executor.shutdown(); // Libération des Threads système
    }
}