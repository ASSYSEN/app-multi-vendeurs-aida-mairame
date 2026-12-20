package sn.isep.marketplace.modele;

import java.time.LocalDateTime;
import sn.isep.marketplace.service.exception.CommandeInvalideException;

public class Expedition {
    private Long id;
    private final String transporteur;
    private final String numeroSuivi;
    private LocalDateTime dateExpedition;
    private StatutLivraison statut;
    private final Long idSousCommande;

    public Expedition(String transporteur, String numeroSuivi, LocalDateTime dateExpedition,
                      StatutLivraison statut, Long idSousCommande) {
        this(null, transporteur, numeroSuivi, dateExpedition, statut, idSousCommande);
    }

    public Expedition(Long id, String transporteur, String numeroSuivi, LocalDateTime dateExpedition,
                      StatutLivraison statut, Long idSousCommande) {
        this.id = id;
        this.transporteur = transporteur;
        this.numeroSuivi = numeroSuivi;
        this.dateExpedition = dateExpedition;
        this.statut = statut;
        this.idSousCommande = idSousCommande;
    }

    public void avancerA(StatutLivraison nouveauStatut) {
        boolean valide = statut == StatutLivraison.EXPEDIEE && nouveauStatut == StatutLivraison.EN_TRANSIT
                || statut == StatutLivraison.EN_TRANSIT
                && (nouveauStatut == StatutLivraison.LIVREE || nouveauStatut == StatutLivraison.ECHEC);
        if (!valide) {
            throw new CommandeInvalideException("Cette expédition ne peut plus avancer depuis le statut " + statut + ".");
        }
        statut = nouveauStatut;
    }

    public Long getId() { return id; }
    public String getTransporteur() { return transporteur; }
    public String getNumeroSuivi() { return numeroSuivi; }
    public LocalDateTime getDateExpedition() { return dateExpedition; }
    public StatutLivraison getStatut() { return statut; }
    public Long getIdSousCommande() { return idSousCommande; }
    public void setId(Long id) { this.id = id; }
    public void setDateExpedition(LocalDateTime dateExpedition) { this.dateExpedition = dateExpedition; }
}
