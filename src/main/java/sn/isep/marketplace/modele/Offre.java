package sn.isep.marketplace.modele;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import sn.isep.marketplace.service.exception.StockInsuffisantException;

public class Offre {
    private Long id;
    private BigDecimal prix;
    private int stockPhysique;
    private int stockReserve;
    private int seuilAlerte;
    private EtatOffre etat;
    private boolean actif;
    private Long version;
    private LocalDateTime dateCreation;
    private Long produitId;
    private Long boutiqueId;

    public Offre(
            BigDecimal prix,
            int stockPhysique,
            int seuilAlerte,
            EtatOffre etat,
            Long idProd,
            Long idBoutique) {
        this(null, prix, stockPhysique,0, seuilAlerte, etat,true, null, null, idProd, idBoutique);
    }

    public Offre(Long id,
            BigDecimal prix,
            int stockPhysique,
            int stockReserve,
            int seuilAlerte,
            EtatOffre etat,
            boolean actif,
            Long version,
            LocalDateTime date,
            Long idProd,
            Long idBoutique) {
        this.id = id;
        this.prix = prix;
        this.stockPhysique = stockPhysique;
        this.stockReserve = stockReserve;
        this.seuilAlerte = seuilAlerte;
        this.etat = etat;
        this.actif = actif;
        this.version = version;
        this.dateCreation = date;
        this.produitId = idProd;
        this.boutiqueId = idBoutique;
    }

    public Long getId() {
        return id;
    }

    public BigDecimal getPrix() {
        return prix;
    }

    public int getStockPhysique() {
        return stockPhysique;
    }

    public int getStockReserve() {
        return stockReserve;
    }

    public int getSeuilAlerte() {
        return seuilAlerte;
    }

    public EtatOffre getEtat() {
        return etat;
    }

    public boolean isActif() {
        return actif;
    }

    public Long getVersion() {
        return version;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public Long getProduitId() {
        return produitId;
    }

    public Long getBoutiqueId() {
        return boutiqueId;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setPrix(BigDecimal prix) {
        this.prix = prix;
    }

    public void setStockPhysique(int stockPhysique) {
        this.stockPhysique = stockPhysique;
    }

    public void setSeuilAlerte(int seuilAlerte) {
        this.seuilAlerte = seuilAlerte;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public int stockDisponible() {
        return stockPhysique - stockReserve;
    }

    public void reserverStock(int quantite) {
        if (quantite <= 0) {
            throw new IllegalArgumentException("La quantité à réserver doit être supérieure à zéro.");
        }
        if (quantite > stockDisponible()) {
            throw new StockInsuffisantException(
                    "Stock insuffisant : " + stockDisponible() + " unité(s) disponible(s).");
        }
        stockReserve += quantite;
    }

    public void libererStock(int quantite) {
        if (quantite <= 0) {
            throw new IllegalArgumentException("La quantité à libérer doit être supérieure à zéro.");
        }
        if (quantite > stockReserve) {
            throw new StockInsuffisantException(
                    "Impossible de libérer " + quantite + " unité(s) : "
                            + stockReserve + " unité(s) sont réservées.");
        }
        stockReserve -= quantite;
    }

    public void confirmerSortie(int quantite) {
        if (quantite <= 0) {
            throw new IllegalArgumentException("La quantité à sortir doit être supérieure à zéro.");
        }
        if (quantite > stockReserve) {
            throw new StockInsuffisantException(
                    "Impossible de confirmer la sortie de " + quantite + " unité(s) : "
                            + stockReserve + " unité(s) sont réservées.");
        }
        stockReserve -= quantite;
        stockPhysique -= quantite;
    }

    public void activer() {
        actif = true;
    }

    public void desactiver() {
        actif = false;
    }
}
