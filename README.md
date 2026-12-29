# 🏠 Maison Connectée (simulée)

[![Build](https://github.com/samiazineb/maison-connectee/actions/workflows/build.yml/badge.svg)](https://github.com/samiazineb/maison-connectee/actions/workflows/build.yml)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![JavaFX 21](https://img.shields.io/badge/JavaFX-21-blue)
![Version](https://img.shields.io/badge/version-1.0.0-green)

Application de bureau **Java 21 / JavaFX** qui simule une maison connectée. Projet du module
**Programmation Orientée Objet** : chaque fonctionnalité sert à montrer un concept de POO ou un
patron de conception.

Dans cette maison, 37 appareils **interopérables** (lampes, thermostat, volets, serrure, capteurs…)
vivent au rythme d'une **horloge simulée**. On peut les piloter depuis un **tableau de bord**, un
**jumeau numérique** 2D/3D, des **scénarios**, des **règles d'automatisation** ou un **assistant
IA** en langage naturel. L'application suit la **consommation** et son coût, **prévoit** celle du
lendemain, **détecte les anomalies** et donne des **conseils** pour économiser. Tout est
**sauvegardé** automatiquement dans une **base de données** (H2 intégrée, ou MySQL), et
l'interface existe en **français, anglais et arabe**.

L'accès est protégé par une **connexion** avec deux **rôles** (administrateur et habitant, mots
de passe hachés). L'administrateur gère les pièces, les appareils et les comptes ; chacun peut
**rechercher et filtrer** les appareils et **exporter en CSV** la consommation.

> 🔑 **Comptes de test** : `admin` / `Admin2026` (administrateur) et `habitant` /
> `Habitant2026` (habitant). Voir [Comptes de test](#comptes-de-test).

![Tableau de bord](docs/captures/tableau-de-bord.png)

---

## Sommaire

1. [Fonctionnalités](#-fonctionnalités)
2. [Conformité au cahier des charges](#-conformité-au-cahier-des-charges)
3. [Captures d'écran](#-captures-décran)
4. [Installation et lancement](#-installation-et-lancement)
5. [Base de données](#-base-de-données) — UML, MCD / MLD : [docs/CONCEPTION.md](docs/CONCEPTION.md)
6. [Guide d'utilisation](#-guide-dutilisation)
7. [Architecture](#-architecture)
8. [Concepts POO et patrons de conception](#-concepts-poo-et-patrons-de-conception)
9. [Tests et qualité](#-tests-et-qualité)
10. [Configuration](#-configuration)
11. [Limites connues](#-limites-connues)
12. [Équipe](#-équipe)

---

## ✨ Fonctionnalités

| Phase | Ce qu'elle apporte |
|---|---|
| **0 — Mise en place** | Maven, JavaFX, journalisation SLF4J/Logback, fichier de configuration, CI GitHub Actions |
| **1 — Domaine** | `Appareil` abstrait, 17 types d'appareils, interfaces de capacités (`Allumable`, `Variable`, `Reglable`, `Mesurable<T>`…), `Maison → Pièce → Appareil`, fabrique, maison de démonstration |
| **2 — Simulation** | Horloge virtuelle (pause, ×1 → ×3600), bus d'évènements, capteurs réalistes (température jour/nuit, présence selon l'heure), énergie consommée |
| **3 — Interface** | Navigation, cartes d'appareils avec interrupteurs et curseurs, tableau de bord en direct, thème clair / sombre |
| **4 — Jumeau numérique** | Plan 2D interactif (zoom, déplacement, calque thermique) et maquette 3D ; un clic sur un appareil le pilote |
| **5 — Scénarios** | Suite d'actions lancée en un clic (« Bonne nuit », « Bonjour »…), créateur de scénarios, scénarios programmés chaque jour |
| **6 — Règles** | Règles « SI … ALORS … » avec ET / OU / NON / « depuis », moteur de règles, priorités et anti-rebond |
| **7 — Consommation** | Historique toutes les 5 min, courbe, répartition par pièce et par appareil, coût, tarif heures pleines / creuses |
| **8 — IA analytique** | Prévision du lendemain (4 modèles, mesurés par MAE et RMSE), détection d'anomalies (score Z / IQR), conseils d'économie, règles suggérées d'après les habitudes |
| **9 — Assistant IA** | Chat en langage naturel : un analyseur local hors ligne, ou Claude (API Anthropic, *function calling*) ; demandes en plusieurs étapes |
| **10 — DevOps** | Tests JUnit 5 + Mockito + TestFX, couverture JaCoCo, Checkstyle, SpotBugs, installeur Windows (`jpackage`), release v1.0.0 |
| **11 — Finition** | **Sauvegarde JSON** de tout l'état, **langues FR / EN / AR** (arabe de droite à gauche), **notifications** (règle déclenchée, scénario automatique, anomalie), ce README |
| **12 — Base de données** | **JDBC** sur **H2** (intégrée, par défaut) ou **MySQL** : 11 tables avec clés étrangères, contraintes `CHECK` et `UNIQUE`, cascades ; DAO génériques ; sauvegarde en **transaction** ; script de création et **données de démonstration** ; tests sur H2 et MySQL |
| **12 — Conformité** | **Connexion** et **rôles** (administrateur / habitant, mots de passe hachés PBKDF2, compte bloqué après 5 échecs) ; écran **Administration** : CRUD des **pièces**, des **appareils** et des **comptes** ; **modifier** un scénario ; **recherche et filtres** d'appareils ; **export CSV** (consommation, appareils) ; diagrammes **UML** et **MCD / MLD** |

---

## ✅ Conformité au cahier des charges

Le cahier des charges du module (sujet 20 — *Maison connectée*, JavaFX) demande un minimum
commun à tous les projets :

| Exigence du cahier des charges | Où la trouver |
|---|---|
| Java 17+ et JavaFX, MVC avec FXML | ✅ Java 21 + JavaFX 21 ; un fichier FXML et un contrôleur par écran (`src/main/resources/.../ui`) |
| Architecture en couches (modèle, DAO, service, présentation) | ✅ `domain` · `persistance.bd` (DAO) · `service`, `securite`, `regle`, `scenario`… · `ui` — voir [Architecture](#-architecture) |
| Persistance JDBC sur MySQL / PostgreSQL / H2 | ✅ JDBC, H2 intégrée par défaut ou MySQL 8 — voir [Base de données](#-base-de-données) |
| Authentification, **2 rôles**, mots de passe **hachés** | ✅ écran de connexion ; rôles ADMINISTRATEUR et HABITANT ; PBKDF2-SHA256 (120 000 itérations, sel aléatoire) ; blocage après 5 échecs |
| Contrôle d'accès selon le rôle | ✅ double vérification : l'interface cache ce qui est interdit **et** les services refusent (`AccesRefuseException`) — voir le tableau des permissions dans [CONCEPTION.md](docs/CONCEPTION.md) |
| **CRUD complet sur au moins 4 entités** | ✅ pièces, appareils, comptes utilisateurs (écran *Administration*), scénarios, règles |
| Règle métier non triviale | ✅ moteur de règles (priorités, anti-rebond, « depuis ») ; coût heures pleines / creuses ; on ne supprime pas une pièce non vide ni un appareil utilisé par un scénario ou une règle ; il reste toujours un administrateur actif |
| Tableau de bord avec statistiques | ✅ tableau de bord, consommation (courbe, répartition, coût), analyses IA |
| Recherche et filtres | ✅ appareils par texte (sans tenir compte des accents), pièce, type et état — écrans *Pièces & Appareils* et *Administration* |
| Export PDF ou CSV | ✅ CSV de la consommation (période choisie, coût) et de la liste des appareils, lisible directement par Excel |
| Gestion propre des erreurs | ✅ exceptions métier, transactions annulées, messages clairs dans l'interface |
| Journalisation | ✅ SLF4J + Logback (`~/.maison-connectee/logs`) : connexions, refus, sauvegardes, erreurs |
| Données de démonstration | ✅ maison de démonstration (37 appareils) + `sql/donnees-demo.sql` (comptes, historique de plus de deux jours) |
| Script SQL, MCD / MLD | ✅ `src/main/resources/sql/schema.sql` ; MCD, MLD et diagramme entité-association dans [CONCEPTION.md](docs/CONCEPTION.md) |
| Diagramme de cas d'utilisation et diagramme de classes | ✅ [CONCEPTION.md](docs/CONCEPTION.md) |
| README : présentation, prérequis, installation, lancement, **comptes de test** | ✅ ce fichier — voir [Comptes de test](#comptes-de-test) |
| Tests | ✅ JUnit 5, Mockito, TestFX, CI GitHub Actions — voir [Tests et qualité](#-tests-et-qualité) |
| Commits réguliers de chaque membre | ✅ une branche et une *pull request* par tâche |

---

## 📸 Captures d'écran

| | |
|---|---|
| **Connexion** — deux rôles, mots de passe hachés | **Administration** — créer, modifier, supprimer les pièces |
| ![Connexion](docs/captures/connexion.png) | ![Administration des pièces](docs/captures/administration-pieces.png) |
| **Administration** — appareils, recherche et export CSV | **Administration** — comptes utilisateurs |
| ![Administration des appareils](docs/captures/administration-appareils.png) | ![Administration des comptes](docs/captures/administration-comptes.png) |
| **Recherche et filtres** — par texte, pièce, type, état | **Consommation** — export CSV de la période |
| ![Recherche d'appareils](docs/captures/pieces-recherche.png) | ![Export CSV](docs/captures/consommation-export.png) |
| **Habitant** — pas d'Administration, pas de suppression | **Pièces & Appareils** — piloter chaque appareil |
| ![Vue habitant](docs/captures/habitant-scenarios.png) | ![Pièces](docs/captures/pieces.png) |
| **Plan de la maison** — le jumeau numérique | **Scénarios** — plusieurs actions en un clic |
| ![Plan](docs/captures/plan.png) | ![Scénarios](docs/captures/scenarios.png) |
| **Règles** — la maison réagit toute seule | **Consommation** — courbe, répartition, coût |
| ![Règles](docs/captures/regles.png) | ![Consommation](docs/captures/consommation.png) |
| **Analyses IA** — prévision, anomalies, conseils | **Assistant IA** — piloter en langage naturel |
| ![Analyses](docs/captures/analyses.png) | ![Assistant](docs/captures/assistant.png) |
| **Notifications** — règles, scénarios, anomalies | **Réglages** — langue, thème, sauvegarde |
| ![Notifications](docs/captures/notifications.png) | ![Réglages](docs/captures/reglages-confirmation.png) |
| **English** | **العربية** (de droite à gauche) |
| ![Dashboard en anglais](docs/captures/tableau-de-bord-en.png) | ![Tableau de bord en arabe](docs/captures/tableau-de-bord-ar.png) |
| **Plan en arabe** — le plan garde son sens | |
| ![Plan en arabe](docs/captures/plan-ar.png) | |

---

## 🚀 Installation et lancement

### Prérequis

- **JDK 21** (par exemple Temurin ou OpenJDK 21). Maven n'est pas nécessaire : le projet fournit
  le *wrapper* `mvnw`.
- Windows, macOS ou Linux.
- **Base de données** : rien à installer par défaut (H2 est intégrée). MySQL 8 est facultatif,
  voir [Base de données](#-base-de-données).

### Lancer l'application

```bash
git clone https://github.com/samiazineb/maison-connectee.git
cd maison-connectee
./mvnw javafx:run          # Windows : mvnw.cmd javafx:run
```

Dans IntelliJ IDEA : ouvrir le dossier, laisser Maven importer le projet (*Reload Maven Project*),
puis lancer `ma.projet.maisonconnectee.Launcher`.

### Comptes de test

L'application s'ouvre sur l'écran de connexion. Au premier lancement, elle crée ces deux comptes
(ils sont aussi dans `sql/donnees-demo.sql`) :

| Identifiant | Mot de passe | Rôle | Ce qu'il peut faire |
|---|---|---|---|
| `admin` | `Admin2026` | Administrateur | Tout : piloter, créer, modifier, supprimer, écran *Administration* (pièces, appareils, comptes), réinitialiser la maison |
| `habitant` | `Habitant2026` | Habitant | Piloter les appareils, créer et modifier des scénarios et des règles. Pas de suppression, pas d'*Administration*, pas de réinitialisation |

Après 5 mots de passe faux, le compte est bloqué ; un administrateur le débloque dans
*Administration → Comptes* (case « Compte actif »). Le bouton « Se déconnecter », en bas à gauche,
ramène à l'écran de connexion.

### Installeur Windows

Chaque version publiée (tag `vX.Y.Z`) produit un installeur `.msi` dans les
[Releases GitHub](https://github.com/samiazineb/maison-connectee/releases). Pour le créer soi-même :

```powershell
.\mvnw.cmd package
.\outils\creer-installeur.ps1 -Type msi -Version 1.0.0   # nécessite WiX Toolset 3.14
```

### Assistant avec Claude (facultatif)

Sans configuration, l'assistant fonctionne **hors ligne** (analyseur local, en français). Pour
utiliser Claude, définir la variable d'environnement `ANTHROPIC_API_KEY` avant de lancer
l'application. Le mode se choisit ensuite dans l'écran *Assistant IA*.

---

## 🗄 Base de données

L'application enregistre tout son état par **JDBC** dans une base relationnelle.

**Par défaut : H2, sans rien installer.** La base est un fichier
`~/.maison-connectee/maison.mv.db`, créé au premier lancement avec ses tables. H2 tourne en mode
compatible MySQL : le même script SQL sert aux deux.

**Avec MySQL 8** :
1. Dans MySQL Workbench, connecté en `root`, ouvrir et exécuter `sql/creer-base-mysql.sql`. Il
   crée la base `maison_connectee`, la base `maison_connectee_test` (pour les tests) et
   l'utilisateur `maison` (mot de passe `maison`).
2. Facultatif : exécuter `sql/donnees-demo.sql` dans la base `maison_connectee` pour avoir une
   maison avec plus de deux jours d'historique de consommation. Sinon, les tables sont créées au
   premier lancement et l'application part de la maison de démonstration.
3. Dans `src/main/resources/application.properties`, indiquer la base :
   ```properties
   bd.url=jdbc:mysql://localhost:3306/maison_connectee?rewriteBatchedStatements=true
   bd.utilisateur=maison
   ```
4. Donner le mot de passe par une variable d'environnement, pour ne jamais l'écrire dans un
   fichier du dépôt, puis lancer :
   ```powershell
   $env:MAISON_BD_MOTDEPASSE = "maison"
   .\mvnw.cmd javafx:run
   ```
   Dans IntelliJ, on peut plutôt mettre `-Dmaison.bd.url=…` et `-Dmaison.bd.utilisateur=maison` dans
   les *VM options* de la configuration de lancement, et `MAISON_BD_MOTDEPASSE=maison` dans ses
   *Environment variables*.

**Les tables** (`src/main/resources/sql/schema.sql`) :

| Table | Contenu |
|---|---|
| `maison` | Une seule ligne : nom, heure simulée, préférences (thème, langue, tarif, vitesse) |
| `piece` | Les pièces (nom unique) |
| `appareil` | Les appareils et leur état ; clé étrangère vers `piece` (supprimée en cascade) |
| `scenario` | Les scénarios et leur programmation quotidienne |
| `regle` | Les règles : priorité, anti-rebond, statistiques de déclenchement |
| `condition_regle` | L'arbre des conditions d'une règle (ET / OU / NON… : un nœud pointe vers son parent) |
| `commande` | Les actions d'un scénario ou d'une règle (héritage « une seule table » avec une colonne `type`) |
| `commande_type` | Les types d'appareils visés par une action sur une pièce |
| `releve_consommation` | L'énergie de chaque appareil par créneau de 5 minutes |
| `role` | Les rôles (ADMINISTRATEUR, HABITANT) |
| `utilisateur` | Les comptes : identifiant unique, mot de passe **haché**, rôle (clé étrangère vers `role`), actif, échecs de connexion, dernière connexion |

Le **MCD**, le **MLD** et le diagramme entité-association sont dans
[docs/CONCEPTION.md](docs/CONCEPTION.md).

Chaque sauvegarde est une **transaction** : si une écriture échoue, tout est annulé et la
sauvegarde précédente reste intacte.

Pour revenir à l'ancienne sauvegarde dans un fichier JSON : `sauvegarde.type=json` dans
`application.properties`.

---

## 📖 Guide d'utilisation

**Se connecter.** Saisir un identifiant et un mot de passe (voir [Comptes de test](#comptes-de-test)).
Le menu dépend du rôle : l'habitant ne voit ni l'écran *Administration*, ni les boutons
« Supprimer », ni « Recommencer avec la maison de démonstration ».

**Administration** (administrateur seulement). Trois onglets :
- *Pièces* : créer, renommer, supprimer. Une pièce qui contient encore des appareils, ou qu'un
  scénario ou une règle vise, ne peut pas être supprimée.
- *Appareils* : créer (nom, pièce, type), modifier, supprimer. Le nom est unique dans la maison ;
  un appareil utilisé par un scénario ou une règle ne peut pas être supprimé (le message dit
  lequel). La liste se filtre et s'exporte en CSV.
- *Comptes* : créer, modifier (nom, rôle, actif, nouveau mot de passe), supprimer. On ne peut ni
  se supprimer soi-même, ni retirer le dernier administrateur actif.

Chaque suppression demande une confirmation. Tout est enregistré dans la base aussitôt.

**Rechercher.** En haut de *Pièces & Appareils* : un texte (nom, pièce ou type, sans tenir compte
des majuscules ni des accents) et trois listes (pièce, type, allumés / éteints). Le nombre
d'appareils trouvés s'affiche à côté.

**Exporter en CSV.** *Consommation → Exporter en CSV* enregistre le détail de la période choisie
(date, heure, appareil, pièce, énergie, prix, coût, heure creuse). *Administration → Appareils →
Exporter en CSV* enregistre la liste filtrée. Les fichiers s'ouvrent directement dans Excel
(séparateur `;`, virgule décimale, UTF-8).

**Faire vivre la maison.** En haut à droite : ▶ démarre ou met en pause la simulation, ⏩ change
la vitesse (×1, ×60, ×600, ×3600 = une heure par seconde), ☀ bascule entre les thèmes clair et
sombre. Accélérer le temps remplit vite l'historique de consommation, utile pour les analyses.

**Piloter les appareils.**
- *Pièces & Appareils* : un interrupteur et, selon l'appareil, un curseur (intensité, consigne en
  °C, ouverture du volet, vitesse du ventilateur).
- *Plan de la maison* : un clic sur un appareil du plan le pilote. Molette = zoom, glisser =
  déplacer. Le bouton « Vue 3D » ouvre la maquette en 3D, et le calque thermique colore les pièces
  selon leur température.

**Scénarios.** *+ Nouveau scénario* → choisir une cible (un appareil, une pièce ou toute la maison)
et une action, l'ajouter, recommencer, puis enregistrer. Le bouton « ▶ Activer » lance toutes les
actions. On peut aussi programmer un scénario chaque jour à une heure donnée. « Modifier » rouvre
le créateur avec le scénario pour changer son nom, ses actions ou sa programmation.

**Règles.** *+ Nouvelle règle* → ajouter une ou plusieurs conditions (détection, mesure d'un
capteur, plage horaire, état d'un appareil, éventuellement « vraie depuis au moins N min »), les
relier par ET / OU, choisir l'action, la priorité et l'anti-rebond. L'aperçu « SI … ALORS … »
se met à jour à chaque changement. Le journal à droite montre ce que les règles ont fait.

**Consommation.** Choisir une période (dernière heure → depuis le début) et un tarif (unique, ou
heures pleines / creuses). L'écran montre l'énergie, le coût, la courbe, la répartition par pièce,
les appareils les plus gourmands et le détail du calcul du coût.

**Analyses IA.**
- Prévision du lendemain ; « Automatique » choisit le modèle qui s'est le moins trompé.
- Précision des modèles (MAE / RMSE).
- Anomalies récentes, avec leur cause probable. « Tester la détection » ajoute un faux pic sur
  une copie des données pour vérifier que le détecteur le repère.
- Conseils chiffrés, applicables en un clic.
- Règles suggérées d'après vos habitudes.

**Assistant IA.** Écrire par exemple « allume le salon », « il fait sombre dans le bureau »,
« prépare la maison pour la nuit » ou « combien j'ai consommé aujourd'hui ? ». Taper « aide »
affiche tout ce que l'assistant sait faire. Chaque action exécutée apparaît sous la réponse.

**Notifications.** Une notification apparaît en bas à droite quand :
- une règle se déclenche ;
- un scénario programmé se lance tout seul ;
- une consommation anormale est détectée.

Un clic sur la notification ouvre l'écran concerné. Elle disparaît seule après 6 secondes, sauf
si la souris est dessus.

**Réglages.**
- **Langue** (Français, English, العربية) : toute l'interface change immédiatement. L'arabe
  retourne l'interface de droite à gauche.
- **Thème** clair ou sombre.
- **Sauvegarde** : emplacement (la base de données utilisée), heure de la dernière sauvegarde, bouton
  « Sauvegarder maintenant », et « Recommencer avec la maison de démonstration ». Ce dernier
  bouton demande une confirmation avant d'effacer la sauvegarde.

**Sauvegarde automatique.** L'état complet est enregistré toutes les 2 minutes et à la fermeture :
- les pièces et appareils, avec leur état et leur énergie ;
- les scénarios et les règles, avec leurs statistiques ;
- l'historique de consommation ;
- l'heure simulée ;
- les préférences (thème, langue, tarif, vitesse, mode de l'assistant).

Au lancement suivant, la maison reprend exactement où elle en était. Par défaut, tout est dans la
base H2 `~/.maison-connectee/maison.mv.db` (voir [Base de données](#-base-de-données)).

---

## 🏗 Architecture

L'application est découpée en couches. Le **domaine** (la maison et ses appareils) ne connaît ni
l'interface ni la sauvegarde. Les modules communiquent par un **bus d'évènements** (patron
Observateur) : quand un appareil change d'état, le moteur de règles, l'historique, les écrans et
les notifications sont prévenus sans dépendre les uns des autres.

```mermaid
flowchart TB
    subgraph UI["🎨 ui — JavaFX (FXML + CSS)"]
        FP["FenetrePrincipale<br/>(façade de la fenêtre)"]
        CNX["Connexion"]
        CTRL["Contrôleurs d'écrans<br/>Tableau de bord, Pièces, Plan 2D/3D,<br/>Scénarios, Règles, Consommation,<br/>Analyses, Assistant, Administration, Réglages"]
        NOTIF["Notificateur<br/>(toasts)"]
        CTX["ContexteApplication<br/>(services partagés)"]
    end

    subgraph I18N["🌍 i18n"]
        MSG["Messages + Langue<br/>messages*.properties FR / EN / AR"]
    end

    subgraph SERVICES["⚙️ Services métier"]
        SIM["simulation<br/>Horloge, MoteurSimulation"]
        BUS(("EventBus<br/>Observateur"))
        REG["regle<br/>MoteurRegles, Condition"]
        SCE["scenario<br/>GestionnaireScenarios"]
        CONSO["consommation<br/>HistoriqueConsommation, Tarif"]
        IA["ia<br/>Predicteur, DetecteurAnomalie,<br/>Recommandeur, SurveillanceAnomalies"]
        AGENT["agent<br/>Assistant : local ou Claude"]
        SECU["securite<br/>ServiceUtilisateurs, Role, Permission"]
        ADMIN["service<br/>ServiceAdministration, FiltreAppareils"]
        CSV["export<br/>ExportCsv"]
    end

    subgraph DOMAIN["🧱 domain"]
        MAISON["Maison → Pièce → Appareil<br/>(Composite)"]
        APP["Actionneurs et capteurs<br/>Allumable, Variable, Reglable, Mesurable"]
        ACT["action<br/>Action (Commande)"]
    end

    subgraph PERSIST["💾 persistance"]
        DEPOT["DepotEtat (Dépôt)<br/>DepotBaseDeDonnees, DepotJson, DepotMemoire"]
        CONV["ConvertisseurEtat<br/>domaine ⇄ EtatSauvegarde (DTO)"]
        DAO["bd : Dao&lt;T&gt;, DaoJdbc&lt;T&gt;<br/>PieceDao, AppareilDao, UtilisateurDao…"]
        FICHIER[("Base H2 ou MySQL")]
    end

    FP --> CTRL & NOTIF & CTX
    CTRL --> CTX
    CTRL -.-> MSG
    CTX --> SIM & REG & SCE & CONSO & IA & AGENT & ADMIN & CSV
    CNX --> SECU
    ADMIN --> MAISON
    SECU --> DAO
    SIM --> MAISON
    REG & SCE & AGENT --> ACT
    ACT --> APP
    MAISON --- APP
    SIM -- publie --> BUS
    BUS -- prévient --> REG & CONSO & IA & CTRL & NOTIF
    IA --> CONSO
    FP --> DEPOT
    DEPOT --> CONV --> MAISON
    DEPOT --> DAO -- JDBC --> FICHIER
```

### Les packages

| Package | Rôle |
|---|---|
| `domain` | `Appareil` (abstraite), `Piece`, `Maison`, `TypeAppareil`, `AppareilFactory`, `MaisonDemo` |
| `domain.capacite` | Interfaces de capacités : `Allumable`, `Variable`, `Reglable`, `Mesurable<T>`, `Consommateur`… |
| `domain.actionneur`, `domain.capteur` | Les 17 appareils concrets |
| `domain.action` | `Action` (Commande) : `ActionAppareil`, `ActionZone`, `ReglerNiveauAction`… |
| `simulation` | `Horloge`, `EventBus`, `MoteurSimulation`, `Abonnement`, `GroupeAbonnements` |
| `scenario` | `Scenario` (composite d'actions), `Programmation`, `GestionnaireScenarios` |
| `regle` | `Regle`, `Condition` et ses variantes (Stratégie), `MoteurRegles` (priorités, anti-rebond) |
| `consommation` | `HistoriqueConsommation`, `Periode`, `Tarif` (unique / heures creuses) |
| `ia` | `ServiceIA` (façade), prédicteurs, détecteurs, recommandeurs, `SurveillanceAnomalies` |
| `agent` | `Assistant`, `AgentLocal`, `AgentClaude`, catalogue d'outils |
| `securite` | `Utilisateur`, `Role`, `Permission`, `HacheurMotDePasse` (PBKDF2), `ServiceUtilisateurs` (connexion, CRUD des comptes) |
| `service` | `ServiceAdministration` (CRUD des pièces et des appareils, règles d'intégrité), `FiltreAppareils` (recherche) |
| `export` | `ExportCsv` (consommation, appareils) |
| `persistance` | `DepotEtat`, `DepotBaseDeDonnees`, `DepotJson`, `DepotMemoire`, `EtatSauvegarde`, `ConvertisseurEtat` |
| `persistance.bd` | `BaseDeDonnees` (connexion JDBC), `Dao<T>`, `DaoJdbc<T>`, un DAO et une entité (`record`) par table |
| `i18n` | `Langue`, `Messages` |
| `config` | `Configuration` (lecture de `application.properties`) |
| `ui`, `ui.composant`, `ui.plan`, `ui.modele` | Fenêtre, contrôleurs FXML, composants réutilisables (cartes, toasts…), plan 2D/3D |

---

## 🎓 Concepts POO et patrons de conception

| Concept | Où le voir |
|---|---|
| **Encapsulation** | L'état des appareils n'est modifiable que par leurs méthodes (`allumer()`, `setNiveau()` vérifie 0–100 %…) |
| **Héritage** | `Appareil` → `Actionneur` / `Capteur` → `Lampe`, `Thermostat`, `CapteurTemperature`… |
| **Polymorphisme** | « Tout éteindre » parcourt les `Allumable` ; un scénario exécute des `Action` de types différents |
| **Interfaces / abstraction** | Capacités `Allumable`, `Variable`, `Reglable`, `Mesurable<T>` ; `DepotEtat` ; `Predicteur` |
| **Généricité** | `Mesurable<T>`, `EventBus.abonner(Class<E>, AbonneEvenement<E>)`, `Dao<T>` |
| **Types scellés** | `ActionSauvee` et `ConditionSauvee` (`sealed interface` + `record`) : le `switch` du convertisseur est vérifié complet par le compilateur |
| **Composite** | `Maison → Pièce → Appareil` ; `Scenario` est lui-même une `Action` ; conditions `Et` / `Ou` / `Non` |
| **Fabrique** | `AppareilFactory`, `FabriqueActions` |
| **Commande** | `Action` et ses implémentations, exécutées par les scénarios, les règles et l'assistant |
| **Stratégie** | `Condition`, `Tarif`, `Predicteur`, `DetecteurAnomalie`, `Recommandeur` |
| **Observateur** | `EventBus` + `Abonnement` (résiliable) : simulation → règles, historique, écrans, notifications |
| **Dépôt (Repository)** | `DepotEtat` : l'application sauvegarde sans savoir si c'est une base de données, un fichier JSON ou la mémoire (tests) |
| **DAO** | `Dao<T>` (interface CRUD) et `DaoJdbc<T>` (classe abstraite) : chaque table a son DAO, qui ne fait que du SQL |
| **DTO + convertisseur** | `EtatSauvegarde` (records sérialisables) ≠ objets du domaine ; `ConvertisseurEtat` passe de l'un à l'autre |
| **Façade** | `ServiceIA`, `ContexteApplication`, `FenetrePrincipale` |
| **Singleton** | `Configuration`, `Messages` (une seule langue courante pour toute l'interface) |
| **Énumération avec comportement** | `Role` porte son ensemble de `Permission` (`EnumSet`) : `role.peut(Permission.SUPPRIMER)` |
| **Patron de méthode** | `Appareil.getDetails()` (final) appelle `details()`, redéfinie par chaque appareil ; `DaoJdbc` écrit `trouverTous()`, `supprimer()`… une fois, chaque DAO ne donne que sa table et `lire(ResultSet)` |

---

## ✅ Tests et qualité

```bash
./mvnw verify
```

Cette commande compile, lance **186 tests** (dont 20 sur MySQL, ignorés par défaut) et produit le rapport de couverture JaCoCo
(`target/site/jacoco/index.html`). Elle échoue s'il y a un test en échec, une erreur Checkstyle
ou un bug SpotBugs. Les tests couvrent :

- le domaine, la simulation, le bus d'évènements (avec Mockito), les règles, les scénarios, la
  consommation, l'IA et l'assistant local ;
- les **tests d'interface TestFX** : un robot clique dans la vraie fenêtre (allumer une lampe,
  lancer un scénario). Ils tournent sans écran grâce à Monocle ;
- **phase 11** :
  - `PersistanceTest` : aller-retour complet par un fichier JSON, fichier abîmé, version inconnue,
    tolérance aux erreurs ;
  - `MessagesTest` : les fichiers EN et AR ont exactement les mêmes clés et les mêmes `{0}` que
    le français, et chaque valeur d'énumération affichée a sa traduction ;
  - `GroupeAbonnementsTest` et `SurveillanceAnomaliesTest` ;
- **base de données** (sur H2 en mémoire) :
  - `DepotBaseDeDonneesTest` : la maison relue est exactement celle enregistrée, une sauvegarde
    qui échoue est annulée (transaction), le script `donnees-demo.sql` se charge sans erreur ;
  - `DaoTest` : CRUD de chaque DAO, et contraintes (nom unique, clés étrangères, cascades,
    `CHECK`) ;
- **conformité** :
  - `ServiceUtilisateursTest` : mot de passe haché (jamais en clair dans la base), connexion
    refusée, blocage après 5 échecs, droits de chaque rôle, habitant refusé, CRUD des comptes,
    dernier administrateur protégé, comptes du script de démonstration ;
  - `ServiceAdministrationTest` : CRUD des pièces et des appareils, noms uniques, suppression
    refusée quand un scénario ou une règle s'en sert ;
  - `FiltreAppareilsTest`, `ExportCsvTest` (séparateur, virgule décimale, guillemets, BOM),
    `ScenarioModificationTest` ;
  - tests d'interface : écran de connexion, menu de l'habitant, recherche, administration des
    pièces, modification d'un scénario.

Les **mêmes tests sur un vrai MySQL** (`DaoMySqlTest`, `DepotMySqlTest`, 20 tests) sont ignorés
par défaut. Après avoir exécuté `sql/creer-base-mysql.sql` :

```bash
./mvnw test -Dmysql=true -Dtest="*MySqlTest"
```

La CI GitHub Actions (`.github/workflows/build.yml`) lance `mvnw verify` à chaque *push* et
*pull request*. Le workflow `release.yml` crée l'installeur et la Release GitHub à chaque tag
`v*`.

---

## ⚙ Configuration

Fichier `src/main/resources/application.properties` :

| Clé | Par défaut | Rôle |
|---|---|---|
| `energie.prix.kwh` | `1.20` | Prix du kWh (MAD), tarif unique et heures pleines |
| `energie.prix.kwh.creuses` | `0.80` | Prix du kWh en heures creuses |
| `energie.heures.creuses.debut` / `.fin` | `22` / `6` | Plage des heures creuses |
| `simulation.vitesse` | `60` | Vitesse de l'horloge au démarrage (×60 = une minute par seconde) |
| `app.langue` | `fr` | Langue au tout premier lancement (`fr`, `en`, `ar`) ; ensuite, celle choisie dans les Réglages est sauvegardée |
| `sauvegarde.type` | `base` | `base` (base de données) ou `json` (ancien fichier JSON) |
| `bd.url` | *(vide)* | Adresse JDBC ; vide = H2 dans `~/.maison-connectee/maison` |
| `bd.utilisateur` | `sa` | Utilisateur de la base |
| `bd.motdepasse` | *(vide)* | Mot de passe ; préférer la variable d'environnement `MAISON_BD_MOTDEPASSE` |
| `sauvegarde.fichier` | *(vide)* | Fichier JSON (si `sauvegarde.type=json`) ; vide = `~/.maison-connectee/sauvegarde.json` |
| `sauvegarde.intervalle.minutes` | `2` | Fréquence de la sauvegarde automatique |
| `agent.mode` | `automatique` | `automatique` (Claude si une clé est présente), `local` ou `claude` |
| `agent.claude.modele` | `claude-opus-5-5` | Modèle Claude utilisé par l'assistant |

Les propriétés système `-Dmaison.bd.url=…`, `-Dmaison.bd.utilisateur=…` et
`-Dmaison.sauvegarde.type=…` (dans les *VM options* d'IntelliJ) remplacent ces valeurs au
lancement. Avec la sauvegarde JSON,
`-Dmaison.sauvegarde=chemin` choisit le fichier, par exemple pour garder une maison de
démonstration à part.

---

## ⚠ Limites connues

- **Traductions.** Toute l'interface est traduite. Restent en français :
  - les **noms choisis par l'utilisateur** (pièces, appareils, scénarios, règles) : c'est voulu ;
  - les **textes produits par le domaine** : descriptions des modèles d'IA, explications des
    anomalies et des conseils, messages d'erreur métier. Ils sont construits dans les couches
    `ia` et `domain`, qui ne dépendent volontairement pas de l'interface.
- **Assistant.** L'analyseur local comprend le **français** uniquement. Avec Claude, on peut
  écrire dans n'importe quelle langue. Changer de langue efface l'affichage de la conversation en
  cours (la maison, elle, n'est pas touchée).
- **Sauvegarde.** Le journal des gestes utilisé par les « règles suggérées » n'est pas
  sauvegardé : les habitudes sont réapprises après un redémarrage.
- **Simulation.** La maison est simulée : aucun vrai appareil n'est piloté.

---

## 👥 Équipe

Projet réalisé en binôme, une branche et une *pull request* par tâche (voir
[ROADMAP.md](ROADMAP.md)) :

| Membre | Phases |
|---|---|
| **Samia** | 1 — Domaine · 3 — Interface · 5 — Scénarios · 7 — Consommation · 9 — Assistant IA · 11 — Finition · 12 — Base de données |
| **Ouijdane** | 0 — Mise en place · 2 — Simulation · 4 — Jumeau numérique · 6 — Règles · 8 — IA analytique · 10 — DevOps · 12 — Conformité (connexion et rôles, Administration, recherche, export CSV, UML et MCD / MLD) |
