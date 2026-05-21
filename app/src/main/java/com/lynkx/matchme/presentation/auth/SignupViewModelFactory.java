package com.lynkx.matchme.presentation.auth;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.lynkx.matchme.data.repository.AuthRepositoryImpl;
import com.lynkx.matchme.domain.usecase.auth.RegisterUseCase;

/**
 * Fabrique de composants (Factory) de la couche Présentation chargée d'orchestrer l'instanciation du {@link SignupViewModel}.
 * <p>
 * Cette classe implémente le patron de conception Factory de l'API Android Architecture Components. Elle résout les 
 * dépendances requises par le constructeur du ViewModel en instanciant le référentiel de données et le cas d'utilisation 
 * métier associé, tout en protégeant l'application contre les fuites de mémoire liées aux contextes graphiques.
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.lifecycle.ViewModelProvider.Factory
 */
public class SignupViewModelFactory implements ViewModelProvider.Factory {

    /** Contexte global persistant rattaché au cycle de vie global de l'application (Application Context). */
    private final Context appContext;

    /**
     * Initialise la fabrique en capturant et en sécurisant le contexte applicatif injecté.
     *
     * @param appContext Le contexte Android initial (Activity ou Context) à désaliéner pour prévenir les fuites de mémoire.
     */
    public SignupViewModelFactory(Context appContext) {
        // Sécurisation du contexte pour s'ancrer exclusivement sur le cycle de vie de l'application globale
        this.appContext = appContext.getApplicationContext();
    }

    /**
     * Génère et retourne une instance configurée du ViewModel demandé en y injectant son arbre de dépendances.
     * <p>
     * <b>Mécanisme d'injection :</b> La méthode instancie l'implémentation concrète de la couche de données 
     * ({@link AuthRepositoryImpl}), l'encapsule au sein du cas d'utilisation métier ({@link RegisterUseCase}) 
     * et transmet cette structure logique au constructeur maître du {@link SignupViewModel}.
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
        // Initialisation de la pile de dépendances selon les principes de la Clean Architecture
        AuthRepositoryImpl repo = new AuthRepositoryImpl();
        RegisterUseCase useCase = new RegisterUseCase(repo);
        
        // Transtypage générique sécurisé par l'annotation de suppression des avertissements du compilateur
        return (T) new SignupViewModel(useCase);
    }
}