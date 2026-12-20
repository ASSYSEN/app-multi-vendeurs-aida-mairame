package sn.isep.marketplace.modele;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Paiement {
    private Long id;
    private BigDecimal montant;
    private LocalDateTime datePaiement;
    private String referenceTransaction;
    private StatutPaiement statut;
    private MethodePaiement methode;
    private Long commandeId;

    public Paiement(BigDecimal montant, String referenceTransaction, StatutPaiement statut,
                    MethodePaiement methode, Long commandeId) {
        this(null, montant, null, referenceTransaction, statut, methode, commandeId);
    }

    public Paiement(BigDecimal montant, LocalDateTime datePaiement, String referenceTransaction,
                    StatutPaiement statut, MethodePaiement methode, Long commandeId) {
        this(null, montant, datePaiement, referenceTransaction, statut, methode, commandeId);
    }

    public Paiement(Long id, BigDecimal montant, LocalDateTime datePaiement,
                    String referenceTransaction, StatutPaiement statut,
                    MethodePaiement methode, Long commandeId) {
        this.id = id;
        this.montant = montant;
        this.datePaiement = datePaiement;
        this.referenceTransaction = referenceTransaction;
        this.statut = statut;
        this.methode = methode;
        this.commandeId = commandeId;
    }

    public Long getId() { return id; }
    public BigDecimal getMontant() { return montant; }
    public LocalDateTime getDatePaiement() { return datePaiement; }
    public String getReferenceTransaction() { return referenceTransaction; }
    public StatutPaiement getStatut() { return statut; }
    public MethodePaiement getMethode() { return methode; }
    public Long getCommandeId() { return commandeId; }
    public void setId(Long id) { this.id = id; }
}
