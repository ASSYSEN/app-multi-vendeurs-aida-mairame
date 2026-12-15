-- Place de marché multi-vendeurs - MySQL 8

--
-- Conventions (voir docs/conception/MLD.md) :
-- * montants : DECIMAL(12,2) ; taux de commission : DECIMAL(5,4) en FRACTION
--   (10 % = 0.1000, valeur comprise entre 0 et 1) ;
-- * énumérations : ENUM contenant le nom de la constante Java.

CREATE DATABASE IF NOT EXISTS marketplace
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE marketplace;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS avis, evenement_suivi, expedition, paiement,
  ligne_commande, sous_commande, commande, ligne_panier, panier,
  mouvement_stock, offre, attribut_produit, produit, categorie,
  adresse_livraison, boutique, utilisateur;
SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE utilisateur (
  id_utilisateur BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  nom VARCHAR(120) NOT NULL,
  email VARCHAR(190) NOT NULL,
  mot_de_passe_hash VARCHAR(255) NOT NULL,
  sel VARCHAR(255) NOT NULL,
  telephone VARCHAR(30) NOT NULL,
  role ENUM('CLIENT','VENDEUR','ADMIN') NOT NULL,
  date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_utilisateur_email UNIQUE (email)
) ENGINE=InnoDB;

CREATE TABLE boutique (
  id_boutique BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  nom VARCHAR(150) NOT NULL,
  description TEXT,
  statut ENUM('EN_ATTENTE','VALIDEE','SUSPENDUE') NOT NULL DEFAULT 'EN_ATTENTE',
  coordonnees_reversement VARCHAR(255) NOT NULL,
  taux_commission DECIMAL(5,4) NULL,
  id_utilisateur BIGINT UNSIGNED NOT NULL,
  CONSTRAINT uq_boutique_utilisateur UNIQUE (id_utilisateur),
  CONSTRAINT fk_boutique_utilisateur FOREIGN KEY (id_utilisateur)
    REFERENCES utilisateur(id_utilisateur) ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT chk_boutique_taux CHECK (taux_commission IS NULL OR taux_commission BETWEEN 0 AND 1)
) ENGINE=InnoDB;

CREATE TABLE adresse_livraison (
  id_adresse BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  ville VARCHAR(100) NOT NULL,
  quartier VARCHAR(120) NOT NULL,
  indications VARCHAR(255) NULL,
  est_par_defaut BOOLEAN NOT NULL DEFAULT FALSE,
  id_utilisateur BIGINT UNSIGNED NOT NULL,
  CONSTRAINT fk_adresse_utilisateur FOREIGN KEY (id_utilisateur)
    REFERENCES utilisateur(id_utilisateur) ON UPDATE CASCADE ON DELETE CASCADE,
  INDEX idx_adresse_utilisateur (id_utilisateur)
) ENGINE=InnoDB;

CREATE TABLE categorie (
  id_categorie BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  nom VARCHAR(120) NOT NULL,
  description TEXT,
  taux_commission DECIMAL(5,4) NULL,
  id_categorie_parent BIGINT UNSIGNED NULL,
  CONSTRAINT uq_categorie_nom UNIQUE (nom),
  CONSTRAINT fk_categorie_parent FOREIGN KEY (id_categorie_parent)
    REFERENCES categorie(id_categorie) ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT chk_categorie_taux CHECK (taux_commission IS NULL OR taux_commission BETWEEN 0 AND 1),
  INDEX idx_categorie_parent (id_categorie_parent)
) ENGINE=InnoDB;

CREATE TABLE produit (
  id_produit BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  nom VARCHAR(180) NOT NULL,
  description TEXT,
  marque VARCHAR(120),
  date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  id_categorie BIGINT UNSIGNED NOT NULL,
  CONSTRAINT fk_produit_categorie FOREIGN KEY (id_categorie)
    REFERENCES categorie(id_categorie) ON UPDATE CASCADE ON DELETE RESTRICT,
  INDEX idx_produit_categorie_marque (id_categorie, marque),
  INDEX idx_produit_marque (marque),
  FULLTEXT INDEX ft_produit_nom_description (nom, description)
) ENGINE=InnoDB;

CREATE TABLE attribut_produit (
  id_attribut BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  nom VARCHAR(100) NOT NULL,
  valeur VARCHAR(190) NOT NULL,
  id_produit BIGINT UNSIGNED NOT NULL,
  CONSTRAINT fk_attribut_produit FOREIGN KEY (id_produit)
    REFERENCES produit(id_produit) ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT uq_attribut_produit_nom UNIQUE (id_produit, nom),
  -- compter les valeurs de facettes : couleur = rouge (12), bleu (7)... (EF-11)
  INDEX idx_attribut_facette (nom, valeur, id_produit)
) ENGINE=InnoDB;

