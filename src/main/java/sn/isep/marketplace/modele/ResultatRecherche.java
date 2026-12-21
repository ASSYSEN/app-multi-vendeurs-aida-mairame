package sn.isep.marketplace.modele;

import java.util.List;

/** Résultats, total avant pagination et facettes correspondant aux filtres. */
public record ResultatRecherche(List<OffreRecherche> offres, long total,
                                int page, int taille, FacettesRecherche facettes) {
    public ResultatRecherche {
        offres = List.copyOf(offres);
    }
}
