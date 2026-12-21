package sn.isep.marketplace.modele;

import java.math.BigDecimal;

public record TableauDeBordAdmin(long boutiquesAValider, BigDecimal commissionsPercuesTotal,
                                 BigDecimal commissionsPercuesMois) {
}
