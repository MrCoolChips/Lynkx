package com.lynkx.matchme;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.lynkx.matchme.data.local.SessionManager;
import com.lynkx.matchme.presentation.auth.LoginActivity;
import com.lynkx.matchme.presentation.auth.SignupActivity;

/**
 * Activité principale servant de point d'entrée nominal et d'écran d'accueil à l'application.
 * <p>
 * Cette classe orchestre la restauration immédiate des configurations thématiques de l'utilisateur
 * (mode clair ou mode sombre) avant l'injection de la vue, adapte dynamiquement les composants de marque 
 * pour garantir un contraste optimal et gère le routage vers les passerelles d'authentification.
 * </p>
 *
 * @author LYNKX Development Team
 * @see androidx.appcompat.app.AppCompatActivity
 */
public class MainActivity extends AppCompatActivity {

    /**
     * Cycle de vie initial : configure le thème persistant, gonfle l'interface graphique, 
     * adapte les contraintes visuelles et initialise les écouteurs d'intentions de navigation.
     *
     * @param savedInstanceState Bundle de sauvegarde contenant les données de restauration de l'activité.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 1. Restauration anticipée du thème pour interdire le clignotement d'interface (Anti-Flicker Pattern)
        int savedMode = new SessionManager(this).prefs
                .getInt("night_mode", AppCompatDelegate.MODE_NIGHT_NO);
        AppCompatDelegate.setDefaultNightMode(savedMode);

        // Injection du layout de l'écran d'accueil général
        setContentView(R.layout.activity_main);

        // Résolution des liaisons de composants graphiques
        Button btnCreate  = findViewById(R.id.btn_create_account);
        Button btnLogin   = findViewById(R.id.btn_login);
        ImageView imgName = findViewById(R.id.app_name);
        TextView  txtName = findViewById(R.id.app_name_text);

        // 2. Alignement des contraintes d'affichage selon le contraste du thème actif
        boolean isDark = (savedMode == AppCompatDelegate.MODE_NIGHT_YES);
        imgName.setVisibility(isDark ? View.GONE    : View.VISIBLE);
        txtName.setVisibility(isDark ? View.VISIBLE : View.GONE);

        // 3. Configuration des écouteurs de clics pour le routage explicite
        btnCreate.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, SignupActivity.class);
            startActivity(intent);
        });

        btnLogin.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, LoginActivity.class);
            startActivity(intent);
        });
    }
}