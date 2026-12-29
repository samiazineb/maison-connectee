-- =====================================================================
--  Maison Connectée : création des tables (MySQL 8 et H2 en mode MySQL)
--
--  L'application exécute ce script à chaque démarrage : « IF NOT EXISTS »
--  ne crée que les tables qui manquent, les données ne sont jamais effacées.
--  On peut aussi l'exécuter à la main, par exemple dans MySQL Workbench.
--
--  Une seule maison par base. Ses appareils sont rangés par pièce ; les
--  scénarios et les règles contiennent des commandes (patron Commande) ;
--  les conditions d'une règle forment un arbre (ET / OU / NON / DEPUIS).
-- =====================================================================

-- La maison et les préférences de l'utilisateur (une seule ligne, id = 1)
CREATE TABLE IF NOT EXISTS maison (
    id                  INT          NOT NULL PRIMARY KEY,
    nom                 VARCHAR(100) NOT NULL,
    version_format      INT          NOT NULL,
    instant_simule      DATETIME(6)     NOT NULL,
    origine_historique  DATETIME(6)     NOT NULL,
    enregistre_le       DATETIME(6)     NOT NULL,
    theme               VARCHAR(10),
    langue              VARCHAR(5),
    tarif               VARCHAR(60),
    vitesse             INT,
    mode_assistant      VARCHAR(20)
);

-- Les pièces, dans l'ordre d'affichage
CREATE TABLE IF NOT EXISTS piece (
    id     INT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nom    VARCHAR(100) NOT NULL,
    ordre  INT          NOT NULL,
    CONSTRAINT uq_piece_nom UNIQUE (nom)
);

-- Les appareils. Les colonnes facultatives dépendent du type :
-- niveau (lampe à variateur, volet, ventilateur), consigne (thermostat, clim, chauffage),
-- verrouillee (serrure), mesure (capteurs de mesure), detection (capteurs de détection).
CREATE TABLE IF NOT EXISTS appareil (
    id           INT          NOT NULL PRIMARY KEY,
    piece_id     INT          NOT NULL,
    type         VARCHAR(30)  NOT NULL,
    nom          VARCHAR(100) NOT NULL,
    allume       BOOLEAN      NOT NULL,
    energie_kwh  DOUBLE       NOT NULL,
    niveau       INT,
    consigne     DOUBLE,
    verrouillee  BOOLEAN,
    mesure       DOUBLE,
    detection    BOOLEAN,
    ordre        INT          NOT NULL,
    CONSTRAINT fk_appareil_piece FOREIGN KEY (piece_id) REFERENCES piece (id) ON DELETE CASCADE,
    CONSTRAINT ck_appareil_energie CHECK (energie_kwh >= 0),
    CONSTRAINT ck_appareil_niveau CHECK (niveau IS NULL OR niveau BETWEEN 0 AND 100)
);

-- Les scénarios ; « heure » est remplie pour un scénario programmé chaque jour
CREATE TABLE IF NOT EXISTS scenario (
    id               INT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nom              VARCHAR(100) NOT NULL,
    heure            TIME,
    programme_actif  BOOLEAN,
    ordre            INT          NOT NULL,
    CONSTRAINT uq_scenario_nom UNIQUE (nom)
);

-- Les règles d'automatisation « SI condition ALORS commande »
CREATE TABLE IF NOT EXISTS regle (
    id                     INT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nom                    VARCHAR(100) NOT NULL,
    priorite               VARCHAR(10)  NOT NULL,
    anti_rebond_secondes   BIGINT       NOT NULL,
    active                 BOOLEAN      NOT NULL,
    declenchements         INT          NOT NULL,
    dernier_declenchement  DATETIME(6),
    ordre                  INT          NOT NULL,
    CONSTRAINT ck_regle_priorite CHECK (priorite IN ('BASSE', 'NORMALE', 'HAUTE')),
    CONSTRAINT ck_regle_anti_rebond CHECK (anti_rebond_secondes >= 0)
);

-- Les conditions d'une règle, en arbre : parent_id est vide pour la racine.
--   type = ET, OU, NON, DEPUIS (conditions composées)
--        ou SEUIL, DETECTION, ETAT, HEURE (conditions simples)
CREATE TABLE IF NOT EXISTS condition_regle (
    id           INT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    regle_id     INT         NOT NULL,
    parent_id    INT,
    ordre        INT         NOT NULL,
    type         VARCHAR(10) NOT NULL,
    appareil_id  INT,
    comparateur  VARCHAR(20),
    seuil        DOUBLE,
    attendue     BOOLEAN,
    etat         VARCHAR(10),
    heure_debut  TIME,
    heure_fin    TIME,
    secondes     BIGINT,
    CONSTRAINT fk_condition_regle FOREIGN KEY (regle_id) REFERENCES regle (id) ON DELETE CASCADE,
    CONSTRAINT fk_condition_parent FOREIGN KEY (parent_id) REFERENCES condition_regle (id) ON DELETE CASCADE,
    CONSTRAINT fk_condition_appareil FOREIGN KEY (appareil_id) REFERENCES appareil (id),
    CONSTRAINT ck_condition_type
        CHECK (type IN ('ET', 'OU', 'NON', 'DEPUIS', 'SEUIL', 'DETECTION', 'ETAT', 'HEURE'))
);

