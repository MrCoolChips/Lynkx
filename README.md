# Lynkx — Application Android de mise en relation

Lynkx est une application Android de matching social permettant aux utilisateurs de trouver des profils compatibles via un questionnaire visuel, de gérer leurs contacts et d'échanger des messages.

---

## Prérequis

| Outil | Version minimale |
|---|---|
| Android Studio | Hedgehog (2023.1.1) ou supérieur |
| JDK | 11 |
| Android SDK | API 31 (Android 12) |
| Gradle | 8.x (géré automatiquement) |

---

## Installation

### 1. Cloner le dépôt

```bash
git clone <url-du-depot>
cd Lynkx
```

### 2. Configurer les identifiants API

Les clés d'accès à l'API backend ne sont **jamais** versionnées. Il faut les renseigner manuellement dans le fichier `local.properties` à la racine du projet.

```properties
sdk.dir=C\:\\Users\\<votre-nom>\\AppData\\Local\\Android\\Sdk
API_KEY=36sah3KC3C
API_PASS=v2RRh225Pc
```

> Ce fichier est exclu du contrôle de version (`.gitignore`). Ne jamais le committer.

Ces valeurs sont injectées automatiquement dans `BuildConfig.API_KEY` et `BuildConfig.API_PASS` à la compilation via `app/build.gradle.kts`.

### 3. Synchroniser Gradle

Dans Android Studio : **File → Sync Project with Gradle Files**

Ou en ligne de commande :

```bash
./gradlew assembleDebug
```

### 4. Lancer l'application

Connecter un appareil Android (API 31+) ou démarrer un émulateur, puis cliquer sur **Run** dans Android Studio.

---

## Architecture

Le projet suit le patron **MVVM** (Model-View-ViewModel) avec une séparation en couches :

```
app/src/main/java/com/lynkx/matchme/
│
├── data/
│   ├── dto/              # Objets de transfert de données (DTO)
│   ├── local/            # Persistance locale (SharedPreferences)
│   │   ├── SearchResultStore       # Historique des recherches et résultats
│   │   ├── SessionManager          # Session utilisateur connecté
│   │   ├── NotificationStore       # Cache des notifications
│   │   ├── BlockedContactsManager  # Liste noire locale
│   │   ├── MessageHistoryStore     # Historique des messages
│   │   ├── RefusedContactStore     # Contacts refusés
│   │   └── SentRequestStore        # Demandes de contact envoyées
│   ├── remote/           # Clients HTTP vers l'API backend
│   │   ├── HttpClient    # Client POST JSON centralisé avec retry (3 tentatives)
│   │   ├── AuthApi       # Authentification
│   │   ├── ContactApi    # Gestion des contacts
│   │   ├── NotificationApi
│   │   └── ProfilApi
│   └── repository/       # Implémentations des repositories
│
├── domain/
│   ├── model/            # Entités métier (Match, Message, Utilisateur…)
│   ├── repository/       # Interfaces des repositories
│   └── usecase/          # Cas d'utilisation (RegisterUseCase, UpdateProfilUseCase…)
│
├── presentation/
│   ├── adapter/          # Adaptateurs RecyclerView
│   ├── auth/             # Connexion, inscription, Google Sign-In
│   ├── contact/          # Gestion des contacts et demandes
│   ├── home/             # Tableau de bord principal (liste des matchs)
│   ├── message/          # Messagerie et conversations
│   ├── notifications/    # Centre de notifications
│   ├── profil/           # Profil, édition des infos et du mot de passe
│   ├── questionnaire/    # Questionnaires de définition et de recherche
│   ├── recherche/        # Historique des recherches
│   └── settings/         # Paramètres et suppression de compte
│
└── util/
    ├── PhotoLoader       # Chargement asynchrone des avatars (sharding + Porter-Duff)
    └── DialogHelper      # Boîtes de dialogue et flashs de succès
```

---

## Fonctionnalités

### Authentification
- Connexion par identifiant / mot de passe
- Inscription avec validation serveur
- Connexion via **Google Sign-In**
- Réinitialisation du mot de passe

### Matching
- Questionnaire de **définition de profil** (`DefProfilActivity`) — sélection visuelle binaire séquentielle
- Questionnaire de **recherche de profils** (`RechercheProfilActivity`) — génère une liste de matchs compatibles
- Affichage des matchs avec **filtrage des contacts existants** et **ordre aléatoire**
- Sauvegarde automatique des matchs affichés dans l'historique

### Historique des recherches
- Fusion des données serveur et locales
- Accès aux résultats d'une recherche passée depuis `HistoriqueActivity`
- Suppression individuelle d'une entrée

### Contacts
- Liste des contacts
- Demandes envoyées / reçues
- Blocage et déblocage
- Suppression

### Messagerie
- Liste des conversations
- Envoi et réception de messages en temps réel (polling)

### Notifications
- Polling toutes les **30 secondes**
- Badges visuels sur les boutons de navigation
- Détection des demandes de contact entrantes avec double vérification

### Profil
- Consultation du profil personnel
- Modification du pseudo, de la description, du genre
- Changement de photo de profil
- Changement de mot de passe (vérification de l'ancien mot de passe requis)

### Paramètres
- Déconnexion (efface la session et l'historique local)
- Suppression définitive du compte

---

## Dépendances principales

| Bibliothèque | Version | Usage |
|---|---|---|
| Volley | 1.2.1 | Requêtes HTTP asynchrones (contacts, notifications) |
| Glide | 4.12.0 | Chargement d'images |
| Lottie | 6.1.0 | Animations |
| Gson | 2.10.1 | Sérialisation JSON |
| Google Play Services Auth | 21.2.0 | Authentification Google |

---

## Configuration du backend

L'API backend est hébergée sur `https://www.nicolas-denis.net/lynkx/Scripts/`.

Toutes les requêtes sont authentifiées via un en-tête **HTTP Basic Auth** :

```
Authorization: Basic <base64(API_KEY:API_PASS)>
```

Les photos de profil sont stockées sur `https://www.nicolas-denis.net/lynkx/Photos/` avec un système de partitionnement arborescent à 3 niveaux (directory sharding) pour optimiser les performances I/O.

---

## Sécurité

- Les identifiants API sont stockés exclusivement dans `local.properties` (non versionné)
- Ils sont exposés uniquement via `BuildConfig` au moment de la compilation
- Aucune credential en clair dans le code source

---

## SDK cible

| Paramètre | Valeur |
|---|---|
| `minSdk` | 31 (Android 12) |
| `targetSdk` | 36 |
| `compileSdk` | 34 |
| Compatibilité Java | 11 |
