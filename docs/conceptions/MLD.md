# Modèle logique de données (MLD)
## Place de marché multi-vendeurs — Java / JDBC / MySQL 8

## 0. Conventions

| Sujet | Convention |
|---|---|
| Identifiants | `BIGINT AUTO_INCREMENT` (correspond au `Long` Java) |
| Montants | `DECIMAL(12,2)` (RG-09), `BigDecimal` en Java |
| Taux de commission | `DECIMAL(5,4)` exprimé en **fraction** : 10 % = `0.1000`. Même convention en Java (`new BigDecimal("0.1000")`) |
| Dates et heures | `DATETIME` (`LocalDateTime` en Java) |
| Booléens | `BOOLEAN` (`TINYINT(1)`) |
| Énumérations | `VARCHAR(20)` contenant le **nom** de la constante (jamais son numéro d'ordre), avec une contrainte `CHECK` sur les valeurs autorisées |
| Noms | Tables et colonnes en `minuscules_avec_tirets_bas` ; classes Java en `PascalCase` |
| Moteur | InnoDB (transactions et clés étrangères), jeu de caractères `utf8mb4` |

## 1. Tables du modèle

### UTILISATEUR
`UTILISATEUR(id_utilisateur PK, nom, email UQ, mot_de_passe_hash, sel, telephone, role, date_creation)`

### BOUTIQUE
`BOUTIQUE(id_boutique PK, nom, description, statut, coordonnees_reversement, taux_commission NULL, id_utilisateur FK UQ)`

### ADRESSE_LIVRAISON
`ADRESSE_LIVRAISON(id_adresse PK, ville, quartier, indications NULL, est_par_defaut, id_utilisateur FK)`

### CATEGORIE
`CATEGORIE(id_categorie PK, nom, description, taux_commission NULL, id_categorie_parent FK NULL)`

### PRODUIT
`PRODUIT(id_produit PK, nom, description, marque, date_creation, id_categorie FK)`

### ATTRIBUT_PRODUIT
`ATTRIBUT_PRODUIT(id_attribut PK, nom, valeur, id_produit FK, UQ(id_produit, nom))`


### OFFRE
`OFFRE(id_offre PK, prix, stock_physique, stock_reserve, seuil_alerte, etat, actif, version, date_creation, id_produit FK, id_boutique FK, UQ(id_boutique, id_produit, etat))`


### MOUVEMENT_STOCK
`MOUVEMENT_STOCK(id_mouvement PK, type, quantite, date_mouvement, commentaire NULL, id_offre FK)`

### PANIER
`PANIER(id_panier PK, date_creation, id_utilisateur FK UQ)`

### LIGNE_PANIER
`LIGNE_PANIER(id_ligne_panier PK, quantite, id_panier FK, id_offre FK, UQ(id_panier, id_offre))`

### COMMANDE
`COMMANDE(id_commande PK, date_creation, date_expiration, statut, montant_total, livraison_destinataire, livraison_ville, livraison_quartier, livraison_indications NULL, id_utilisateur FK)`
-
### SOUS_COMMANDE
`SOUS_COMMANDE(id_sous_commande PK, date_creation, statut, sous_total, id_commande FK, id_boutique FK, UQ(id_commande, id_boutique))`

### LIGNE_COMMANDE
`LIGNE_COMMANDE(id_ligne_commande PK, quantite, prix_unitaire, taux_commission, montant_commission, montant_net_vendeur, id_sous_commande FK, id_offre FK)`

### PAIEMENT
`PAIEMENT(id_paiement PK, montant, date_paiement NULL, reference_transaction UQ NULL, statut, methode, id_commande FK)`

### EXPEDITION
`EXPEDITION(id_expedition PK, transporteur, numero_suivi NULL, date_expedition NULL, statut, id_sous_commande FK UQ)`
- `transporteur` VARCHAR(100), `numero_suivi` VARCHAR(100) NULL, `statut` VARCHAR(20).
- Une expédition au maximum par sous-commande. Un échec de livraison se traduit par un nouvel événement de suivi, pas par une nouvelle expédition.
- `statut` : `PREPAREE`, `EXPEDIEE`, `EN_TRANSIT`, `LIVREE`, `ECHEC`.

### EVENEMENT_SUIVI
`EVENEMENT_SUIVI(id_evenement PK, date_heure, statut, description, id_expedition FK)`

### AVIS
`AVIS(id_avis PK, note, commentaire NULL, date_creation, id_utilisateur FK, id_ligne_commande FK UQ)`

## 2. Relations et cardinalités

- UTILISATEUR (1) — (0..1) BOUTIQUE.
- UTILISATEUR (1) — (0..N) ADRESSE_LIVRAISON (composition).
- CATEGORIE (0..1 parent) — (0..N sous-catégories).
- CATEGORIE (1) — (0..N) PRODUIT.
- PRODUIT (1) — (0..N) ATTRIBUT_PRODUIT (composition).
- PRODUIT (1) — (0..N) OFFRE ; BOUTIQUE (1) — (0..N) OFFRE.
- OFFRE (1) — (0..N) MOUVEMENT_STOCK.
- UTILISATEUR (1) — (0..1) PANIER ; PANIER (1) — (0..N) LIGNE_PANIER (composition).
- UTILISATEUR (1) — (0..N) COMMANDE.
- COMMANDE (1) — (1..N) SOUS_COMMANDE.
- BOUTIQUE (1) — (0..N) SOUS_COMMANDE.
- SOUS_COMMANDE (1) — (1..N) LIGNE_COMMANDE.
- OFFRE (1) — (0..N) LIGNE_PANIER et OFFRE (1) — (0..N) LIGNE_COMMANDE.
- COMMANDE (1) — (0..N) PAIEMENT.
- SOUS_COMMANDE (1) — (0..1) EXPEDITION.
- EXPEDITION (1) — (0..N) EVENEMENT_SUIVI (composition).
- UTILISATEUR (1) — (0..N) AVIS ; LIGNE_COMMANDE (1) — (0..1) AVIS.
| RESTRICT | Historique |
| SOUS_COMMANDE → BOUTIQUE | RESTRICT | Historique |
| LIGNE_COMMANDE → SOUS_COMMANDE | RESTRICT | Historique |
| PAIEMENT → COMMANDE | RESTRICT | Traçabilité financière |
| EXPEDITION → SOUS_COMMANDE | RESTRICT | Traçabilité |
| MOUVEMENT_STOCK → OFFRE | RESTRICT | Traçabilité des stocks |
| AVIS → LIGNE_COMMANDE, AVIS → UTILISATEUR | RESTRICT | Intégrité des avis |
| PRODUIT → CATEGORIE, CATEGORIE → CATEGORIE (parent) | RESTRICT | Pas de catégorie supprimée si utilisée |




