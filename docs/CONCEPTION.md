# 📐 Dossier de conception — Maison Connectée

Ce dossier rassemble les livrables de conception demandés par le cahier des charges :
le **diagramme de cas d'utilisation**, le **diagramme de classes**, le **modèle conceptuel
(MCD)** et le **modèle logique (MLD)** de la base de données.
Le script SQL correspondant est [`src/main/resources/sql/schema.sql`](../src/main/resources/sql/schema.sql)
(création des tables) et [`sql/donnees-demo.sql`](../sql/donnees-demo.sql) (données de démonstration).

> Les diagrammes sont écrits en **Mermaid** : GitHub les affiche directement. Pour les
> exporter en image : <https://mermaid.live> (coller le bloc, puis *Actions → PNG/SVG*).

---

## 1. Diagramme de cas d'utilisation

Deux acteurs humains, un par rôle. L'**Administrateur** hérite de tout ce que fait
l'**Habitant** (flèche de généralisation), et a en plus l'administration. L'**horloge simulée**
est un acteur secondaire : c'est elle qui déclenche les scénarios programmés et les règles.

```mermaid
flowchart LR
    H(["👤 Habitant"])
    A(["👤 Administrateur"])
    T(["⏱ Horloge simulée"])
    A -. "généralisation" .-> H

    subgraph S["Système : Maison Connectée"]
        UC0(("Se connecter / se déconnecter"))
        UC1(("Piloter un appareil"))
        UC2(("Rechercher et filtrer les appareils"))
        UC3(("Consulter le tableau de bord<br/>et les statistiques"))
        UC4(("Consulter la consommation<br/>et l'exporter en CSV"))
        UC5(("Lancer un scénario"))
        UC6(("Créer / modifier un scénario"))
        UC7(("Créer une règle d'automatisation"))
        UC8(("Utiliser l'assistant IA"))
        UC9(("Supprimer un scénario / une règle"))
        UC10(("Gérer les pièces (CRUD)"))
        UC11(("Gérer les appareils (CRUD)"))
        UC12(("Gérer les comptes (CRUD)"))
        UC13(("Réinitialiser la maison"))
        UC14(("Déclencher les scénarios programmés<br/>et les règles"))
    end

    H --- UC0 & UC1 & UC2 & UC3 & UC4 & UC5 & UC6 & UC7 & UC8
    A --- UC9 & UC10 & UC11 & UC12 & UC13
    T --- UC14
    UC1 -. "«include» UC0" .-> UC0
    UC10 -. "«include» UC0" .-> UC0
```

| Cas d'utilisation | Habitant | Administrateur | Permission vérifiée |
|---|:-:|:-:|---|
| Se connecter, piloter, rechercher, consulter, exporter, lancer un scénario, assistant | ✅ | ✅ | `PILOTER` |
| Créer un scénario ou une règle | ✅ | ✅ | `CREER` |
| Modifier un scénario | ✅ | ✅ | `MODIFIER` |
| Supprimer un scénario ou une règle | ❌ | ✅ | `SUPPRIMER` |
| CRUD des pièces, des appareils et des comptes (écran *Administration*) | ❌ | ✅ | `ADMINISTRER` |
| Effacer la sauvegarde et repartir de la démonstration | ❌ | ✅ | `REINITIALISER` |

Le refus est vérifié **deux fois** : l'écran cache le bouton, et la couche service lève
`AccesRefuseException` si l'opération est appelée quand même.

---

## 2. Diagramme de classes

### 2.1 Le domaine (la maison et ce qui la fait vivre)

