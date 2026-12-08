package sn.isep.marketplace.modele;

import java.util.Set;

public enum StatutCommande {
    EN_ATTENTE,
    PAYEE,
    EXPIREE,
    ANNULEE,
    LIVREE;
    public Set<StatutCommande> suivantsPossibles() {
    return switch (this) {
    case EN_ATTENTE -> Set.of(PAYEE, EXPIREE,ANNULEE);
    case PAYEE -> Set.of(ANNULEE,LIVREE);
   
    case LIVREE, ANNULEE,EXPIREE -> Set.of();

};
}
public boolean peutPasserA(StatutCommande suivant) {
        return suivantsPossibles().contains(suivant);
    }
}
    
