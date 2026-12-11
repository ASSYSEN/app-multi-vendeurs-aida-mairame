package sn.isep.marketplace.modele;

import java.util.Set;

public enum StatutBoutique {
    EN_ATTENTE,
    VALIDEE,
    SUSPENDUE;

    public Set<StatutBoutique> suivantsPossibles() {
        return switch (this) {
            case EN_ATTENTE -> Set.of(VALIDEE);
            case VALIDEE -> Set.of(SUSPENDUE);
            case SUSPENDUE -> Set.of(VALIDEE);
        };
    }

    public boolean peutPasserA(StatutBoutique suivant) {
        return suivantsPossibles().contains(suivant);
    }

    public boolean peutPublierDesOffres() {
        return this == VALIDEE;
    }
}
