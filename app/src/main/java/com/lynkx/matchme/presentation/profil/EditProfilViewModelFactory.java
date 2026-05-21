package com.lynkx.matchme.presentation.profil;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.lynkx.matchme.data.repository.ProfilRepositoryImpl;
import com.lynkx.matchme.domain.usecase.profil.UpdateProfilUseCase;

/**
 * Fabrique de composants (Factory) de la couche Présentation chargée d'orchestrer l'instanciation du {@link EditProfilViewModel}.
 * <p>
 * Cette classe implémente le patron de conception Factory de l'API Android Architecture Components. 
 * Elle résout l'arbre de dépendances requis par le constructeur du ViewModel en instanciant le référentiel 
 * de données concret ve le cas d'utilisation métier associé, garantissant le respect du principe d'inversion des dépendances.
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.lifecycle.ViewModelProvider.Factory
 */
public class EditProfilViewModelFactory implements ViewModelProvider.Factory {

    /**
     * Génère et retourne une instance configurée du ViewModel demandé en y injectant son arbre de dépendances.
     * <p>
     * <b>Mécanisme d'injection (Clean Architecture Assembly) :</b> La méthode instancie l'implémentation concrète 
     * de la couche de données ({@link ProfilRepositoryImpl}), l'encapsule au sein du cas d'utilisation métier 
     * du domaine ({@link UpdateProfilUseCase}) et transmet cette structure logique au constructeur maître du {@link EditProfilViewModel}.
     * </p>
     *
     * @param modelClass La classe de type {@link ViewModel} dont une instance est requise par le fournisseur (Provider).
     * @param <T>        Le type générique s'étendant de la classe mère {@link ViewModel}.
     * @return Une nouvelle instance typée du ViewModel configuré avec ses Use Cases métiers.
     */
    @NonNull
    @Override
    @SuppressWarnings("unchecked")
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        // Initialisation de la pile de dépendances selon les couches de l'architecture propre
        ProfilRepositoryImpl repo = new ProfilRepositoryImpl();
        UpdateProfilUseCase useCase = new UpdateProfilUseCase(repo);
        
        // Transtypage générique sécurisé par l'annotation de suppression des avertissements du compilateur
        return (T) new EditProfilViewModel(useCase);
    }
}