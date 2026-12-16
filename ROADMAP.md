# 🏠 Maison Connectée (simulée) — Feuille de route / Backlog

> **Module :** Programmation Orientée Objet (POO) — Java
> **Techno UI :** JavaFX (FXML + CSS)
> **Type :** Application desktop — maison connectée **simulée**
> **Équipe :** 2 personnes (travail collaboratif via Git)
> **Dépôt :** `github.com/samiazineb/maison-connectee`

Une maison connectée **simulée** : des appareils **interopérables** (capteurs + actionneurs) qui
communiquent entre eux, un **moteur de simulation** qui fait « vivre » la maison, un **jumeau
numérique** (plan 2D + maquette 3D interactifs), des **scénarios**, des **règles d'automatisation**,
le suivi de la **consommation**, et un **agent IA** capable de piloter la maison. Le tout industrialisé
avec du **DevOps**, puis mis en **conformité avec le cahier des charges** du module (base de données,
authentification, CRUD, export, diagrammes).

> 📍 **Où on en est :** Phases 0 → 11 ✅ terminées · **Phase 12 — Conformité au cahier des charges** 🚧 en cours : T12.1 et T12.2 ✅ (Samia) · Ouijdane commence par **T12.3** (authentification) · Samia continue avec **T12.7** (recherche) et **T12.8** (export CSV)
>
> ❌ L'ancienne phase 12 « MLOps » (bonus) est **abandonnée** : le cahier des charges ne la demande pas, on donne la priorité à ce qu'il exige.

---

## 🎯 Objectifs pédagogiques (POO) à mettre en valeur

Ce projet est pensé pour **démontrer la maîtrise de la POO**. Chaque concept est rattaché à une partie concrète :

| Concept POO | Où il apparaît dans le projet |
|---|---|
| **Encapsulation** | État interne des appareils (puissance, état) protégé, accès via méthodes |
| **Héritage** | `Appareil` (abstraite) → `Lampe`, `Thermostat`, `Volet`, `Capteur`… |
| **Polymorphisme** | « Éteindre tous les `Allumable` », exécuter une liste d'`Action` hétérogènes |
| **Abstraction / Interfaces** | Capacités : `Allumable`, `Variable`, `Mesurable`, `Consommateur` |
| **Composition** | `Maison` → `Pièces` → `Appareils` (pattern *Composite*) |
| **Généricité** | `Mesurable<T>`, `Repository<T>` |
| **Patterns** | *Factory*, *Command*, *Strategy*, *Observer*, *Composite*, *Singleton*, *Repository*, *Décorateur*, *Façade*, *Patron de méthode* |
| **Principes SOLID** | Chaque couche a une responsabilité unique, dépend d'abstractions |

---

## 🧭 Méthode de travail (à deux, par tâches validées)

On avance **une tâche à la fois**, et on ne passe à la suivante **qu'après validation**.

### Règle d'or — Définition de « terminé » (Definition of Done)
Une tâche n'est **cochée** `[x]` que si **TOUS** ces points sont vrais :
- [ ] Le code **compile** (`mvn compile`)
- [ ] Le critère **✅ Validation** de la tâche est vérifié (testé à la main ou test auto)
- [ ] Le code est **commité** avec un message clair
- [ ] La branche est **fusionnée** (merge) dans `master` et **poussée** (push)

### Cycle Git pour chaque tâche (1 tâche = 1 branche)
```bash
git checkout master && git pull          # partir de la dernière version
git checkout -b tache/T1.3-appareils     # une branche par tâche
# ... on code ...
git add . && git commit -m "T1.3 : appareils actionneurs"
git push -u origin tache/T1.3-appareils  # envoyer sur GitHub
# → ouvrir une Pull Request, l'autre relit, puis on merge dans master
```
> 💡 **Pourquoi des branches ?** Toi et ton amie pouvez travailler **en parallèle** sans vous
> écraser. On fusionne proprement via Pull Request (= relecture mutuelle = moins de bugs).

### Répartition suggérée
- **Ensemble d'abord :** Phase 0 et Phase 1 (les fondations communes).
- **Ensuite en parallèle :** une personne sur le **moteur + règles + IA** (Phases 2, 6, 8, 9),
  l'autre sur l'**UI + jumeau numérique + scénarios** (Phases 3, 4, 5). On synchronise à chaque fin de phase.

### Légende
- Difficulté : 🟢 facile · 🟡 moyen · 🔴 avancé
- Thème : 🧠 Cœur/POO · 🎨 UI · 🤖 IA · 🔧 DevOps · 🗄 Base de données · 🔐 Sécurité · 📄 Documents
- `👤 ____` : à remplir avec le prénom de qui prend la tâche

---

## 🔗 Principe d'interopérabilité (= la « vraie » maison connectée)

Le cœur qui rend la maison *connectée* et non une simple liste d'appareils :

```
  CAPTEUR ──publie un événement──►  EventBus (bus de messages)
                                        │
                                        ├──► MOTEUR DE RÈGLES  ──commande──► ACTIONNEUR
                                        ├──► JUMEAU NUMÉRIQUE (met à jour le plan)
                                        └──► CONSOMMATION (enregistre)
```

**Exemple concret :** le `CapteurMouvement` du couloir détecte un mouvement la nuit → il publie un
événement → une **règle** y réagit → elle commande la `Lampe` du couloir → le **jumeau numérique**
montre la lampe allumée → la **consommation** augmente. Tous les appareils parlent le **même
langage** (événements + interfaces communes) : c'est ça, l'interopérabilité.

---

## 🔌 Catalogue des appareils interopérables

**Capacités (interfaces) :** `Allumable` (on/off) · `Variable` (niveau 0–100) · `Reglable` (valeur cible, ex. °C) · `Mesurable<T>` (produit une mesure) · `Consommateur` (puissance W / énergie kWh) · `Programmable`

