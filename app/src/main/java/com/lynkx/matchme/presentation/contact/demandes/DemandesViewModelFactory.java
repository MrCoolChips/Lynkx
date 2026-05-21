package com.lynkx.matchme.presentation.contact.demandes;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.lynkx.matchme.domain.repository.ContactRepository;

/**
 * Fabrique polymorphe (Factory) de la couche Présentation chargée d'orchestrer l'instanciation des différents ViewModels de gestion des invitations.
 * <p>
 * Cette classe centralise l'injection de la dépendance {@link ContactRepository}. Grâce à l'évaluation dynamique des classes complexes, 
 * elle est capable de configurer et de retourner de manière ciblée soit une instance de {@link DemandesReçuesViewModel}, 
 * soit une instance de {@link DemandesEnvoyeesViewModel}.
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.lifecycle.ViewModelProvider.Factory
 */
public class DemandesViewModelFactory implements ViewModelProvider.Factory {

    /** Contrat d'abstraction du référentiel requis pour initialiser les processus logiques des ViewModels. */
    private final ContactRepository repository;

    /**
     * Initialise la fabrique mutualisée en lui injectant la couche d'accès aux interactions sociales.
     *
     * @param repository L'abstraction {@link ContactRepository} issue de la couche domaine.
     */
    public DemandesViewModelFactory(ContactRepository repository) {
        this.repository = repository;
    }

    /**
     * Évalue la signature de la classe requise et génère l'instance du ViewModel correspondante enrichie de ses dépendances.
     * <p>
     * <b>Mécanisme de routage polymorphe :</b> La méthode utilise le prédicat de réflexion {@code isAssignableFrom()} 
     * pour aiguiller le flux d'instanciation. Si la signature ne correspond à aucun modèle pris en charge par l'écosystème 
     * des invitations Lynkx, une exception de sécurité est immédiatement levée.
     * </p>
     *
     * @param modelClass La classe générique de type {@link ViewModel} demandée par le cycle de vie du composant graphique.
     * @param <T>        Le type générique découlant de la classe de base {@link ViewModel}.
     * @return Une instance configurée et typée du ViewModel attendu.
     * @throws IllegalArgumentException Si la classe du jeton transmis n'est pas prise en charge par cette fabrique.
     */
    @NonNull
    @Override
    @SuppressWarnings("unchecked")
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        // Routage conditionnel vers le ViewModel dédié à la gestion des invitations entrantes
        if (modelClass.isAssignableFrom(DemandesReçuesViewModel.class)) {
            return (T) new DemandesReçuesViewModel(repository);
        } 
        // Routage conditionnel vers le ViewModel dédié au suivi des invitations sortantes
        else if (modelClass.isAssignableFrom(DemandesEnvoyeesViewModel.class)) {
            return (T) new DemandesEnvoyeesViewModel(repository);
        }
        // Interception de sécurité face aux demandes d'instanciations incohérentes
        throw new IllegalArgumentException("Unknown ViewModel class: " + modelClass.getName());
    }
}