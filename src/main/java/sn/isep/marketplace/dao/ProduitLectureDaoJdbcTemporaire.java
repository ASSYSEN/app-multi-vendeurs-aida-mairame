package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.Produit;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Implémentation JDBC provisoire des lectures de produits du catalogue. */
public class ProduitLectureDaoJdbcTemporaire implements ProduitLectureDaoTemporaire {
    private static final String COLONNES_PRODUIT =
            "id_produit, nom, description, marque, id_categorie";

    private Produit construireProduit(ResultSet rs) throws SQLException {
        return new Produit(
                rs.getLong("id_produit"),
                rs.getString("nom"),
                rs.getString("description"),
                rs.getString("marque"),
                rs.getLong("id_categorie"));
    }

    @Override
    public Optional<Produit> trouverParId(Connection cx, Long id) throws SQLException {
        String requete = "SELECT " + COLONNES_PRODUIT + " FROM produit WHERE id_produit = ?";
        try (PreparedStatement pstmt = cx.prepareStatement(requete)) {
            pstmt.setLong(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() ? Optional.of(construireProduit(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Produit> listerTous(Connection cx) throws SQLException {
        String requete = "SELECT " + COLONNES_PRODUIT + " FROM produit ORDER BY nom, id_produit";
        List<Produit> produits = new ArrayList<>();
        try (PreparedStatement pstmt = cx.prepareStatement(requete);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                produits.add(construireProduit(rs));
            }
        }
        return produits;
    }
}
