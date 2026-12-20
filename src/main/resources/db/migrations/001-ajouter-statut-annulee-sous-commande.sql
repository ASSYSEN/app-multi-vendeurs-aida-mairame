-- Migration non destructive pour les bases créées avec l'ancien schema.sql.
-- L'expiration d'une commande fait passer ses sous-commandes à ANNULEE.
ALTER TABLE sous_commande
  MODIFY statut ENUM(
    'EN_ATTENTE',
    'PAYEE',
    'ANNULEE',
    'EN_PREPARATION',
    'EXPEDIEE',
    'LIVREE'
  ) NOT NULL DEFAULT 'EN_ATTENTE';
