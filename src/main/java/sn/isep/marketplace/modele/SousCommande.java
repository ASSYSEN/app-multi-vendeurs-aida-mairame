package sn.isep.marketplace.modele;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import sn.isep.marketplace.service.exception.CommandeInvalideException;

public class SousCommande {

    private Long id;
    private final Long idBoutique;
    private final LocalDateTime dateCreation;
    private StatutSousCommande statut;
    private BigDecimal sousTotal = BigDecimal.ZERO;
    private final List<LigneCommande> lignes = new ArrayList<>();

    public SousCommande(Long idBoutique) {
        this(null, idBoutique, LocalDateTime.now(), StatutSousCommande.EN_ATTENTE);
    }

    public SousCommande(Long id, Long idBoutique, LocalDateTime dateCreation,
                        StatutSousCommande statut) {
        this.id = id;
        this.idBoutique = idBoutique;
        this.dateCreation = dateCreation;
        this.statut = statut;
    }

    public void ajouterLigne(LigneCommande ligne) {
        lignes.add(ligne);
        sousTotal = calculerSousTotal();
    }

    public BigDecimal calculerSousTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (LigneCommande l : lignes) {
            total = total.add(l.calculerSousTotal());
        }
        return total;
    }

    // RG-13 : toute transition hors de l'ordre prévu est refusée
    public void changerStatut(StatutSousCommande nouveau) {
        if (!statut.peutPasserA(nouveau)) {
            throw new CommandeInvalideException(
                "Transition impossible : " + statut + " vers " + nouveau + ".");
        }
        statut = nouveau;
    }

    public boolean estExpediee() {
        return statut == StatutSousCommande.EXPEDIEE || statut == StatutSousCommande.LIVREE;
    }

    public Long getId() { return id; }
    public Long getIdBoutique() { return idBoutique; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public StatutSousCommande getStatut() { return statut; }
    public BigDecimal getSousTotal() { return sousTotal; }
    public List<LigneCommande> getLignes() { return Collections.unmodifiableList(lignes); }

    public void setId(Long id) { this.id = id; }
    public void setSousTotal(BigDecimal sousTotal) { this.sousTotal = sousTotal; }
}
