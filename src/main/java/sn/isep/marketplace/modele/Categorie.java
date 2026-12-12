package sn.isep.marketplace.modele;

import java.math.BigDecimal;

public class Categorie {
    private Long id;
    private String nom;
    private String description;
    private BigDecimal tauxCommission;
    private Long parentId;

    public Categorie(String nom, String description, BigDecimal taux, Long parentId) {
        this(null, nom, description, taux, parentId);
    }

    public Categorie(Long id, String nom, String description, BigDecimal taux, Long parentId) {
        this.id = id;
        this.nom = nom;
        this.description = description;
        this.tauxCommission = taux;
        this.parentId = parentId;
    }

    public Long getId() {
        return this.id;
    }

    public String getNom() {
        return this.nom;
    }

    public String getDescription() {
        return this.description;
    }

    public Long getParentId() {
        return this.parentId;
    }

    public BigDecimal getTauxCommission() {
        return this.tauxCommission;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public void setNom(String n) {
        this.nom = n;
    }

    public void setDescription(String desc) {
        this.description = desc;
    }

    public void setTauxCommission(BigDecimal taux) {
        this.tauxCommission = taux;
    }
}
