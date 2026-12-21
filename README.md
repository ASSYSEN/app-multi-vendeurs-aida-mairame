# LoumaBi — marketplace multi-vendeurs

Application de place de marché de démonstration développée en **Java 17**, avec une interface **Swing** et une persistance **JDBC/MySQL**. L’interface utilise Swing standard, sans bibliothèque graphique tierce.

## Fonctionnalités

- **Client** : catalogue, panier, commande, adresses de livraison, historique, paiement simulé, suivi de colis et facture imprimable.
- **Vendeur** : gestion des offres et du stock, suivi des sous-commandes, expédition simulée et relevé des ventes imprimable.
- **Administration** : tableaux de bord, gestion des boutiques et catégories, consultation des commandes et paiements, gestion des utilisateurs.

Les paiements et le transport sont simulés. Aucune transaction n’est envoyée à Wave, Orange Money, une banque ou un transporteur réel.

## Prérequis

- JDK 17 ou version compatible avec Java 17
- Apache Maven
- MySQL 8.x

## Installation de la base de données

Le script de création se trouve dans `src/main/resources/db/schema.sql`. Il crée la base `marketplace` et ses tables.

> **Attention : le script supprime les tables existantes avant de les recréer.** Utilisez-le uniquement pour une installation ou une réinitialisation de développement, sur une base dont les données peuvent être effacées.

Exemple depuis PowerShell, avec le client MySQL installé :

```powershell
cmd /c "mysql -u root -p < src\main\resources\db\schema.sql"
```

Adaptez le compte MySQL à votre environnement. Le script demande normalement le mot de passe avec `-p`.

## Configuration

L’application lit `config.properties` comme ressource Java. Configurez `src/main/resources/config.properties` avant le lancement :

```properties
db.url=jdbc:mysql://localhost:3306/marketplace
db.username=votre_utilisateur
db.password=votre_mot_de_passe
db.driver=com.mysql.cj.jdbc.Driver
paiement.simulation=ACCEPTER
```

`src/main/resources/config.properties.example` fournit un modèle. Ne mettez pas de mot de passe personnel ou de production dans Git. Le fichier `config.properties` présent dans ce dépôt sert à l’environnement local ; remplacez ses valeurs par celles de votre machine et ne partagez pas vos identifiants.

### Mode de simulation des paiements

La propriété `paiement.simulation` accepte :

- `ACCEPTER` : le simulateur accepte les paiements valides ;
- `REFUSER` : le simulateur refuse les paiements pour démontrer le parcours d’échec.

La valeur par défaut est `ACCEPTER`. Redémarrez l’application après modification. Le paiement simulé ne débite aucun compte.

## Compiler, tester et lancer

Depuis la racine du projet :

```powershell
mvn clean compile
mvn test
mvn exec:java
```

Les tests unitaires portent principalement sur les services métier, à l’aide de DAO factices. Pour lancer l’application, MySQL doit être démarré, la base créée et `config.properties` renseigné.

## Organisation du code

```text
src/main/java/sn/isep/marketplace/
├── dao/        interfaces et implémentations JDBC
├── modele/     objets métier et énumérations
├── service/    règles métier et transactions
├── ui/         écrans Swing, dialogues et impressions
└── util/       connexion, formatage et hachage

src/main/resources/
├── db/schema.sql
├── config.properties
└── config.properties.example

src/test/java/  tests unitaires
```

Les accès aux services depuis les écrans Swing sont généralement exécutés avec `SwingWorker` afin de ne pas bloquer l’interface.

## Comptes et données de démonstration

Le script de schéma ne crée pas automatiquement de compte administrateur ni de données de démonstration. Les comptes doivent être créés selon les règles de l’application. Le programme utilitaire `GenererAdmin` contient un mot de passe de démonstration codé en dur : ne l’utilisez pas tel quel et remplacez-le avant toute utilisation.

## Limites connues

- Les paiements et les étapes du transport sont simulés ; aucune intégration externe n’est configurée.
- Le schéma contient une table `avis`, mais le parcours de gestion des avis n’est pas encore exposé dans l’application.
- `schema.sql` est un script de démarrage destructif, pas un mécanisme de migration de base en production.
- La configuration actuelle est destinée au développement local et doit être revue avant tout déploiement.
