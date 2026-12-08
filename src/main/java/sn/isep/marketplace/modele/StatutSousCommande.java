package sn.isep.marketplace.modele;

import java.util.Set;
//EN_ATTENTE → PAYEE → EN_PREPARATION → EXPEDIEE → LIVREE ;
public enum StatutSousCommande {
    EN_ATTENTE,
    PAYEE,
    EN_PREPARATION,
    EXPEDIEE,
    LIVREE;
    public Set<StatutSousCommande> suivantsPossibles() {
    return switch (this) {
    case EN_ATTENTE -> Set.of(PAYEE);
    case PAYEE -> Set.of(EN_PREPARATION);
    case EN_PREPARATION-> Set.of(EXPEDIEE);
    case EXPEDIEE-> Set.of(LIVREE);
    case LIVREE-> Set.of();
    

};
}
public boolean peutPasserA(StatutSousCommande suivant) {
        return suivantsPossibles().contains(suivant);
    } 
}
