package com.lynkx.matchme.presentation.contact.liste;

import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;

import com.lynkx.matchme.R;
import com.lynkx.matchme.data.local.NotificationStore;
import com.lynkx.matchme.data.local.SessionManager;
import com.lynkx.matchme.domain.model.DemandeContact;
import com.lynkx.matchme.domain.model.Utilisateur;
import com.lynkx.matchme.domain.repository.ContactRepository;
import com.lynkx.matchme.presentation.adapter.ContactRequestAdapter;
import com.lynkx.matchme.presentation.contact.demandes.DemandesViewModel;
import com.lynkx.matchme.presentation.contact.demandes.DemandesViewModelFactory;
import com.lynkx.matchme.presentation.message.conversation.ConversationViewModel;
import com.lynkx.matchme.presentation.message.conversation.ConversationViewModelFactory;

import java.util.List;

public class ContactRequestsActivity extends AppCompatActivity {

}