**Actionneurs :** Lampe · LampeVariable (variateur) · Thermostat · Climatiseur · Chauffage · Volet roulant · Prise connectée · Porte/Serrure connectée · Caméra · Ventilateur · Alarme/Sirène

**Capteurs :** Capteur de température · d'humidité · de luminosité · de mouvement · d'ouverture (porte/fenêtre) · détecteur de fumée/gaz

---

# 📋 LES TÂCHES

## Phase 0 — Mise en place technique 🧠🔧 — ✅ TERMINÉE
> But : avoir une fenêtre JavaFX qui s'ouvre + le squelette propre + la CI qui tourne.

- [x] **T0.1** 🟢🧠 Ajouter **JavaFX** et le `javafx-maven-plugin` au `pom.xml`. `👤 Ouijdane`
  *✅ Validation :* l'app se lance depuis VS Code (Launcher) et la fenêtre « Maison Connectée » s'ouvre.
- [x] **T0.2** 🟢🧠 Créer l'**arborescence des packages** (`domain`, `simulation`, `ai`, `service`, `persistence`, `ui`, `util`) + classe `MainApp extends Application`. `👤 Ouijdane`
  *✅ Validation :* le projet compile et lance `MainApp` (via `Launcher`).
- [x] **T0.3** 🟢🔧 Mettre en place le **logging** (SLF4J + Logback) à la place des `System.out`. `👤 Ouijdane`
  *✅ Validation :* un message de log propre s'affiche au démarrage.
- [x] **T0.4** 🟢🔧 Fichier de **configuration** (prix du kWh, vitesse de simulation, langue). `👤 Ouijdane`
  *✅ Validation :* les valeurs sont lues depuis le fichier au démarrage (affichées dans la fenêtre).
- [x] **T0.5** 🟡🔧 **CI GitHub Actions** : build + compile à chaque `push`/PR. `👤 Ouijdane`
  *✅ Validation :* le badge d'action passe au **vert** sur GitHub.

## Phase 1 — Domaine : appareils interopérables 🧠 — ✅ TERMINÉE
> But : modéliser tous les appareils en POO (le cœur de la note).

- [x] **T1.1** 🟢🧠 Définir les **interfaces de capacités** : `Allumable`, `Variable`, `Reglable`, `Mesurable<T>`, `Consommateur`. `👤 Samia`
  *✅ Validation :* interfaces compilées et documentées (Javadoc générée sans avertissement).
- [x] **T1.2** 🟢🧠 Classe **abstraite `Appareil`** (id, nom, pièce, puissance W, état) + `enum TypeAppareil`. `👤 Samia`
  *✅ Validation :* `toString()` affiche un appareil lisible (ex. `#1 Lampe "Lampe du salon" [Salon] allumé, 10 W`).
- [x] **T1.3** 🟡🧠 Implémenter les **actionneurs** (Lampe, LampeVariable, Thermostat, Climatiseur, Chauffage, Volet, Prise, Serrure, Caméra + Ventilateur, Alarme). `👤 Samia`
  *✅ Validation :* chaque actionneur s'allume/s'éteint et change d'état correctement (50 vérifications OK).
- [x] **T1.4** 🟡🧠 Implémenter les **capteurs** (température, humidité, luminosité, mouvement, ouverture, fumée). `👤 Samia`
  *✅ Validation :* chaque capteur fournit une mesure cohérente et refuse les valeurs impossibles (33 vérifications OK).
- [x] **T1.5** 🟢🧠 **`Maison` → `Pièce` → `Appareil`** (pattern *Composite*). `👤 Samia`
  *✅ Validation :* on peut parcourir la maison et lister les appareils par pièce (18 vérifications OK).
- [x] **T1.6** 🟡🧠 **`AppareilFactory`** (création d'un appareil à partir d'un type). `👤 Samia`
  *✅ Validation :* `factory.creer(TypeAppareil.LAMPE, ...)` retourne la bonne instance, pour les 17 types (74 vérifications OK).