```mermaid
classDiagram
    direction TB
    class ElementMaison {
        <<interface>>
        +getNom() String
        +getAppareils() List~Appareil~
        +getPuissanceActuelle() double
    }
    class Conteneur~E~ {
        <<abstract>>
        -nom : String
        -elements : List~E~
    }
    class Maison {
        +ajouterPiece(Piece) Piece
        +retirerPiece(Piece) boolean
        +trouverAppareil(int) Optional~Appareil~
    }
    class Piece {
        +ajouter(Appareil) Appareil
        +retirer(Appareil) boolean
    }
    class Appareil {
        <<abstract>>
        -id : int
        -nom : String
        -etat : EtatAppareil
        -energieConsommee : double
        +getType()* TypeAppareil
    }
    class Actionneur
    <<abstract>> Actionneur
    class ActionneurReglable
    <<abstract>> ActionneurReglable
    class Capteur~T~
    <<abstract>> Capteur
    class CapteurNumerique
    <<abstract>> CapteurNumerique
    class CapteurBinaire
    <<abstract>> CapteurBinaire
    class Allumable
    <<interface>> Allumable
    class Variable
    <<interface>> Variable
    class Reglable
    <<interface>> Reglable
    class Mesurable~T~
    <<interface>> Mesurable
    class Lampe
    class Thermostat
    class Volet
    class CapteurTemperature
    class CapteurMouvement
    class AppareilFactory {
        +creer(TypeAppareil, String) Appareil
    }

    ElementMaison <|.. Conteneur
    ElementMaison <|.. Appareil
    Conteneur <|-- Maison
    Conteneur <|-- Piece
    Maison "1" o-- "*" Piece
    Piece "1" o-- "*" Appareil
    Appareil <|-- Actionneur
    Appareil <|-- Capteur
    Appareil <|-- Volet
    Actionneur <|-- Lampe
    Actionneur <|-- ActionneurReglable
    ActionneurReglable <|-- Thermostat
    Capteur <|-- CapteurNumerique
    Capteur <|-- CapteurBinaire
    CapteurNumerique <|-- CapteurTemperature
    CapteurBinaire <|-- CapteurMouvement
    Allumable <|.. Actionneur
    Variable <|.. Volet
    Reglable <|.. ActionneurReglable
    Mesurable <|.. Capteur
    AppareilFactory ..> Appareil : crée

    class Action {
        <<interface>>
        +executer()
        +getAppareilsVises() Set~Appareil~
    }
    class Scenario {
        -nom : String
        -programmation : Programmation
        +lancer() ResultatExecution
    }
    class Condition {
        <<interface>>
        +estVerifiee(LocalDateTime) boolean
    }
    class ConditionComposee
    <<abstract>> ConditionComposee
    class ConditionSeuil
    class ConditionDetection
    class ConditionHeure
    class Regle {
        -nom : String
        -priorite : Priorite
        -antiRebond : Duration
    }
    class MoteurRegles {
        +evaluer(LocalDateTime) List~Regle~
    }
    class GestionnaireScenarios {
        +ajouter(Scenario)
        +modifier(Scenario, Scenario)
        +supprimer(Scenario)
    }
    Action <|.. Scenario
    Action <|.. ActionAppareil
    Scenario "1" o-- "1..*" Action : actions
    Regle "1" --> "1" Condition : SI
    Regle "1" --> "1" Action : ALORS
    Condition <|.. ConditionComposee
    Condition <|.. ConditionSeuil
    Condition <|.. ConditionDetection
    Condition <|.. ConditionHeure
    ConditionComposee o-- "2..*" Condition
    MoteurRegles "1" o-- "*" Regle
    GestionnaireScenarios "1" o-- "*" Scenario
```

### 2.2 Les couches : présentation → service → accès aux données

```mermaid
classDiagram
    direction LR
    class ControleurConnexion
    class ControleurAdministration
    class ControleurPieces
    class ContexteApplication {
        -utilisateur : Utilisateur
        +peut(Permission) boolean
        +verifier(Permission)
    }
    class ServiceUtilisateurs {
        +connecter(String, String) Utilisateur
        +lister(Utilisateur) List~Utilisateur~
        +creer(...) Utilisateur
        +modifier(...) Utilisateur
        +supprimer(Utilisateur, int)
    }
    class ServiceAdministration {
        +creerPiece(String) Piece
        +renommerPiece(Piece, String)
        +supprimerPiece(Piece)
        +creerAppareil(Piece, TypeAppareil, String) Appareil
        +modifierAppareil(Appareil, String, Piece)
        +supprimerAppareil(Appareil)
    }
    class FiltreAppareils {
        <<record>>
        +test(Appareil) boolean
    }
    class ExportCsv {
        +consommation(...) String$
        +appareils(List) String$
    }
    class Utilisateur {
        <<record>>
        +id : int
        +identifiant : String
        +role : Role
        +peut(Permission) boolean
    }
    class Role {
        <<enumeration>>
        ADMINISTRATEUR
        HABITANT
    }
    class Permission {
        <<enumeration>>
        PILOTER
        CREER
        MODIFIER
        SUPPRIMER
        ADMINISTRER
        REINITIALISER
    }
    class HacheurMotDePasse {
        +hacher(String) String$
        +verifier(String, String) boolean$
    }
    class DepotEtat {
        <<interface>>
        +charger() Optional~EtatSauvegarde~
        +sauvegarder(EtatSauvegarde)
    }
    class DepotBaseDeDonnees
    class DepotJson
    class Dao~T~ {
        <<interface>>
        +trouverTous() List~T~
        +trouverParId(int) Optional~T~
        +inserer(T) int
        +modifier(T) boolean
        +supprimer(int) boolean
    }
    class DaoJdbc~T~
    <<abstract>> DaoJdbc
    class UtilisateurDao
    class PieceDao
    class AppareilDao
    class BaseDeDonnees {
        +ouvrir() Connection
        +initialiser()
    }

    ControleurConnexion --> ServiceUtilisateurs
    ControleurAdministration --> ServiceAdministration
    ControleurAdministration --> ServiceUtilisateurs
    ControleurAdministration ..> ExportCsv
    ControleurPieces ..> FiltreAppareils
    ControleurAdministration --> ContexteApplication
    ContexteApplication --> Utilisateur : session
    ServiceUtilisateurs ..> HacheurMotDePasse
    ServiceUtilisateurs --> UtilisateurDao
    Utilisateur --> Role
    Role --> "*" Permission
    DepotEtat <|.. DepotBaseDeDonnees
    DepotEtat <|.. DepotJson
    DepotBaseDeDonnees --> PieceDao
    DepotBaseDeDonnees --> AppareilDao
    Dao <|.. DaoJdbc
    DaoJdbc <|-- UtilisateurDao
    DaoJdbc <|-- PieceDao
    DaoJdbc <|-- AppareilDao
    UtilisateurDao --> BaseDeDonnees
    DepotBaseDeDonnees --> BaseDeDonnees
```

