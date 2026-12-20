package sn.isep.marketplace.modele;

public class AdresseLivraison {
    private Long id;
    private String ville;
    private String quartier;
    private String indications;
    private boolean parDefaut;
    private Long idUtilisateur;

    public AdresseLivraison(String ville, String quartier, String indications,
                            boolean parDefaut, Long idUtilisateur) {
        this(null, ville, quartier, indications, parDefaut, idUtilisateur);
    }

    public AdresseLivraison(Long id, String ville, String quartier, String indications,
                            boolean parDefaut, Long idUtilisateur) {
        this.id = id;
        this.ville = ville;
        this.quartier = quartier;
        this.indications = indications;
        this.parDefaut = parDefaut;
        this.idUtilisateur = idUtilisateur;
    }

    public Long getId() { return id; }
    public String getVille() { return ville; }
    public String getQuartier() { return quartier; }
    public String getIndications() { return indications; }
    public boolean isParDefaut() { return parDefaut; }
    public Long getIdUtilisateur() { return idUtilisateur; }
    public void setId(Long id) { this.id = id; }
    public void setVille(String ville) { this.ville = ville; }
    public void setQuartier(String quartier) { this.quartier = quartier; }
    public void setIndications(String indications) { this.indications = indications; }
    public void setParDefaut(boolean parDefaut) { this.parDefaut = parDefaut; }
    public void setIdUtilisateur(Long idUtilisateur) { this.idUtilisateur = idUtilisateur; }
}
