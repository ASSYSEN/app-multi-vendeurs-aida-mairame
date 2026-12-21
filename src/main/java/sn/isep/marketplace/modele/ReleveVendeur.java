package sn.isep.marketplace.modele;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ReleveVendeur(String nomBoutique, LocalDate debut, LocalDate fin, BigDecimal chiffreAffairesBrut,
                            BigDecimal commissions, BigDecimal netAReverser,
                            List<LigneReleve> lignes) {
    public ReleveVendeur {
        lignes = List.copyOf(lignes);
    }
}
