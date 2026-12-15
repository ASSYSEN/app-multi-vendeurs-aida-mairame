package sn.isep.marketplace.modele;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import sn.isep.marketplace.service.exception.CommandeInvalideException;

public class Commande {

    private static final int DELAI_EXPIRATION_MINUTES = 15; // RG-06

    private Long id;
    private final Long idUtilisateur;
    private final LocalDateTime dateCreation;
    private final LocalDateTime dateExpiration;
    private StatutCommande statut;
    private BigDecimal montantTotal = BigDecimal.ZERO;

    // Adresse de livraison copiée au moment de la commande
    private final String livraisonDestinataire;
    private final String livraisonVille;
    private final String livraisonQuartier;
    private final String livraisonIndications; // peut être null

    private final List<SousCommande> sousCommandes = new ArrayList<>();

    public Commande(Long idUtilisateur, String destinataire, String ville,
                    String quartier, String indications) {
        this.idUtilisateur = idUtilisateur;
        this.dateCreation = LocalDateTime.now();
        this.dateExpiration = dateCreation.plusMinutes(DELAI_EXPIRATION_MINUTES);
        this.statut = StatutCommande.EN_ATTENTE;
        this.livraisonDestinataire = destinataire;
        this.livraisonVille = ville;
        this.livraisonQuartier = quartier;
        this.livraisonIndications = indications;
    }

    // Reconstruction : utilisé par le DAO (il ajoute ensuite les sous-commandes)
    public Commande(Long id, Long idUtilisateur, LocalDateTime dateCreation,
                    LocalDateTime dateExpiration, StatutCommande statut,
                    BigDecimal montantTotal, String destinataire, String ville,
                    String quartier, String indications) {
        this.id = id;
        this.idUtilisateur = idUtilisateur;
        this.dateCreation = dateCreation;
        this.dateExpiration = dateExpiration;
        this.statut = statut;
        this.montantTotal = montantTotal;
        this.livraisonDestinataire = destinataire;
        this.livraisonVille = ville;
        this.livraisonQuartier = quartier;
        this.livraisonIndications = indications;
    }

    public void ajouterSousCommande(SousCommande sc) {
        sousCommandes.add(sc);
        montantTotal = calculerMontantTotal();
    }

    public BigDecimal calculerMontantTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (SousCommande sc : sousCommandes) {
            total = total.add(sc.calculerSousTotal());
        }
        return total;
    }

    // RG-06
    public boolean estExpiree(LocalDateTime maintenant) {
        return statut == StatutCommande.EN_ATTENTE && maintenant.isAfter(dateExpiration);
    }

    public void expirer() {
        if (statut != StatutCommande.EN_ATTENTE) {
            throw new CommandeInvalideException("Seule une commande non payée peut expirer.");
        }
        statut = StatutCommande.EXPIREE;
        for (SousCommande sc : sousCommandes) {
            sc.changerStatut(StatutSousCommande.ANNULEE);
        }
    }

    public void marquerPayee() {
        if (statut != StatutCommande.EN_ATTENTE) {
            throw new CommandeInvalideException("Cette commande ne peut pas être payée.");
        }
        statut = StatutCommande.PAYEE;
        for (SousCommande sc : sousCommandes) {
            sc.changerStatut(StatutSousCommande.PAYEE);
        }
    }

    // RG-11 : refus si une sous-commande est EXPEDIEE ou LIVREE
    public void annuler() {
        if (statut == StatutCommande.ANNULEE || statut == StatutCommande.EXPIREE) {
            throw new CommandeInvalideException("Cette commande est déjà annulée ou expirée.");
        }
        for (SousCommande sc : sousCommandes) {
            if (sc.estExpediee()) {
                throw new CommandeInvalideException(
                    "Impossible d'annuler : une sous-commande est déjà expédiée.");
            }
        }
        statut = StatutCommande.ANNULEE;
        for (SousCommande sc : sousCommandes) {
            sc.changerStatut(StatutSousCommande.ANNULEE);
        }
    }

    // RG-12 : LIVREE quand toutes les sous-commandes le sont
    public void recalculerStatut() {
        if (sousCommandes.isEmpty()) {
            return;
        }
        for (SousCommande sc : sousCommandes) {
            if (sc.getStatut() != StatutSousCommande.LIVREE) {
                return;
            }
        }
        statut = StatutCommande.LIVREE;
    }

    public Long getId() { return id; }
    public Long getIdUtilisateur() { return idUtilisateur; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public LocalDateTime getDateExpiration() { return dateExpiration; }
    public StatutCommande getStatut() { return statut; }
    public BigDecimal getMontantTotal() { return montantTotal; }
    public String getLivraisonDestinataire() { return livraisonDestinataire; }
    public String getLivraisonVille() { return livraisonVille; }
    public String getLivraisonQuartier() { return livraisonQuartier; }
    public String getLivraisonIndications() { return livraisonIndications; }
    public List<SousCommande> getSousCommandes() {
        return Collections.unmodifiableList(sousCommandes);
    }

    public void setId(Long id) { this.id = id; }
}
