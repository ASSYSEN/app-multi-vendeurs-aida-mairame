package sn.isep.marketplace.modele;

import java.time.LocalDateTime;

public class EvenementSuivi {
    private Long id;
    private final LocalDateTime dateHeure;
    private final StatutLivraison statut;
    private final String description;
    private final Long idExpedition;

    public EvenementSuivi(LocalDateTime dateHeure, StatutLivraison statut,
                          String description, Long idExpedition) {
        this(null, dateHeure, statut, description, idExpedition);
    }

    public EvenementSuivi(Long id, LocalDateTime dateHeure, StatutLivraison statut,
                          String description, Long idExpedition) {
        this.id = id;
        this.dateHeure = dateHeure;
        this.statut = statut;
        this.description = description;
        this.idExpedition = idExpedition;
    }

    public Long getId() { return id; }
    public LocalDateTime getDateHeure() { return dateHeure; }
    public StatutLivraison getStatut() { return statut; }
    public String getDescription() { return description; }
    public Long getIdExpedition() { return idExpedition; }
    public void setId(Long id) { this.id = id; }
}
