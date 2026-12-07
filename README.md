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
**sauvegardé** automatiquement, et l'interface existe en **français, anglais et arabe**.

![Tableau de bord](docs/captures/tableau-de-bord.png)

---

## Sommaire

1. [Fonctionnalités](#-fonctionnalités)
2. [Captures d'écran](#-captures-décran)
3. [Installation et lancement](#-installation-et-lancement)
4. [Guide d'utilisation](#-guide-dutilisation)
5. [Architecture](#-architecture)
6. [Concepts POO et patrons de conception](#-concepts-poo-et-patrons-de-conception)
7. [Tests et qualité](#-tests-et-qualité)
8. [Configuration](#-configuration)
9. [Limites connues](#-limites-connues)
10. [Équipe](#-équipe)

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

---

## 📸 Captures d'écran

| | |
|---|---|
| **Pièces & Appareils** — piloter chaque appareil | **Plan de la maison** — le jumeau numérique |
| ![Pièces](docs/captures/pieces.png) | ![Plan](docs/captures/plan.png) |
| **Scénarios** — plusieurs actions en un clic | **Règles** — la maison réagit toute seule |
| ![Scénarios](docs/captures/scenarios.png) | ![Règles](docs/captures/regles.png) |
| **Consommation** — courbe, répartition, coût | **Analyses IA** — prévision, anomalies, conseils |
| ![Consommation](docs/captures/consommation.png) | ![Analyses](docs/captures/analyses.png) |
| **Assistant IA** — piloter en langage naturel | **Notifications** — règles, scénarios, anomalies |
| ![Assistant](docs/captures/assistant.png) | ![Notifications](docs/captures/notifications.png) |
| **English** | **العربية** (de droite à gauche) |
| ![Dashboard en anglais](docs/captures/tableau-de-bord-en.png) | ![Tableau de bord en arabe](docs/captures/tableau-de-bord-ar.png) |
| **Réglages** — langue, thème, sauvegarde | **Plan en arabe** — le plan garde son sens |
| ![Réglages](docs/captures/reglages-confirmation.png) | ![Plan en arabe](docs/captures/plan-ar.png) |

---

## 🚀 Installation et lancement

### Prérequis

- **JDK 21** (par exemple Temurin ou OpenJDK 21). Maven n'est pas nécessaire : le projet fournit
  le *wrapper* `mvnw`.
- Windows, macOS ou Linux.

### Lancer l'application

```bash
git clone https://github.com/samiazineb/maison-connectee.git
cd maison-connectee
./mvnw javafx:run          # Windows : mvnw.cmd javafx:run
```

Dans IntelliJ IDEA : ouvrir le dossier, laisser Maven importer le projet (*Reload Maven Project*),
puis lancer `ma.projet.maisonconnectee.Launcher`.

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

## 📖 Guide d'utilisation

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
actions. On peut aussi programmer un scénario chaque jour à une heure donnée.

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
- **Sauvegarde** : emplacement du fichier, heure de la dernière sauvegarde, bouton
  « Sauvegarder maintenant », et « Recommencer avec la maison de démonstration ». Ce dernier
  bouton demande une confirmation avant d'effacer la sauvegarde.

**Sauvegarde automatique.** L'état complet est enregistré toutes les 2 minutes et à la fermeture :
- les pièces et appareils, avec leur état et leur énergie ;
- les scénarios et les règles, avec leurs statistiques ;
- l'historique de consommation ;
- l'heure simulée ;
- les préférences (thème, langue, tarif, vitesse, mode de l'assistant).

Au lancement suivant, la maison reprend exactement où elle en était. Le fichier se trouve par
défaut dans `~/.maison-connectee/sauvegarde.json`. Un fichier abîmé n'est jamais écrasé : il est
copié en `sauvegarde.json.illisible` et l'application repart de la maison de démonstration.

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
        CTRL["Contrôleurs d'écrans<br/>Tableau de bord, Pièces, Plan 2D/3D,<br/>Scénarios, Règles, Consommation,<br/>Analyses, Assistant, Réglages"]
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
    end

    subgraph DOMAIN["🧱 domain"]
        MAISON["Maison → Pièce → Appareil<br/>(Composite)"]
        APP["Actionneurs et capteurs<br/>Allumable, Variable, Reglable, Mesurable"]
        ACT["action<br/>Action (Commande)"]
    end

    subgraph PERSIST["💾 persistance"]
        DEPOT["DepotEtat (Dépôt)<br/>DepotJson, DepotMemoire"]
        CONV["ConvertisseurEtat<br/>domaine ⇄ EtatSauvegarde (DTO)"]
        FICHIER[("sauvegarde.json")]
    end

    FP --> CTRL & NOTIF & CTX
    CTRL --> CTX
    CTRL -.-> MSG
    CTX --> SIM & REG & SCE & CONSO & IA & AGENT
    SIM --> MAISON
    REG & SCE & AGENT --> ACT
    ACT --> APP
    MAISON --- APP
    SIM -- publie --> BUS
    BUS -- prévient --> REG & CONSO & IA & CTRL & NOTIF
    IA --> CONSO
    FP --> DEPOT
    DEPOT --> CONV --> MAISON
    DEPOT --> FICHIER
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
| `persistance` | `DepotEtat`, `DepotJson`, `DepotMemoire`, `EtatSauvegarde`, `ConvertisseurEtat` |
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
| **Généricité** | `Mesurable<T>`, `EventBus.abonner(Class<E>, AbonneEvenement<E>)` |
| **Types scellés** | `ActionSauvee` et `ConditionSauvee` (`sealed interface` + `record`) : le `switch` du convertisseur est vérifié complet par le compilateur |
| **Composite** | `Maison → Pièce → Appareil` ; `Scenario` est lui-même une `Action` ; conditions `Et` / `Ou` / `Non` |
| **Fabrique** | `AppareilFactory`, `FabriqueActions` |
| **Commande** | `Action` et ses implémentations, exécutées par les scénarios, les règles et l'assistant |
| **Stratégie** | `Condition`, `Tarif`, `Predicteur`, `DetecteurAnomalie`, `Recommandeur` |
| **Observateur** | `EventBus` + `Abonnement` (résiliable) : simulation → règles, historique, écrans, notifications |
| **Dépôt (Repository)** | `DepotEtat` : l'application sauvegarde sans savoir si c'est un fichier JSON ou la mémoire (tests) |
| **DTO + convertisseur** | `EtatSauvegarde` (records sérialisables) ≠ objets du domaine ; `ConvertisseurEtat` passe de l'un à l'autre |
| **Façade** | `ServiceIA`, `ContexteApplication`, `FenetrePrincipale` |
| **Singleton** | `Configuration`, `Messages` (une seule langue courante pour toute l'interface) |
| **Patron de méthode** | `Appareil.getDetails()` (final) appelle `details()`, redéfinie par chaque appareil |

---

## ✅ Tests et qualité

```bash
./mvnw verify
```

Cette commande compile, lance **113 tests** et produit le rapport de couverture JaCoCo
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
  - `GroupeAbonnementsTest` et `SurveillanceAnomaliesTest`.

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
| `sauvegarde.fichier` | *(vide)* | Fichier de sauvegarde ; vide = `~/.maison-connectee/sauvegarde.json` |
| `sauvegarde.intervalle.minutes` | `2` | Fréquence de la sauvegarde automatique |
| `agent.mode` | `automatique` | `automatique` (Claude si une clé est présente), `local` ou `claude` |
| `agent.claude.modele` | `claude-opus-5-5` | Modèle Claude utilisé par l'assistant |

La propriété système `-Dmaison.sauvegarde=chemin` remplace le fichier de sauvegarde, par exemple
pour garder une maison de démonstration à part.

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

Projet réalisé en binôme, une tâche à la fois, chaque tâche validée avant la suivante (voir
[ROADMAP.md](ROADMAP.md)) :

| Membre | Phases |
|---|---|
| **Samia** | 1 — Domaine · 3 — Interface · 5 — Scénarios · 7 — Consommation · 9 — Assistant IA · 11 — Finition |
| **Ouijdane** | 0 — Mise en place · 2 — Simulation · 4 — Jumeau numérique · 6 — Règles · 8 — IA analytique · 10 — DevOps |
