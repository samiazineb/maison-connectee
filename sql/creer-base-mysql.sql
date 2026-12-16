-- =====================================================================
--  Maison Connectée : préparer MySQL (à exécuter UNE fois, en root)
--
--  Dans MySQL Workbench : ouvrir ce fichier (File > Open SQL Script),
--  puis l'exécuter avec l'éclair ⚡. Il crée :
--    - la base « maison_connectee » (caractères UTF-8 : accents, arabe) ;
--    - l'utilisateur « maison » (mot de passe « maison »), qui n'a des droits
--      que sur cette base.
--    - la base « maison_connectee_test », vidée par les tests automatiques
--      (DepotMySqlTest), pour ne jamais toucher aux vraies données.
--
--  Les tables sont ensuite créées par l'application au premier lancement
--  (script src/main/resources/sql/schema.sql). On peut aussi les créer à la
--  main en exécutant schema.sql, puis donnees-demo.sql pour la maison de
--  démonstration.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS maison_connectee
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS maison_connectee_test
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'maison'@'localhost' IDENTIFIED BY 'maison';
GRANT ALL PRIVILEGES ON maison_connectee.* TO 'maison'@'localhost';
GRANT ALL PRIVILEGES ON maison_connectee_test.* TO 'maison'@'localhost';
FLUSH PRIVILEGES;