- [x] **T1.7** 🟢🧠 **Maison de démonstration** (salon, chambre, cuisine… pré-remplie d'appareils). `👤 Samia`
  *✅ Validation :* au démarrage, une maison réaliste existe en mémoire (8 pièces, 37 appareils, les 17 types).

## Phase 2 — Moteur de simulation 🧠🤖 — ✅ TERMINÉE
> But : faire « vivre » la maison (temps, capteurs, consommation).

- [x] **T2.1** 🟡🧠 **Horloge simulée** (temps virtuel, play/pause, vitesse ×1…×1000). `👤 Ouijdane`
  *✅ Validation :* l'heure simulée avance et peut être mise en pause.
- [x] **T2.2** 🟡🧠 **EventBus** (publier/s'abonner) — cœur de l'interopérabilité (*Observer*). `👤 Ouijdane`
  *✅ Validation :* un événement publié est bien reçu par un abonné.
- [x] **T2.3** 🟡🤖 **Boucle de simulation** : à chaque tick, les capteurs produisent des mesures. `👤 Ouijdane`
  *✅ Validation :* les mesures des capteurs évoluent au fil du temps.
- [x] **T2.4** 🔴🤖 **Modèle réaliste** : température extérieure en courbe jour/nuit, présence selon horaires. `👤 Ouijdane`
  *✅ Validation :* sur 24 h simulées, les valeurs sont plausibles (nuit froide, après-midi chaud…).
- [x] **T2.5** 🟡🧠 **Accumulation de consommation** (kWh = puissance × durée allumée). `👤 Ouijdane`
  *✅ Validation :* une lampe laissée allumée voit sa conso augmenter régulièrement.

## Phase 3 — Interface : tableau de bord + contrôle 🎨 — ✅ TERMINÉE
> But : voir et piloter la maison (allumer / éteindre / régler).

- [x] **T3.1** 🟡🎨 **Navigation** (barre latérale) + squelette des vues FXML. `👤 Samia`
  *✅ Validation :* on navigue entre les onglets (Tableau de bord, Pièces, Scénarios…). (7 écrans, 25 vérifications OK)
- [x] **T3.2** 🟡🎨 **Vue Pièces & Appareils** : cartes avec interrupteur + sliders (intensité, °C). `👤 Samia`
  *✅ Validation :* cliquer sur l'interrupteur **allume/éteint réellement** l'appareil (binding JavaFX). (clics simulés, 13 vérifications OK)
- [x] **T3.3** 🟡🎨 **Tableau de bord** : indicateurs live (appareils allumés, conso W, temp. moyenne, heure). `👤 Samia`
  *✅ Validation :* les chiffres se mettent à jour automatiquement pendant la simulation. (coût, conso, allumés, température en direct)
- [x] **T3.4** 🟢🎨 **Contrôle du temps** dans l'UI (▶️ ⏸️ ⏩). `👤 Samia`
  *✅ Validation :* les boutons pilotent l'horloge simulée. (▶ ⏸ et vitesse ×1 / ×60 / ×600 / ×3600)
- [x] **T3.5** 🟡🎨 **UI moderne** (bibliothèque AtlantaFX) + **thème clair/sombre**. `👤 Samia`
  *✅ Validation :* on bascule entre thème clair et sombre. (bouton de la barre du haut + écran Réglages)

## Phase 4 — Jumeau numérique (plan 2D + maquette 3D interactifs) 🎨🤖 — ✅ TERMINÉE
> But : une carte vivante de la maison.

- [x] **T4.1** 🟡🎨 **Plan 2D** de la maison avec les pièces dessinées. `👤 Ouijdane`
  *✅ Validation :* le plan s'affiche avec les pièces nommées. (plan d'architecte : murs, portes, fenêtres, sols, meubles, 8 pièces avec surface et °C ; + maquette 3D qu'on fait pivoter à la souris)
- [x] **T4.2** 🟡🎨 **Appareils positionnés** sur le plan avec icônes. `👤 Ouijdane`
  *✅ Validation :* chaque appareil apparaît à sa place dans sa pièce. (37 appareils sur 37, en 2D comme en 3D)
- [x] **T4.3** 🔴🎨 **Interactivité + retour live** : cliquer un appareil le pilote ; son état se reflète (couleur/animation). `👤 Ouijdane`
  *✅ Validation :* allumer une lampe → son icône s'illumine sur le plan en direct. (clics simulés sur les 25 appareils pilotables, en 2D et en 3D, + synchro 3D → 2D : 219 vérifications OK ; la lampe éclaire aussi le sol de sa pièce, le volet descend, la serrure passe au rouge)
- [x] **T4.4** 🟡🎨 **Visualisation des capteurs** (zone chaude/froide, mouvement détecté). `👤 Ouijdane`
  *✅ Validation :* le plan réagit visuellement aux mesures de la simulation. (présence et fumée signalées en 2D et en 3D : 8 vérifications OK ; calque thermique chaud/froid et jour/nuit vérifiés sur captures d'écran)

## Phase 5 — Scénarios 🧠🎨 ✅ TERMINÉE
> But : grouper des actions et les lancer en un clic.

- [x] **T5.1** 🟢🧠 Modèle **`Scenario`** = liste d'**`Action`** (pattern *Command*). `👤 Samia`
  *✅ Validation :* un scénario stocke plusieurs actions. (actions sur un appareil, sur une pièce ou toute la maison, réglage d'un niveau ou d'une consigne ; un scénario est lui-même une `Action`, réutilisable par les règles de la phase 6)
- [x] **T5.2** 🟡🧠 **Exécution** d'un scénario (applique toutes ses actions). `👤 Samia`
  *✅ Validation :* activer « Bonne nuit » éteint tout ce qui doit l'être. (lampes éteintes, volets fermés, porte verrouillée, alarme armée, thermostat à 18 °C, le réfrigérateur reste branché ; une action en échec n'empêche pas les suivantes)
- [x] **T5.3** 🟡🎨 **UI Scénarios** : liste + bouton « Activer » + créateur de scénario. `👤 Samia`
  *✅ Validation :* on crée et on active un scénario depuis l'interface. (4 scénarios d'exemple ; le créateur propose seulement les actions possibles pour la cible choisie ; nom vide, doublon ou scénario sans action refusés)
- [x] **T5.4** 🟡🧠 **Scénarios programmés** (déclenchés à une heure). `👤 Samia`
  *✅ Validation :* un scénario se lance à l'heure simulée prévue. (« Bonjour » à 7 h, « Bonne nuit » à 23 h ; fonctionne aussi à ×3600 et au passage de minuit ; un interrupteur suspend la programmation)

## Phase 6 — Règles d'automatisation 🧠🤖 — ✅ TERMINÉE
> But : la maison réagit toute seule (le vrai « connecté »).

- [x] **T6.1** 🟡🧠 Modèle **`Regle`** : `Condition → Action`, avec combinaisons **ET / OU**. `👤 Ouijdane`
  *✅ Validation :* une règle « SI … ALORS … » est représentable en objet. (classe `Regle` = une `Condition` + une `Action` de la phase 5 : un appareil, une pièce, toute la maison ou même un scénario ; combinaisons ET / OU / NON (pattern *Composite*) ; la règle agit quand sa condition **devient** vraie, pas en boucle)
- [x] **T6.2** 🟡🧠 **Conditions** : seuil de capteur, heure, état d'appareil, mouvement (pattern *Strategy*). `👤 Ouijdane`
  *✅ Validation :* chaque type de condition s'évalue correctement. (package `regle.condition` : seuil, plage horaire, état, détection mouvement/ouverture/fumée, et « depuis 10 min » (pattern *Décorateur*) ; 517 vérifications OK, dont 24 h de vraie simulation)
- [x] **T6.3** 🔴🤖 **Moteur de règles** branché sur l'EventBus (réaction automatique). `👤 Ouijdane`
  *✅ Validation :* « SI mouvement la nuit ALORS lampe couloir » s'exécute **tout seul** pendant la simulation. (`MoteurRegles` abonné à l'horloge juste après la simulation ; 5 règles d'exemple ; sur 48 h simulées, « Lumière de nuit » allume la lampe du couloir une quinzaine de fois, toujours la nuit et sur un mouvement, et « Extinction du couloir » l'éteint après 10 min sans personne ; 134 vérifications OK)
