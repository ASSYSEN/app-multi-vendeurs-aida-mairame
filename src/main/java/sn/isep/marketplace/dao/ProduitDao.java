package sn.isep.marketplace.dao;

import java.util.List;
import java.util.Optional;
import java.sql.Connection;
import java.sql.SQLException;

import sn.isep.marketplace.modele.Produit;

public interface ProduitDao {

    Produit enregistrer(Connection cx, Produit produit) throws SQLException;

    Optional<Produit> trouverParId(Long id);

    List<Produit> listerParCategorie(Long categorieId);

    List<Produit> listerTous();

    List<Produit> rechercherParNom(String texte);
}
