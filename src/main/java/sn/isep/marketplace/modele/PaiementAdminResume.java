package sn.isep.marketplace.modele;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaiementAdminResume(Long idPaiement, Long idCommande, String nomClient,
                                  MethodePaiement methode, BigDecimal montant, BigDecimal commission,
                                  StatutPaiement statut, LocalDateTime datePaiement) {
}
