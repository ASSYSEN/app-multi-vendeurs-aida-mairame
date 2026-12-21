package sn.isep.marketplace.modele;

import java.util.Set;

// EN_ATTENTE → PAYEE → EN_PREPARATION → EXPEDIEE → LIVREE ; ANNULEE tant que rien n'est expédié
public enum StatutSousCommande {
    EN_ATTENTE,
    PAYEE,
    ANNULEE,
    EN_PREPARATION,
    EXPEDIEE,
    LIVREE;

    public Set<StatutSousCommande> suivantsPossibles() {
        return switch (this) {
            case EN_ATTENTE -> Set.of(PAYEE, ANNULEE);
            case PAYEE -> Set.of(EN_PREPARATION, ANNULEE);
            case EN_PREPARATION -> Set.of(EXPEDIEE, ANNULEE);
            case EXPEDIEE -> Set.of(LIVREE);
            case ANNULEE, LIVREE -> Set.of();
        };
    }

    public boolean peutPasserA(StatutSousCommande suivant) {
        return suivantsPossibles().contains(suivant);
    }
}