---

## 3. Modèle conceptuel des données (MCD)

Entités et associations, avec leurs cardinalités (notation Merise : *min,max* de chaque côté).

| Association | Entité A | Card. A | Card. B | Entité B | Sens |
|---|---|:-:|:-:|---|---|
| **contient** | PIÈCE | 0,n | 1,1 | APPAREIL | une pièce contient des appareils ; un appareil est dans une seule pièce |
| **relève** | APPAREIL | 0,n | 1,1 | RELEVÉ_CONSOMMATION | l'énergie d'un appareil, par créneau de 5 min |
| **se compose de** | SCÉNARIO | 1,n | 0,1 | COMMANDE | les actions d'un scénario, dans l'ordre |
| **déclenche** | RÈGLE | 1,1 | 0,1 | COMMANDE | la commande « ALORS » d'une règle |
| **porte sur** | RÈGLE | 1,n | 1,1 | CONDITION | l'arbre de conditions « SI » d'une règle |
| **regroupe** | CONDITION | 0,n | 0,1 | CONDITION | ET / OU / NON / DEPUIS contiennent des sous-conditions |
| **observe** | CONDITION | 0,1 | 0,n | APPAREIL | le capteur (ou l'appareil) lu par une condition simple |
| **commande** | COMMANDE | 0,1 | 0,n | APPAREIL / PIÈCE / SCÉNARIO | la cible d'une commande |
| **vise les types** | COMMANDE | 0,n | 1,1 | COMMANDE_TYPE | les types d'appareils d'une commande de zone |
| **a pour rôle** | UTILISATEUR | 1,1 | 0,n | RÔLE | chaque compte a exactement un rôle |

`MAISON` est une entité à une seule occurrence (la maison simulée et les préférences).

## 4. Modèle logique des données (MLD)

Notation : **clé primaire** en gras, `#clé étrangère`.

- **maison** (**id**, nom, version_format, instant_simule, origine_historique, enregistre_le, theme, langue, tarif, vitesse, mode_assistant)
- **piece** (**id**, nom *UNIQUE*, ordre)
- **appareil** (**id**, `#piece_id`, type, nom, allume, energie_kwh *≥ 0*, niveau *0–100*, consigne, verrouillee, mesure, detection, ordre)
- **scenario** (**id**, nom *UNIQUE*, heure, programme_actif, ordre)
- **regle** (**id**, nom, priorite *∈ {BASSE, NORMALE, HAUTE}*, anti_rebond_secondes *≥ 0*, active, declenchements, dernier_declenchement, ordre)
- **condition_regle** (**id**, `#regle_id`, `#parent_id`, ordre, type, `#appareil_id`, comparateur, seuil, attendue, etat, heure_debut, heure_fin, secondes)
- **commande** (**id**, `#scenario_id`, `#regle_id`, ordre, type, `#appareil_id`, `#piece_id`, operation, valeur, `#scenario_cible_id`)
- **commande_type** (**`#commande_id`, type**, ordre)
- **releve_consommation** (**debut, `#appareil_id`**, energie_kwh *> 0*)
- **role** (**code**, libelle)
- **utilisateur** (**id**, identifiant *UNIQUE*, nom_complet, `#role_code`, mot_de_passe *(empreinte PBKDF2)*, actif, echecs_connexion *≥ 0*, cree_le, derniere_connexion)

```mermaid
erDiagram
    PIECE ||--o{ APPAREIL : contient
    APPAREIL ||--o{ RELEVE_CONSOMMATION : "relève (ON DELETE CASCADE)"
    SCENARIO ||--o{ COMMANDE : "se compose de"
    REGLE ||--|| COMMANDE : déclenche
    REGLE ||--|{ CONDITION_REGLE : "porte sur"
    CONDITION_REGLE |o--o{ CONDITION_REGLE : regroupe
    APPAREIL |o--o{ CONDITION_REGLE : observe
    APPAREIL |o--o{ COMMANDE : "cible"
    PIECE |o--o{ COMMANDE : "cible (zone)"
    SCENARIO |o--o{ COMMANDE : "lance (scenario_cible)"
    COMMANDE ||--o{ COMMANDE_TYPE : "vise les types"
    ROLE ||--o{ UTILISATEUR : "a pour rôle"

    MAISON {
        int id PK
        varchar nom
        datetime instant_simule
        varchar theme
        varchar langue
    }
    PIECE {
        int id PK
        varchar nom UK
        int ordre
    }
    APPAREIL {
        int id PK
        int piece_id FK
        varchar type
        varchar nom
        boolean allume
        double energie_kwh
        int niveau
        double consigne
    }
    SCENARIO {
        int id PK
        varchar nom UK
        time heure
        boolean programme_actif
    }
    REGLE {
        int id PK
        varchar nom
        varchar priorite
        bigint anti_rebond_secondes
        boolean active
    }
    CONDITION_REGLE {
        int id PK
        int regle_id FK
        int parent_id FK
        varchar type
        int appareil_id FK
        double seuil
    }
    COMMANDE {
        int id PK
        int scenario_id FK
        int regle_id FK
        varchar type
        int appareil_id FK
        int piece_id FK
        int scenario_cible_id FK
    }
    COMMANDE_TYPE {
        int commande_id PK
        varchar type PK
    }
    RELEVE_CONSOMMATION {
        datetime debut PK
        int appareil_id PK
        double energie_kwh
    }
    ROLE {
        varchar code PK
        varchar libelle
    }
    UTILISATEUR {
        int id PK
        varchar identifiant UK
        varchar nom_complet
        varchar role_code FK
        varchar mot_de_passe
        boolean actif
        int echecs_connexion
    }
```

> **Reverse engineering dans MySQL Workbench** (pour obtenir le même schéma en image) :
> *Database → Reverse Engineer…*, choisir la connexion et la base `maison_connectee`, puis
> *File → Export → Export as PNG*.

---

## 5. Règles de gestion (règles métier)

| Règle | Où elle est vérifiée |
|---|---|
| Une règle « SI … ALORS … » a une **priorité** ; deux règles qui commandent le même appareil se départagent par priorité, et un **anti-rebond** empêche une règle de se redéclencher trop vite | `MoteurRegles` |
| Le coût dépend de l'heure : **heures pleines / heures creuses** | `TarifHeuresCreuses` |
| Mot de passe d'au moins 8 caractères, dont une lettre et un chiffre ; **haché PBKDF2 + sel** | `ServiceUtilisateurs`, `HacheurMotDePasse` |
| **5 échecs** de connexion de suite **bloquent** le compte ; seul un administrateur le débloque | `ServiceUtilisateurs.connecter` |
| Il reste toujours **au moins un administrateur actif** ; on ne supprime pas son propre compte | `ServiceUtilisateurs` |
| Noms uniques : pièces, appareils (dans la maison), scénarios, identifiants | services + contraintes `UNIQUE` |
| On ne supprime pas une **pièce non vide**, ni une pièce ou un **appareil utilisé** par un scénario ou une règle | `ServiceAdministration` |
| Supprimer un appareil supprime son **historique de consommation** | `ServiceAdministration`, `ON DELETE CASCADE` |
| Chaque sauvegarde est une **transaction** : tout est enregistré, ou rien | `DepotBaseDeDonnees` |
