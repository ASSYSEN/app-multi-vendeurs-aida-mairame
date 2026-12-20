package sn.isep.marketplace.modele;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record LigneReleve(Long idCommande, Long idSousCommande, Long idLigneCommande,
                          LocalDateTime datePaiement, Long idProduit, String nomProduit,
                          int quantite, BigDecimal prixUnitaire, BigDecimal montantBrut,
                          BigDecimal tauxCommission, BigDecimal montantCommission,
                          BigDecimal montantNetVendeur, StatutSousCommande statutSousCommande) {
}
