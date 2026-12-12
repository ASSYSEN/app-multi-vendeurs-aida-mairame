package sn.isep.marketplace.modele;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Produit {

    private Long id;
    private String nom;
    private String description;
    private String marque;
    private Long categorieId;
    private final List<AttributProduit> attributs = new ArrayList<>();

    public Produit(String nom, String description, String marque, Long categorieId) {
        this.nom = nom;
        this.description = description;
        this.marque = marque;
        this.categorieId = categorieId;
    }

    /** Reconstruction depuis une ligne de la base (utilisé par le DAO). */
    public Produit(Long id, String nom, String description, String marque, Long categorieId) {
        this(nom, description, marque, categorieId);
        this.id = id;
    }

    public void ajouterAttribut(String nom, String valeur) {
        attributs.add(new AttributProduit(nom, valeur));
    }

    public Long getId() { return id; }
    public String getNom() { return nom; }
    public String getDescription() { return description; }
    public String getMarque() { return marque; }
    public Long getCategorieId() { return categorieId; }
    public List<AttributProduit> getAttributs() {
        return Collections.unmodifiableList(attributs);
    }

    /** Appelé par le DAO après l'insertion, avec l'id généré par la base. */
    public void setId(Long id) { this.id = id; }
    public void setNom(String nom) { this.nom = nom; }
    public void setDescription(String description) { this.description = description; }
    public void setMarque(String marque) { this.marque = marque; }
    public void setCategorieId(Long categorieId) { this.categorieId = categorieId; }
}