- [x] **T6.4** 🟡🎨 **UI Règles** : liste SI/ALORS + activer/désactiver + créateur. `👤 Ouijdane`
  *✅ Validation :* on crée une règle depuis l'UI et on la voit agir. (une carte par règle avec interrupteur et priorité ; créateur avec aperçu en direct ; journal de l'activité récente ; une règle créée agit tout de suite si sa condition est déjà vraie ; clics simulés : 49 vérifications OK)
- [x] **T6.5** 🟡🧠 **Conflits & anti-rebond** (priorités + cooldown). `👤 Ouijdane`
  *✅ Validation :* pas de clignotement incohérent quand deux règles se contredisent. (priorités Basse / Normale / Haute + délai d'anti-rebond : la règle qui agit réserve ses appareils pendant ce délai, et une règle aussi ou moins prioritaire attend (carte « en attente » en orange) ; lampe disputée pendant 1 h : 60 changements sans anti-rebond, 12 avec ; une règle « Haute » (sécurité) passe toujours)

## Phase 7 — Consommation & analyse 🎨🧠 — ✅ TERMINÉE
> But : visualiser et chiffrer la consommation.

- [x] **T7.1** 🟡🧠 **Historique de consommation** (enregistrements horodatés par appareil). `👤 Samia`
  *✅ Validation :* l'historique se remplit pendant la simulation. (`HistoriqueConsommation` abonné à l'horloge juste après le moteur : énergie de chaque appareil par créneau de 5 min ; à ×3600, l'heure écoulée est répartie sur ses 12 créneaux ; total de l'historique = compteurs du moteur)
- [x] **T7.2** 🟡🎨 **Graphique courbe** (conso dans le temps) — JavaFX LineChart. `👤 Samia`
  *✅ Validation :* la courbe s'affiche et évolue. (puissance moyenne en kW, 72 points au plus : pas de 5 min sur une heure, 30 min sur une journée, 3 h sur 7 jours ; mise à jour à chaque battement quand l'écran est affiché)
- [x] **T7.3** 🟡🎨 **Camembert par pièce** + **barres par appareil**. `👤 Samia`
  *✅ Validation :* les répartitions reflètent la réalité de la simulation. (chaque pièce = puissance réelle × durée, veille des capteurs comprise ; pièces sous 2 % regroupées dans « Autres » ; 8 appareils les plus gourmands, le premier en haut)
