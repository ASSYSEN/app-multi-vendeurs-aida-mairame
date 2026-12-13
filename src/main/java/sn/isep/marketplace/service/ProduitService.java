package sn.isep.marketplace.service;

import java.util.List;

import sn.isep.marketplace.dao.ProduitDao;
import sn.isep.marketplace.modele.AttributProduit;
import sn.isep.marketplace.modele.Produit;
import sn.isep.marketplace.service.exception.ProduitInvalideException;

public class ProduitService {

    private final ProduitDao produitDao;

    public ProduitService(ProduitDao produitDao) {
        this.produitDao = produitDao;
    }

    // EF-06
    public Produit creerFiche(String nom, String description, String marque,
                              Long categorieId, List<AttributProduit> attributs) {
        exigerTexte(nom, "Le nom du produit est obligatoire.");
        exigerTexte(marque, "La marque est obligatoire.");
        if (categorieId == null) {
            throw new ProduitInvalideException("La catégorie est obligatoire.");
        }

        Produit produit = new Produit(nom.trim(), nettoyer(description),
            marque.trim(), categorieId);

        if (attributs != null) {
            for (AttributProduit a : attributs) {
                exigerTexte(a.getNom(), "Le nom d'un attribut est obligatoire.");
                exigerTexte(a.getValeur(), "La valeur d'un attribut est obligatoire.");
                produit.ajouterAttribut(a.getNom().trim(), a.getValeur().trim());
            }
        }
        return produitDao.enregistrer(produit);
    }

    private void exigerTexte(String valeur, String message) {
        if (valeur == null || valeur.isBlank()) {
            throw new ProduitInvalideException(message);
        }
    }

    private String nettoyer(String valeur) {
        return valeur == null ? null : valeur.trim();
    }
}