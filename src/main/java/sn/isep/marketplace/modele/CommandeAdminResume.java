package sn.isep.marketplace.modele;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CommandeAdminResume(Long idCommande, String nomClient, LocalDateTime dateCreation,
                                  StatutCommande statut, BigDecimal montantTotal) {
}