-- Les commandes (actions) d'un scénario, ou LA commande d'une règle.
-- Une commande appartient soit à un scénario, soit à une règle (vérifié par l'application).
--   type = APPAREIL (opération sur un appareil), ZONE (opération sur une pièce ou toute la
--          maison si piece_id est vide), NIVEAU, CONSIGNE, SCENARIO (lancer un autre scénario)
CREATE TABLE IF NOT EXISTS commande (
    id                 INT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    scenario_id        INT,
    regle_id           INT,
    ordre              INT         NOT NULL,
    type               VARCHAR(10) NOT NULL,
    appareil_id        INT,
    piece_id           INT,
    operation          VARCHAR(20),
    valeur             DOUBLE,
    scenario_cible_id  INT,
    CONSTRAINT fk_commande_scenario FOREIGN KEY (scenario_id) REFERENCES scenario (id) ON DELETE CASCADE,
    CONSTRAINT fk_commande_regle FOREIGN KEY (regle_id) REFERENCES regle (id) ON DELETE CASCADE,
    CONSTRAINT fk_commande_appareil FOREIGN KEY (appareil_id) REFERENCES appareil (id),
    CONSTRAINT fk_commande_piece FOREIGN KEY (piece_id) REFERENCES piece (id),
    CONSTRAINT fk_commande_cible FOREIGN KEY (scenario_cible_id) REFERENCES scenario (id),
    CONSTRAINT ck_commande_type CHECK (type IN ('APPAREIL', 'ZONE', 'NIVEAU', 'CONSIGNE', 'SCENARIO'))
);

-- Les types d'appareils visés par une commande de ZONE (aucune ligne = tous les types)
CREATE TABLE IF NOT EXISTS commande_type (
    commande_id  INT         NOT NULL,
    type         VARCHAR(30) NOT NULL,
    ordre        INT         NOT NULL DEFAULT 0,
    PRIMARY KEY (commande_id, type),
    CONSTRAINT fk_commande_type FOREIGN KEY (commande_id) REFERENCES commande (id) ON DELETE CASCADE
);

-- Les rôles des comptes : ADMINISTRATEUR (tous les droits) et HABITANT (pilote la maison)
CREATE TABLE IF NOT EXISTS role (
    code     VARCHAR(20)  NOT NULL PRIMARY KEY,
    libelle  VARCHAR(60)  NOT NULL
);

-- Les comptes qui peuvent se connecter. Le mot de passe n'est JAMAIS enregistré en clair :
-- « mot_de_passe » contient « PBKDF2$itérations$sel$empreinte » (sel et empreinte en Base64).
-- Après 5 échecs de connexion de suite, le compte est bloqué (actif = FALSE).
CREATE TABLE IF NOT EXISTS utilisateur (
    id                  INT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    identifiant         VARCHAR(40)  NOT NULL,
    nom_complet         VARCHAR(100) NOT NULL,
    role_code           VARCHAR(20)  NOT NULL,
    mot_de_passe        VARCHAR(200) NOT NULL,
    actif               BOOLEAN      NOT NULL,
    echecs_connexion    INT          NOT NULL DEFAULT 0,
    cree_le             DATETIME(6)  NOT NULL,
    derniere_connexion  DATETIME(6),
    CONSTRAINT uq_utilisateur_identifiant UNIQUE (identifiant),
    CONSTRAINT fk_utilisateur_role FOREIGN KEY (role_code) REFERENCES role (code),
    CONSTRAINT ck_utilisateur_echecs CHECK (echecs_connexion >= 0)
);

-- L'historique de consommation : l'énergie de chaque appareil par créneau de 5 minutes
CREATE TABLE IF NOT EXISTS releve_consommation (
    debut        DATETIME(6) NOT NULL,
    appareil_id  INT      NOT NULL,
    energie_kwh  DOUBLE   NOT NULL,
    PRIMARY KEY (debut, appareil_id),
    CONSTRAINT fk_releve_appareil FOREIGN KEY (appareil_id) REFERENCES appareil (id) ON DELETE CASCADE,
    CONSTRAINT ck_releve_energie CHECK (energie_kwh > 0)
);
