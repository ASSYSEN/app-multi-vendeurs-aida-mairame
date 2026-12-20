package sn.isep.marketplace.dao;

import java.util.List;
import java.util.Optional;

import sn.isep.marketplace.modele.Produit;

public interface ProduitDao {

    Produit enregistrer(Produit produit);

    Optional<Produit> trouverParId(Long id);

    List<Produit> listerParCategorie(Long categorieId);

    List<Produit> listerTous();
}
