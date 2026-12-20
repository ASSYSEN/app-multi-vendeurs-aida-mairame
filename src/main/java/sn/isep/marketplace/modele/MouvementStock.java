package sn.isep.marketplace.modele;

import java.time.LocalDateTime;

public class MouvementStock {
    private Long id;
    private TypeMouvement type;
    private int quantite;
    private LocalDateTime dateMouvement;
    private String commentaire;
    private Long offreId;

    public MouvementStock(TypeMouvement type, int quantite, String commentaire, Long offreId) {
        this(null, type, quantite, null, commentaire, offreId);
    }

    public MouvementStock(Long id, TypeMouvement type, int quantite, LocalDateTime dateMouvement,
                          String commentaire, Long offreId) {
        this.id = id;
        this.type = type;
        this.quantite = quantite;
        this.dateMouvement = dateMouvement;
        this.commentaire = commentaire;
        this.offreId = offreId;
    }

    public Long getId() { return id; }
    public TypeMouvement getType() { return type; }
    public int getQuantite() { return quantite; }
    public LocalDateTime getDateMouvement() { return dateMouvement; }
    public String getCommentaire() { return commentaire; }
    public Long getOffreId() { return offreId; }
    public void setId(Long id) { this.id = id; }
}
