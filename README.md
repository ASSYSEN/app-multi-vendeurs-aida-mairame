# app-multi-vendeurs-aida-mairame

## Simulation des paiements

Dans `src/main/resources/config.properties`, la propriété `paiement.simulation`
pilote le résultat du simulateur : `ACCEPTER` enregistre les paiements valides
comme acceptés ; `REFUSER` permet de montrer le parcours de refus. La valeur
par défaut est `ACCEPTER`. Après modification, relancez l’application.
