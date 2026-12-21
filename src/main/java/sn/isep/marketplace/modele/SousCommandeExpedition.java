package sn.isep.marketplace.modele;

import java.time.LocalDateTime;

/** Identifiants et statut chargés sous verrou pour modifier une sous-commande. */
public record SousCommandeExpedition(Long id, Long idCommande, Long idBoutique,
                                     LocalDateTime dateCreation, StatutSousCommande statut) {
}
