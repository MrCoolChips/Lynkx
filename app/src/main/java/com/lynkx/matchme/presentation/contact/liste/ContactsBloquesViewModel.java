package com.lynkx.matchme.presentation.contact.liste;

import android.app.Application;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;
import com.lynkx.matchme.data.local.BlockedContactsManager;
import com.lynkx.matchme.domain.model.ContactBloque;
import java.util.List;

/**
 * ViewModel responsable de la gestion des contacts bloqués.
 * <p>
 * Cette classe assure la séparation entre l'interface utilisateur et la couche
 * de stockage local ({@link BlockedContactsManager}).
 * </p>
 * <p>
 * <b>Stratégie de données :</b> En l'absence de script API dédié à la récupération
 * des contacts bloqués et d'action de déblocage documentée, la liste est lue
 * exclusivement depuis le stockage local {@link BlockedContactsManager}.
 * </p>
 *
 * @author LYNKX Development Team
 */
public class ContactsBloquesViewModel extends AndroidViewModel {

    /** Gestionnaire de persistance locale de la liste noire */
    private final BlockedContactsManager blockedContactsManager;

    /** Flux de données observable contenant la liste des contacts bloqués */
    public MutableLiveData<List<ContactBloque>> blockedList = new MutableLiveData<>();

    /**
     * @param application Contexte de l'application requis par AndroidViewModel.
     */
    public ContactsBloquesViewModel(@NonNull Application application) {
        super(application);
        blockedContactsManager = new BlockedContactsManager(application);
    }

    /**
     * Charge la liste des contacts bloqués depuis le stockage local.
     * <p>
     * Cette méthode lit directement {@link BlockedContactsManager} sans appel réseau,
     * la liste étant maintenue à jour localement à chaque opération de blocage.
     * </p>
     *
     * @param myId Identifiant de l'utilisateur courant.
     */
    public void fetchBlockedContacts(String myId) {
        if (myId == null) {
            Log.e("LYNKX_ERROR", "fetchBlockedContacts: myId est NULL");
            return;
        }

        // Lecture synchrone depuis le stockage local — aucun appel réseau requis
        List<ContactBloque> list = blockedContactsManager.getBlockedContacts(myId);
        Log.e("LYNKX_DEBUG", "Contacts bloqués chargés depuis le stockage local : " + list.size());
        blockedList.setValue(list);
    }
}