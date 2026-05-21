package com.lynkx.matchme.presentation.message.conversation;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.lynkx.matchme.domain.repository.ContactRepository;

/**
 * Fabrique de composants (Factory) de la couche Présentation chargée d'orchestrer l'instanciation du {@link ConversationViewModel}.
 * <p>
 * Cette classe implémente le patron de conception Factory issu de l'API Android Architecture Components. 
 * Elle résout les dépendances requises par le constructeur du ViewModel en y injectant le référentiel d'interactions 
 * sociales, garantissant le découplage des composants et le respect des règles d'inversion des dépendances.
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.lifecycle.ViewModelProvider.Factory
 */
public class ConversationViewModelFactory implements ViewModelProvider.Factory {

    /** Contrat d'abstraction du référentiel requis untuk initialiser la logique du ViewModel de discussion. */
    private final ContactRepository repository;

    /**
     * Initialise la fabrique en lui injectant l'implémentation de la couche d'accès aux interactions de contacts.
     *
     * @param repository L'abstraction {@link ContactRepository} issue de la couche domaine.
     */
    public ConversationViewModelFactory(ContactRepository repository) {
        this.repository = repository;
    }

    /**
     * Génère et retourne une instance configurée du ViewModel demandé en y injectant son arbre de dépendances.
     * <p>
     * <b>Mécanisme d'injection :</b> La méthode surcharge le contrat {@code create} du framework pour transmettre 
     * le référentiel de données ({@link ContactRepository}) directement au constructeur du {@link ConversationViewModel}.
     * </p>
     *
     * @param modelClass La classe de type {@link ViewModel} dont une instance est requise par le fournisseur (Provider).
     * @param <T>        Le type générique s'étendant de la classe mère {@link ViewModel}.
     * @return Une nouvelle instance typée du ViewModel configuré avec ses Use Cases ou dépôts métiers.
     */
    @NonNull
    @Override
    @SuppressWarnings("unchecked")
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        // Transtypage générique sécurisé pour l'instanciation du ViewModel rattaché au Chat Room
        return (T) new ConversationViewModel(repository);
    }
}