CREATE TABLE offre (
  id_offre BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  prix DECIMAL(12,2) NOT NULL,
  stock_physique INT UNSIGNED NOT NULL DEFAULT 0,
  stock_reserve INT UNSIGNED NOT NULL DEFAULT 0,
  seuil_alerte INT UNSIGNED NOT NULL DEFAULT 0,
  etat ENUM('NEUF','OCCASION') NOT NULL,
  actif BOOLEAN NOT NULL DEFAULT TRUE,
  version BIGINT UNSIGNED NOT NULL DEFAULT 0,
  date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  id_produit BIGINT UNSIGNED NOT NULL,
  id_boutique BIGINT UNSIGNED NOT NULL,
  CONSTRAINT fk_offre_produit FOREIGN KEY (id_produit)
    REFERENCES produit(id_produit) ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_offre_boutique FOREIGN KEY (id_boutique)
    REFERENCES boutique(id_boutique) ON UPDATE CASCADE ON DELETE RESTRICT,
  -- RG-02 : une offre par boutique, par produit et par état.
  -- Cet index couvre aussi la recherche par boutique (préfixe id_boutique).
  CONSTRAINT uq_offre_boutique_produit_etat UNIQUE (id_boutique, id_produit, etat),
  CONSTRAINT chk_offre_prix CHECK (prix > 0),
  -- RG-03 : le stock disponible (physique - réservé) ne peut pas être négatif.
  CONSTRAINT chk_offre_stock CHECK (stock_reserve <= stock_physique),
  INDEX idx_offre_produit_actif_prix (id_produit, actif, prix),
  INDEX idx_offre_prix (prix),
  INDEX idx_offre_actif_etat (actif, etat)
) ENGINE=InnoDB;

CREATE TABLE mouvement_stock (
  id_mouvement BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  type ENUM('ENTREE','SORTIE','RESERVATION','LIBERATION','AJUSTEMENT') NOT NULL,
  quantite INT UNSIGNED NOT NULL,
  date_mouvement DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  commentaire VARCHAR(255),
  id_offre BIGINT UNSIGNED NOT NULL,
  CONSTRAINT fk_mouvement_offre FOREIGN KEY (id_offre)
    REFERENCES offre(id_offre) ON UPDATE CASCADE ON DELETE RESTRICT,
  INDEX idx_mouvement_offre_date (id_offre, date_mouvement)
) ENGINE=InnoDB;

