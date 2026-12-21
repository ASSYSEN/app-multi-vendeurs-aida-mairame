package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.LigneReleve;

import java.util.List;

/** Résultat unique de lecture de la boutique et des lignes de relevé. */
public record ReleveDonnees(String nomBoutique, List<LigneReleve> lignes) {
    public ReleveDonnees {
        lignes = List.copyOf(lignes);
    }
}
