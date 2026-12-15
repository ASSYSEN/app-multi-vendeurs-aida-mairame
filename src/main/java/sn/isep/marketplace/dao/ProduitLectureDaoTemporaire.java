package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.Produit;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Lectures provisoires des produits nécessaires au catalogue client. */
public interface ProduitLectureDaoTemporaire {
    Optional<Produit> trouverParId(Connection cx, Long id) throws SQLException;

    List<Produit> listerTous(Connection cx) throws SQLException;
}