CREATE TABLE panier (
  id_panier BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  id_utilisateur BIGINT UNSIGNED NOT NULL,
  CONSTRAINT uq_panier_utilisateur UNIQUE (id_utilisateur),
  CONSTRAINT fk_panier_utilisateur FOREIGN KEY (id_utilisateur)
    REFERENCES utilisateur(id_utilisateur) ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE ligne_panier (
  id_ligne_panier BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  quantite INT UNSIGNED NOT NULL,
  id_panier BIGINT UNSIGNED NOT NULL,
  id_offre BIGINT UNSIGNED NOT NULL,
  CONSTRAINT fk_ligne_panier_panier FOREIGN KEY (id_panier)
    REFERENCES panier(id_panier) ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_ligne_panier_offre FOREIGN KEY (id_offre)
    REFERENCES offre(id_offre) ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT uq_ligne_panier_offre UNIQUE (id_panier, id_offre),
  CONSTRAINT chk_ligne_panier_quantite CHECK (quantite > 0),
  INDEX idx_ligne_panier_offre (id_offre)
) ENGINE=InnoDB;

CREATE TABLE commande (
  id_commande BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  date_expiration DATETIME NOT NULL,
  statut ENUM('EN_ATTENTE','PAYEE','ANNULEE','EXPIREE','LIVREE') NOT NULL DEFAULT 'EN_ATTENTE',
  montant_total DECIMAL(12,2) NOT NULL DEFAULT 0,
  -- Adresse de livraison COPIÉE depuis adresse_livraison à la validation du panier
  -- (pas de clé étrangère : l'historique ne change pas si le client modifie son adresse).
  livraison_destinataire VARCHAR(120) NOT NULL,
  livraison_ville VARCHAR(100) NOT NULL,
  livraison_quartier VARCHAR(120) NOT NULL,
  livraison_indications VARCHAR(255) NULL,
  id_utilisateur BIGINT UNSIGNED NOT NULL,
  CONSTRAINT fk_commande_utilisateur FOREIGN KEY (id_utilisateur)
    REFERENCES utilisateur(id_utilisateur) ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT chk_commande_montant CHECK (montant_total >= 0),
  INDEX idx_commande_utilisateur_date (id_utilisateur, date_creation),
  INDEX idx_commande_statut_expiration (statut, date_expiration)
) ENGINE=InnoDB;

CREATE TABLE sous_commande (
  id_sous_commande BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  statut ENUM('EN_ATTENTE','PAYEE','ANNULEE','EN_PREPARATION','EXPEDIEE','LIVREE') NOT NULL DEFAULT 'EN_ATTENTE',
  sous_total DECIMAL(12,2) NOT NULL DEFAULT 0,
  id_commande BIGINT UNSIGNED NOT NULL,
  id_boutique BIGINT UNSIGNED NOT NULL,
  CONSTRAINT fk_sous_commande_commande FOREIGN KEY (id_commande)
    REFERENCES commande(id_commande) ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_sous_commande_boutique FOREIGN KEY (id_boutique)
    REFERENCES boutique(id_boutique) ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT uq_sous_commande_commande_boutique UNIQUE (id_commande, id_boutique),
  CONSTRAINT chk_sous_commande_total CHECK (sous_total >= 0),
  INDEX idx_sous_commande_boutique_statut (id_boutique, statut)
) ENGINE=InnoDB;

CREATE TABLE ligne_commande (
  id_ligne_commande BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  quantite INT UNSIGNED NOT NULL,
  prix_unitaire DECIMAL(12,2) NOT NULL,
  taux_commission DECIMAL(5,4) NOT NULL,
  montant_commission DECIMAL(12,2) NOT NULL,
  montant_net_vendeur DECIMAL(12,2) NOT NULL,
  id_sous_commande BIGINT UNSIGNED NOT NULL,
  id_offre BIGINT UNSIGNED NOT NULL,
  CONSTRAINT fk_ligne_commande_sous_commande FOREIGN KEY (id_sous_commande)
    REFERENCES sous_commande(id_sous_commande) ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_ligne_commande_offre FOREIGN KEY (id_offre)
    REFERENCES offre(id_offre) ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT chk_ligne_commande_quantite CHECK (quantite > 0),
  CONSTRAINT chk_ligne_commande_montants CHECK (
    prix_unitaire >= 0 AND taux_commission BETWEEN 0 AND 1
    AND montant_commission >= 0 AND montant_net_vendeur >= 0
  ),
  INDEX idx_ligne_commande_sous_commande (id_sous_commande),
  INDEX idx_ligne_commande_offre (id_offre)
) ENGINE=InnoDB;

CREATE TABLE paiement (
  id_paiement BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  montant DECIMAL(12,2) NOT NULL,
  date_paiement DATETIME NULL,
  reference_transaction VARCHAR(190) NULL,
  statut ENUM('EN_ATTENTE','ACCEPTE','REFUSE','REMBOURSE') NOT NULL DEFAULT 'EN_ATTENTE',
  methode ENUM('WAVE','ORANGE_MONEY','CARTE_BANCAIRE','AUTRE') NOT NULL,
  id_commande BIGINT UNSIGNED NOT NULL,
  -- RG-10 : idempotence. MySQL accepte plusieurs NULL dans une colonne UNIQUE.
  CONSTRAINT uq_paiement_reference UNIQUE (reference_transaction),
  CONSTRAINT fk_paiement_commande FOREIGN KEY (id_commande)
    REFERENCES commande(id_commande) ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT chk_paiement_montant CHECK (montant >= 0),
  INDEX idx_paiement_commande (id_commande)
) ENGINE=InnoDB;

CREATE TABLE expedition (
  id_expedition BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  transporteur VARCHAR(120) NOT NULL,
  numero_suivi VARCHAR(190),
  date_expedition DATETIME NULL,
  statut ENUM('PREPAREE','EXPEDIEE','EN_TRANSIT','LIVREE','ECHEC') NOT NULL DEFAULT 'PREPAREE',
  id_sous_commande BIGINT UNSIGNED NOT NULL,
  CONSTRAINT uq_expedition_sous_commande UNIQUE (id_sous_commande),
  CONSTRAINT fk_expedition_sous_commande FOREIGN KEY (id_sous_commande)
    REFERENCES sous_commande(id_sous_commande) ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE evenement_suivi (
  id_evenement BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  date_heure DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  statut ENUM('PREPAREE','EXPEDIEE','EN_TRANSIT','LIVREE','ECHEC') NOT NULL,
  description VARCHAR(255),
  id_expedition BIGINT UNSIGNED NOT NULL,
  CONSTRAINT fk_evenement_expedition FOREIGN KEY (id_expedition)
    REFERENCES expedition(id_expedition) ON UPDATE CASCADE ON DELETE CASCADE,
  INDEX idx_evenement_expedition_date (id_expedition, date_heure)
) ENGINE=InnoDB;

CREATE TABLE avis (
  id_avis BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  note TINYINT UNSIGNED NOT NULL,
  commentaire TEXT,
  date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  id_utilisateur BIGINT UNSIGNED NOT NULL,
  id_ligne_commande BIGINT UNSIGNED NOT NULL,
  CONSTRAINT uq_avis_ligne_commande UNIQUE (id_ligne_commande),
  CONSTRAINT fk_avis_utilisateur FOREIGN KEY (id_utilisateur)
    REFERENCES utilisateur(id_utilisateur) ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_avis_ligne_commande FOREIGN KEY (id_ligne_commande)
    REFERENCES ligne_commande(id_ligne_commande) ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT chk_avis_note CHECK (note BETWEEN 1 AND 5),
  INDEX idx_avis_utilisateur (id_utilisateur)
) ENGINE=InnoDB;


