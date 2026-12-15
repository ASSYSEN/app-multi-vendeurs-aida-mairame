package sn.isep.marketplace.modele;

public class LignePanier {

    private Long id;
    private final Long idOffre;
    private int quantite;

    public LignePanier(Long idOffre, int quantite) {
        this(null, idOffre, quantite);
    }

    public LignePanier(Long id, Long idOffre, int quantite) {
        this.id = id;
        this.idOffre = idOffre;
        this.quantite = quantite;
    }

    public Long getId() { return id; }
    public Long getIdOffre() { return idOffre; }
    public int getQuantite() { return quantite; }

    public void setId(Long id) { this.id = id; }
    public void setQuantite(int quantite) { this.quantite = quantite; }
}