- [x] **T7.4** 🟢🧠 **Sélecteur de période** + **coût estimé** (kWh × prix). `👤 Samia`
  *✅ Validation :* le coût affiché correspond au calcul. (dernière heure, aujourd'hui, 24 h, 7 jours, depuis le début ; carte « Détail du coût » : kWh × prix = MAD, ligne par ligne ; le tableau de bord utilise le même calcul)
- [x] **T7.5** 🟡🧠 **Tarif heures pleines / creuses** (le coût varie selon l'heure). `👤 Samia`
  *✅ Validation :* la même conso coûte plus cher en heures pleines. (pattern *Strategy* : `TarifUnique` / `TarifHeuresCreuses`, réglés dans `application.properties` (1.20 / 0.80 MAD, creuses de 22 h à 6 h) ; même radiateur 1 h : 2.41 MAD à 14 h contre 1.61 MAD à 23 h)

## Phase 8 — IA analytique (locale, en Java) 🤖 — ✅ TERMINÉE
> But : de l'intelligence utile, exécutée dans l'app (interfaces prêtes à être industrialisées en MLOps plus tard).

- [x] **T8.1** 🟢🤖 **Interfaces IA** communes (`Predicteur`, `DetecteurAnomalie`, `Recommandeur`) — pattern *Strategy*. `👤 Ouijdane`
  *✅ Validation :* interfaces définies, remplaçables (local ↔ distant). (package `ia` : les trois interfaces n'échangent que des données simples (records `SerieTemporelle`, `Anomalie`, `ProfilConsommation`, `Recommandation`) ; la façade `ServiceIA` (pattern *Façade*) change de modèle à chaud (`setPredicteur`…), et l'écran « Analyses IA » le fait avec deux listes déroulantes ; test : un faux modèle « distant » qui fait l'aller-retour des données en texte, comme une API REST, remplace le modèle local sans rien changer d'autre, et une panne du service donne un message clair)
- [x] **T8.2** 🟡🤖 **Recommandations** d'économie d'énergie (heuristiques sur la conso). `👤 Ouijdane`
  *✅ Validation :* l'app propose au moins 3 conseils pertinents. (`RecommandeurHeuristique` : 6 règles d'expert (appareil gourmand, tarif, lampe allumée en plein jour, chauffage et clim en même temps, volets ouverts pendant que la clim tourne, appareil dans une pièce vide) ; chaque conseil est chiffré en kWh et MAD par mois et, si possible, s'applique en un clic (« Éteindre », « Fermer », « Choisir ce tarif ») ; après 2 à 3 jours simulés : 4 à 5 conseils (la clim fait 62 à 94 % de la conso, lampe de la cuisine allumée en plein jour, fermer les volets du salon, passer en heures creuses : −8 %) ; un conseil suivi disparaît)
- [x] **T8.3** 🟡🤖 **Détection d'anomalies** (score-Z / IQR sur l'historique). `👤 Ouijdane`
  *✅ Validation :* un pic de conso injecté est bien signalé. (`DetecteurScoreZ` et `DetecteurIQR` (pattern *Patron de méthode*) : chaque heure est comparée aux mêmes heures (± 1 h) des 7 jours précédents, donc la clim de tous les après-midi n'est pas une anomalie ; 3 radiateurs allumés 1 h l'après-midi → 1 épisode « forte » (7.42 kWh au lieu de 1.52) et les 3 radiateurs désignés comme causes ; aucune fausse alerte sur 4 jours à ×60 ni sur 8 jours à ×3600 ; bouton « Tester la détection » : un pic de +3 kWh ajouté à une copie des données est signalé (score z = 30))
- [x] **T8.4** 🔴🤖 **Prédiction de consommation** (moyenne mobile / régression) + métriques (MAE/RMSE). `👤 Ouijdane`
  *✅ Validation :* l'app prédit la conso du lendemain et affiche son erreur. (4 modèles : moyenne mobile sur 7 j, « comme la veille » (modèle naïf de référence), régression linéaire (tendance + cycle de 24 h par moindres carrés) et un modèle automatique qui garde le plus précis ; erreur MAE / RMSE mesurée en cachant la dernière journée ; les heures anormales sont remplacées par leur valeur habituelle avant l'apprentissage, pour qu'un accident ne soit pas recopié le lendemain ; sur les essais, la prévision du lendemain s'écarte de 1 à 5 % du réel (par ex. 8.52 kWh prévus pour 8.94 kWh) ; graphique réel + prévu jusqu'à la fin de demain ; 87 vérifications OK)
- [x] **T8.5** 🔴🤖 **Suggestion de règles** à partir des habitudes observées. `👤 Ouijdane`
  *✅ Validation :* l'app propose au moins une règle pertinente à créer. (`JournalActivite` retient qui a changé chaque appareil (à la main, par une règle ou par un scénario) et les mouvements dans chaque pièce ; 3 stratégies : un geste refait à la main à la même heure au moins 2 jours → « Routine 19:00 — Allumer Lampe de bureau » ; une lampe allumée en plein jour → l'éteindre chaque matin à 9 h ; un appareil qui tourne dans une pièce vide → l'éteindre après 15 min sans mouvement ; « Créer la règle » l'ajoute au moteur, elle n'est plus suggérée, et on la voit agir : la lampe de bureau s'allume toute seule à 19 h ; clics simulés sur l'écran : 46 vérifications OK)

## Phase 9 — Agent IA conversationnel 🤖🎨 — ✅ TERMINÉE
> But : piloter la maison en langage naturel.

- [x] **T9.1** 🟡🤖 **Catalogue d'actions** que l'agent peut invoquer (allumer, activer scénario, interroger la conso…). `👤 Samia`
  *✅ Validation :* chaque action est appelable par code via un identifiant. (package `agent` : `CatalogueActions` (pattern *Registre*) range 14 outils `OutilAgent` sous un identifiant (`allumer`, `eteindre`, `ouvrir`, `fermer`, `verrouiller`, `deverrouiller`, `regler_niveau`, `regler_temperature`, `activer_scenario`, `lister_scenarios`, `etat_maison`, `lire_capteurs`, `consommation`, `conseils_economie`) ; `catalogue.executer("allumer", Map.of("piece", "Salon"))` agit vraiment, en réutilisant les commandes de la phase 5 (`ActionAppareil`…) ; chaque outil décrit ses paramètres (texte, choix, nombre min/max) ; un identifiant inconnu ou un argument faux donne un échec expliqué, jamais une exception)
- [x] **T9.2** 🟡🤖 **Parseur d'intentions local** (hors-ligne, par mots-clés) — le *fallback*. `👤 Samia`
  *✅ Validation :* « allume le salon » exécute réellement l'action. (`InterpreteurLocal` : sans accents ni majuscules, verbes (allume, éteins, ferme, règle, monte…), pièces, appareils, familles et nombres (« à 40 % », « 22 degrés ») ; plusieurs ordres dans une phrase (« éteins le salon et ferme les volets ») ; ressentis (« il fait sombre », « j'ai froid ») ; mémoire de la pièce et questions de précision (« Dans quelle pièce ? » → « dans le bureau ») ; résultat = interface scellée `Comprehension` (Plan, Question, Reponse, Incompris) ; l'assistant local sert aussi de repli quand Claude ne répond pas ; 51 vérifications OK)
