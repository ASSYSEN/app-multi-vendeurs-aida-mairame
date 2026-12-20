package sn.isep.marketplace.modele;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Données d'affichage d'une sous-commande appartenant à une boutique vendeur. */
public record SousCommandeVendeur(Long id, Long idCommande, LocalDateTime dateCreation,
                                  String nomClient, String articles, String destinataire, String ville,
                                  String quartier, BigDecimal montant, StatutSousCommande statut) {
}
