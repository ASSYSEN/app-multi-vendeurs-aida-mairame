package sn.isep.marketplace.modele;

import java.math.BigDecimal;
import java.util.List;

public record TableauDeBordVendeur(long sousCommandesATraiter, long offresSousSeuil,
                                   BigDecimal chiffreAffairesMois, List<OffreSousSeuil> offresEnAlerte) {
    public TableauDeBordVendeur {
        offresEnAlerte = List.copyOf(offresEnAlerte);
    }
}