- [x] **T9.3** 🔴🤖 *(option)* **Intégration d'un LLM** (API Claude) avec *function calling*. `👤 Samia`
  *✅ Validation :* une phrase libre (« il fait sombre ici ») déclenche la bonne action. (`AgentClaude` avec le SDK Java officiel d'Anthropic (modèle `claude-opus-5-5`) : les 14 outils du catalogue sont décrits à Claude en schéma JSON, Claude choisit l'outil, l'app l'exécute et lui renvoie le résultat (erreur comprise) ; mémoire de la conversation ; la clé vient de la variable `ANTHROPIC_API_KEY`, jamais du code ; patterns *Strategy* (`Agent` : local ou Claude), *Décorateur* (`AgentAvecRepli` : si Claude est injoignable, l'assistant local répond) et *Façade* (`Assistant`, 3 modes : automatique, local, Claude) ; testé sur un faux serveur qui imite l'API : « il fait sombre dans le bureau » → `allumer(piece = Bureau)` et la lampe s'allume ; 18 vérifications OK)
- [x] **T9.4** 🟡🎨 **UI Chat** : zone de conversation + historique des échanges. `👤 Samia`
  *✅ Validation :* on dialogue et la maison réagit visiblement. (écran « Assistant IA » : bulles de discussion, liste des actions faites (✓ réussie, ✗ impossible), badge du moteur (Claude ou local), 6 suggestions en un clic, choix du moteur, « Nouvelle conversation » ; la réponse est calculée sur un fil séparé, donc l'interface ne se fige pas ; « Allume le salon » allume le plafonnier et le lampadaire, et le tableau de bord le montre ; clics simulés : 20 vérifications OK)
- [x] **T9.5** 🔴🤖 **Agent multi-étapes** : « prépare la maison pour la nuit » → enchaîne plusieurs actions. `👤 Samia`
  *✅ Validation :* une seule phrase déclenche une séquence d'actions cohérente. (enum `Routine` (nuit, départ, retour, réveil) : chaque routine regarde l'état de la maison puis planifie ses étapes ; « prépare la maison pour la nuit » → 10 étapes : lumières éteintes, clim, prises et ventilation éteintes (pas le frigo), volets fermés, porte verrouillée, alarme, thermostat à 19 °C, avec un avertissement si une fenêtre est ouverte ; avec Claude, la même phrase donne une boucle d'outils : il lit l'état de la maison, puis lance plusieurs actions d'un coup)

## Phase 10 — Industrialisation DevOps 🔧 — ✅ TERMINÉE
> But : livrer comme un pro (tests, qualité, installeur, releases).

- [x] **T10.1** 🟡🔧 **Tests unitaires** (JUnit 5 + Mockito) sur le domaine, la simulation, les règles. `👤 Ouijdane`
  *✅ Validation :* `mvn test` est vert, les cas clés sont couverts. (`src/test/java` : **87 tests verts** (`mvnw test`) ; domaine (états, bornes, Composite, fabrique testée pour les 17 types, maison de démo), actions (Commande, zones), simulation (énergie = puissance × durée, capteurs dans leurs bornes), règles (heures qui passent minuit, seuils, ET/OU/NON, « depuis » ; moteur : front montant, anti-rebond, priorités et réservations, action en échec), scénarios, historique et tarifs heures creuses, IA (prévision, choix automatique du modèle, détection d'un pic, façade `ServiceIA` sur 5 jours simulés) et assistant local ; **Mockito** simule les abonnés du bus, les conditions, les actions et le bus (`verify`, `InOrder`, `ArgumentCaptor`) ; tests paramétrés (`@ParameterizedTest`) ; le **Maven Wrapper** (`mvnw` / `mvnw.cmd`) permet de tout lancer sans installer Maven)
- [x] **T10.2** 🟡🔧 **Tests d'interface** (TestFX) sur les actions clés (allumer, scénario). `👤 Ouijdane`
  *✅ Validation :* au moins un test UI passe en CI. (`InterfaceTest` : un robot TestFX ouvre la vraie fenêtre, clique sur « Pièces & Appareils » puis sur l'interrupteur de la lampe de l'entrée (elle s'allume, puis s'éteint), et sur « ▶ Activer » du scénario « Bonne nuit » (lampes éteintes, volets fermés, porte verrouillée) ; sans écran grâce à **Monocle** (écran virtuel), donc en CI ; vérifié sous Windows et sous Linux (conteneur Java 21) ; `-Dtestfx.headless=false` pour voir le robot travailler)
- [x] **T10.3** 🟡🔧 **CI complète** : build + tests + **couverture (JaCoCo)** à chaque PR. `👤 Ouijdane`
  *✅ Validation :* le rapport de couverture est généré automatiquement. (`.github/workflows/build.yml` : à chaque push et Pull Request, `mvnw verify` compile, lance les 87 tests (dont TestFX) et produit le rapport **JaCoCo** ; le tableau de couverture par paquet s'affiche dans le résumé du build et le rapport HTML est téléchargeable (artefact `rapport-couverture`), avec les résultats des tests et de l'analyse)
- [x] **T10.4** 🟡🔧 **Qualité du code** : Checkstyle/SpotBugs (ou SonarCloud). `👤 Ouijdane`
  *✅ Validation :* l'analyse tourne en CI et ne remonte pas d'erreur bloquante. (**Checkstyle** (`config/checkstyle.xml`) : les vrais problèmes bloquent (equals sans hashCode, `==` entre chaînes, import inutile, `switch` qui « tombe »…), les conventions sont signalées ; **0 violation bloquante**. **SpotBugs** (effort max, seuil « haute priorité ») : **0 bug** ; une seule exclusion justifiée dans `config/spotbugs-exclusions.xml` (un `Random` à graine fixe, voulu pour dessiner les livres de la bibliothèque toujours pareil). Les deux tournent dans `mvnw verify`, donc en CI)
- [x] **T10.5** 🔴🔧 **Packaging natif** avec `jpackage` → installeur **.exe / .msi**. `👤 Ouijdane`
  *✅ Validation :* l'installeur produit lance l'app sans Java préinstallé. (`outils/creer-installeur.ps1` : profil Maven `installeur` (jar + dépendances) puis `jpackage` avec un Java réduit embarqué (`java.se` + crypto, certificats Windows, formats français) ; `-Type app-image` donne `MaisonConnectee.exe` : lancé **sans Java dans le PATH ni JAVA_HOME**, la fenêtre s'ouvre ; `-Type msi` donne l'installeur (menu Démarrer, raccourci bureau, installation sans droits administrateur, mise à jour des versions suivantes), fabriqué dans la CI Windows avec WiX 3.14)
- [x] **T10.6** 🟡🔧 **Release versionnée** (tag `v1.0.0` → GitHub Release avec l'installeur). `👤 Ouijdane`
  *✅ Validation :* une release téléchargeable existe sur GitHub. (`.github/workflows/release.yml` : pousser le tag `v1.0.0` lance, sous Windows, les tests, la fabrication du `.msi` puis la création de la **Release « Maison Connectée v1.0.0 »** avec l'installeur attaché et les notes générées ; version du projet passée à `1.0.0` ; pour une version suivante : `git tag v1.1.0` puis `git push origin v1.1.0`)

## Phase 11 — Finition 🎨🧠 — ✅ TERMINÉE
> But : persistance, langues, confort, documentation.

- [x] **T11.1** 🟡🧠 **Persistance** (JSON ou SQLite) : sauvegarde/chargement de tout l'état (*Repository*). `👤 Samia`
  *✅ Validation :* fermer puis rouvrir l'app conserve appareils, scénarios, règles, historique. (package `persistance` : interface `DepotEtat` (pattern *Dépôt*) avec `DepotJson` (Jackson, fichier `~/.maison-connectee/sauvegarde.json`) et `DepotMemoire` (tests) ; l'état est copié dans des *records* `EtatSauvegarde` (DTO) par `ConvertisseurEtat`, et les actions et conditions par des interfaces scellées (`ActionSauvee`, `ConditionSauvee`) dont le `switch` est vérifié complet par le compilateur ; sont sauvegardés : pièces et appareils (état, niveau, consigne, verrou, mesures, énergie), scénarios (et programmation), règles (priorité, anti-rebond, activée, statistiques), historique de consommation, heure simulée et préférences (thème, langue, tarif, vitesse, mode de l'assistant) ; sauvegarde automatique toutes les 2 min et à la fermeture, écriture atomique (fichier temporaire puis renommage) ; un fichier abîmé est gardé en `.illisible` et l'app repart de la démo ; rechargement tolérant (une action impossible donne un avertissement, pas un échec) ; carte « Sauvegarde » dans les Réglages (fichier, dernière sauvegarde, « Sauvegarder maintenant », « Recommencer » avec confirmation) ; `PersistanceTest` : 10 tests ; dans la vraie fenêtre : fermer puis rouvrir garde les 37 appareils, les scénarios (dont un ajouté), les règles, 624 créneaux d'historique, l'heure et la langue)
- [x] **T11.2** 🟡🎨 **Internationalisation (i18n)** FR / EN / AR. `👤 Samia`
  *✅ Validation :* changer la langue traduit toute l'interface. (package `i18n` : `Langue` (fr, en, ar) et `Messages` ; 374 textes par langue dans `i18n/messages.properties` (français, référence), `messages_en.properties` et `messages_ar.properties` ; les FXML utilisent `%clé` ; `Libelles` traduit les objets du domaine (types, opérations, conditions, actions, règles, tarifs, périodes…) ; choisir une langue dans les Réglages reconstruit toute l'interface sans toucher à la maison, et les anciens écrans arrêtent d'écouter le bus (`Abonnement`, `GroupeAbonnements`) ; l'**arabe** retourne l'interface de droite à gauche, sauf le plan de la maison ; la langue est sauvegardée ; `MessagesTest` vérifie que EN et AR ont exactement les mêmes clés et les mêmes `{0}` que le français (il a trouvé une clé oubliée) ; restent en français, par choix : les noms donnés par l'utilisateur et les phrases produites par le domaine (explications de l'IA, réponses de l'assistant local))
- [x] **T11.3** 🟢🎨 **Notifications / toasts** (anomalie détectée, règle déclenchée). `👤 Samia`
  *✅ Validation :* un toast s'affiche lors d'un événement important. (`Notificateur` (abonné au bus, pattern *Observateur*) : toasts en bas à droite pour une **règle déclenchée** (ou en échec), un **scénario programmé** lancé tout seul et une **anomalie de consommation** (`SurveillanceAnomalies` analyse chaque heure simulée et publie `AnomalieDetecteeEvenement` une seule fois par anomalie) ; aussi au démarrage (maison rechargée, sauvegarde illisible) ; 4 genres (info, succès, alerte, erreur), 4 au maximum à l'écran, disparition après 6 s sauf si la souris est dessus, un clic ouvre l'écran concerné ; `SurveillanceAnomaliesTest` (Mockito) et vérifications dans la vraie fenêtre)
- [x] **T11.4** 🟢🔧 **README** complet + captures d'écran + guide d'utilisation + schéma d'architecture. `👤 Samia`
  *✅ Validation :* un nouveau venu comprend et lance le projet grâce au README. (`README.md` : présentation, fonctionnalités par phase, 13 captures (`docs/captures/`, dont anglais et arabe), installation et lancement (`mvnw javafx:run`, IntelliJ, installeur), guide d'utilisation écran par écran, schéma d'architecture (Mermaid), rôle des packages, concepts POO et patrons, tests et CI, configuration, limites connues, équipe)

---

## Phase 12 — Conformité au cahier des charges 🗄🔐📄 — 🚧 EN COURS
> But : remplir **tout** le minimum commun demandé par le cahier des charges du module (sujet 20 — *Maison connectée*, JavaFX) : persistance JDBC sur une vraie base, authentification avec rôles, CRUD sur au moins 4 entités, recherche et filtres, export, diagrammes UML, MCD/MLD, script SQL, README avec comptes de test, 10 slides au maximum.
> Ce qui était déjà fait : Java 21 + JavaFX, règle métier non triviale (moteur de règles, tarif heures creuses), tableau de bord avec statistiques, gestion des erreurs, tests et CI.
> Rappel : chaque nouveau texte de l'interface a sa clé dans les **3 fichiers de langue** (FR / EN / AR, vérifié par `MessagesTest`), et chaque tâche ajoute ses tests.

- [x] **T12.1** 🔴🗄 **Base de données JDBC** : H2 intégrée par défaut, MySQL au choix (*DAO* + *Dépôt*). `👤 Samia`
  *✅ Validation :* l'application sauvegarde et recharge toute la maison dans une base relationnelle, H2 et MySQL. (package `persistance.bd` : `BaseDeDonnees` (connexion JDBC, création des tables au premier lancement), interface générique `Dao<T>` (CRUD) et classe abstraite `DaoJdbc<T>` (patron de méthode : chaque DAO donne sa table et `lire(ResultSet)`), un DAO et une entité `record` par table ; `DepotBaseDeDonnees` implémente `DepotEtat` : le reste de l'application n'a pas changé ; chaque sauvegarde est une **transaction** (annulée en entier si une écriture échoue) ; 9 tables : `maison`, `piece`, `appareil`, `scenario`, `regle`, `condition_regle` (arbre des conditions), `commande` (héritage une seule table), `commande_type`, `releve_consommation` ; clés étrangères, `ON DELETE CASCADE`, `UNIQUE`, `CHECK` (niveau 0–100 %, énergie ≥ 0) ; choix par `sauvegarde.type` et `bd.url` ; mot de passe par la variable d'environnement `MAISON_BD_MOTDEPASSE`, jamais dans le dépôt ; tests : `DepotBaseDeDonneesTest` (la maison relue est **égale** à celle enregistrée, transaction annulée, base injoignable…) et `DaoTest` (CRUD + contraintes) sur H2, et les **mêmes tests sur MySQL 8** par héritage (`DepotMySqlTest`, `DaoMySqlTest`, lancés avec `-Dmysql=true`) : 40/40 verts ; vrai lancement sur MySQL : la maison est enregistrée puis relue sans avertissement)
- [x] **T12.2** 🟢🗄 **Scripts SQL** : création de la base et données de démonstration. `👤 Samia`
  *✅ Validation :* les scripts s'exécutent dans MySQL Workbench sans erreur. (`src/main/resources/sql/schema.sql` (les tables, aussi utilisé par l'application) ; `sql/creer-base-mysql.sql` (bases `maison_connectee` et `maison_connectee_test`, utilisateur `maison`) ; `sql/donnees-demo.sql` : la maison de démonstration après **54 h simulées** par le vrai moteur (8 pièces, 37 appareils, 4 scénarios, 5 règles, 9 792 relevés de consommation), relançable, compatible MySQL et H2 ; un test vérifie qu'il se charge et que la maison se reconstruit sans avertissement)
- [ ] **T12.3** 🔴🔐 **Authentification** : tables `utilisateur` et `role`, **2 rôles** (ADMINISTRATEUR, HABITANT), mots de passe **hachés** (PBKDF2 + sel), écran de connexion avant la fenêtre principale. `👤 Ouijdane`
  *✅ Validation :* on ne peut pas entrer sans compte valide ; aucun mot de passe en clair dans la base ; les comptes de test sont créés au premier lancement ; `InterfaceTest` se connecte avant de cliquer.
- [ ] **T12.4** 🟡🔐 **Contrôle d'accès selon le rôle**. `👤 Ouijdane`
  *✅ Validation :* l'habitant pilote la maison mais ne voit pas l'Administration et ne peut rien supprimer ; l'administrateur a tout ; le refus est aussi vérifié côté service (pas seulement des boutons cachés).
- [ ] **T12.5** 🔴🎨 **Écran Administration — CRUD** des **pièces**, des **appareils** et des **utilisateurs** (créer, lister, modifier, supprimer). `👤 Ouijdane`
  *✅ Validation :* les 3 CRUD marchent et sont enregistrés en base ; les erreurs sont expliquées (nom déjà pris, pièce non vide, dernier administrateur…) ; confirmation avant suppression.
- [ ] **T12.6** 🟡🎨 **Modifier** un scénario et une règle existants (aujourd'hui : créer et supprimer seulement). `👤 Ouijdane`
  *✅ Validation :* le créateur s'ouvre prérempli ; avec T12.5, on a un **CRUD complet sur 5 entités** (pièces, appareils, utilisateurs, scénarios, règles).
- [ ] **T12.7** 🟡🎨 **Recherche et filtres** des appareils (nom, pièce, type, allumé / éteint). `👤 Samia`
  *✅ Validation :* la liste se filtre pendant la saisie ; filtres combinables ; « aucun résultat » affiché proprement.
- [ ] **T12.8** 🟡🗄 **Export CSV** de la consommation (période choisie) et de la liste des appareils. `👤 Samia`
  *✅ Validation :* le fichier choisi s'ouvre dans Excel avec les accents corrects (UTF-8 avec BOM, `;` comme séparateur) ; tests du contenu.
- [ ] **T12.9** 🟡📄 **Diagramme de cas d'utilisation** et **diagramme de classes** (UML). `👤 Ouijdane`
  *✅ Validation :* les deux diagrammes sont dans `docs/` et dans le README ; les acteurs Administrateur et Habitant apparaissent.
- [ ] **T12.10** 🟢📄 **MCD / MLD** de la base (*reverse engineering* dans MySQL Workbench). `👤 Samia`
  *✅ Validation :* le schéma de la base (avec les tables d'utilisateurs de T12.3) est dans `docs/` et expliqué dans le README.
- [ ] **T12.11** 🟢📄 **README final** : comptes de test, rôles, captures des nouveaux écrans ; section « Reste à faire » vidée. `👤 Samia`
  *✅ Validation :* un nouveau venu installe, lance et se connecte avec un compte de test grâce au README.
- [ ] **T12.12** 🟡📄 **Présentation : 10 slides au maximum** (problème, architecture, POO, base de données, démo, tests, bilan). `👤 Samia & Ouijdane`
  *✅ Validation :* 10 slides ou moins ; chacune présente sa partie.

---

## 📈 Suivi des jalons (milestones)

- [x] **Jalon 1 — Fondations** : Phases 0 + 1 (la maison existe en POO)
- [x] **Jalon 2 — Maison vivante** : Phases 2 + 3 (simulation + on pilote depuis l'UI)
- [x] **Jalon 3 — Connectée & visuelle** : Phases 4 + 5 + 6 (jumeau + scénarios + règles auto)
- [x] **Jalon 4 — Intelligente** : Phases 7 + 8 + 9 (conso + IA + agent)
- [x] **Jalon 5 — Pro / livrable** : Phases 10 + 11 (DevOps + finition)
- [ ] **Jalon 6 — Conforme au cahier des charges** : Phase 12 (base de données, authentification, CRUD, export, diagrammes, slides)

---

*Astuce : à chaque tâche finie, on coche `[x]`, on commit ce fichier aussi, et on avance. 🚀*
