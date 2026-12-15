package sn.isep.marketplace.modele;

import java.math.BigDecimal;
import java.math.RoundingMode;

import sn.isep.marketplace.service.exception.CommandeInvalideException;

public class LigneCommande {

    private Long id;
    private final Long idOffre;
    private final int quantite;
    private final BigDecimal prixUnitaire;
    private final BigDecimal tauxCommission;
    private final BigDecimal montantCommission;
    private final BigDecimal montantNetVendeur;

    // Création : on fige le prix et le taux, on calcule commission et net
    public LigneCommande(Long idOffre, int quantite,
                         BigDecimal prixUnitaire, BigDecimal tauxCommission) {
        if (quantite <= 0) {
            throw new CommandeInvalideException("La quantité doit être positive.");
        }
        this.idOffre = idOffre;
        this.quantite = quantite;
        this.prixUnitaire = prixUnitaire;
        this.tauxCommission = tauxCommission;
        BigDecimal sousTotal = calculerSousTotal();
        this.montantCommission = sousTotal.multiply(tauxCommission)
                .setScale(2, RoundingMode.HALF_UP);
        this.montantNetVendeur = sousTotal.subtract(montantCommission);
    }

    // Reconstruction : utilisé par le DAO
    public LigneCommande(Long id, Long idOffre, int quantite, BigDecimal prixUnitaire,
                         BigDecimal tauxCommission, BigDecimal montantCommission,
                         BigDecimal montantNetVendeur) {
        this.id = id;
        this.idOffre = idOffre;
        this.quantite = quantite;
        this.prixUnitaire = prixUnitaire;
        this.tauxCommission = tauxCommission;
        this.montantCommission = montantCommission;
        this.montantNetVendeur = montantNetVendeur;
    }

    public BigDecimal calculerSousTotal() {
        return prixUnitaire.multiply(BigDecimal.valueOf(quantite))
                .setScale(2, RoundingMode.HALF_UP);
    }

    public Long getId() { return id; }
    public Long getIdOffre() { return idOffre; }
    public int getQuantite() { return quantite; }
    public BigDecimal getPrixUnitaire() { return prixUnitaire; }
    public BigDecimal getTauxCommission() { return tauxCommission; }
    public BigDecimal getMontantCommission() { return montantCommission; }
    public BigDecimal getMontantNetVendeur() { return montantNetVendeur; }

    public void setId(Long id) { this.id = id; }
}
