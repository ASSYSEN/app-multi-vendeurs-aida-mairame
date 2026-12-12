package sn.isep.marketplace.modele;

import java.util.Objects;

public class AttributProduit {

    private final String nom;
    private final String valeur;

    public AttributProduit(String nom, String valeur) {
        this.nom = Objects.requireNonNull(nom, "Le nom de l'attribut est obligatoire");
        this.valeur = Objects.requireNonNull(valeur, "La valeur de l'attribut est obligatoire");
    }

    public String getNom() { return nom; }
    public String getValeur() { return valeur; }

    @Override
    public String toString() {
        return nom + " : " + valeur;
    }
}