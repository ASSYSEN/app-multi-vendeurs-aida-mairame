package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.Produit;
import sn.isep.marketplace.service.exception.AccesDonneesException;
import sn.isep.marketplace.util.ConnexionBd;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ProduitDaoJdbc implements ProduitDao {
    private static final String COLONNES = "id_produit, nom, description, marque, id_categorie";
    private final ConnexionBd db;

    public ProduitDaoJdbc(ConnexionBd db) {
        this.db = db;
    }

    @Override
    public Produit enregistrer(Produit produit) {
        String req = "INSERT INTO produit (nom, description, marque, id_categorie) VALUES (?,?,?,?)";
        try (Connection cx = db.ouvrir();
             PreparedStatement pstmt = cx.prepareStatement(req, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, produit.getNom());
            pstmt.setString(2, produit.getDescription());
            pstmt.setString(3, produit.getMarque());
            pstmt.setLong(4, produit.getCategorieId());
            if (pstmt.executeUpdate() != 1) throw new SQLException("L'ajout du produit a échoué.");
            try (ResultSet cles = pstmt.getGeneratedKeys()) {
                if (!cles.next()) throw new SQLException("La base n'a pas renvoyé l'identifiant généré.");
                produit.setId(cles.getLong(1));
                return produit;
            }
        } catch (SQLException e) {
            throw new AccesDonneesException("Impossible d'enregistrer le produit.", e);
        }
    }

    @Override
    public Optional<Produit> trouverParId(Long id) {
        String req = "SELECT " + COLONNES + " FROM produit WHERE id_produit = ?";
        try (Connection cx = db.ouvrir(); PreparedStatement pstmt = cx.prepareStatement(req)) {
            pstmt.setLong(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() ? Optional.of(construireProduit(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AccesDonneesException("Impossible de récupérer le produit.", e);
        }
    }

    @Override
    public List<Produit> listerParCategorie(Long categorieId) {
        String req = "SELECT " + COLONNES + " FROM produit WHERE id_categorie = ? ORDER BY nom, id_produit";
        List<Produit> produits = new ArrayList<>();
        try (Connection cx = db.ouvrir(); PreparedStatement pstmt = cx.prepareStatement(req)) {
            pstmt.setLong(1, categorieId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) produits.add(construireProduit(rs));
            }
            return produits;
        } catch (SQLException e) {
            throw new AccesDonneesException("Impossible de lister les produits de cette catégorie.", e);
        }
    }

    @Override
    public List<Produit> listerTous() {
        String req = "SELECT " + COLONNES + " FROM produit ORDER BY nom, id_produit";
        List<Produit> produits = new ArrayList<>();
        try (Connection cx = db.ouvrir();
             PreparedStatement pstmt = cx.prepareStatement(req);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) produits.add(construireProduit(rs));
            return produits;
        } catch (SQLException e) {
            throw new AccesDonneesException("Impossible de récupérer les produits.", e);
        }
    }

    private static Produit construireProduit(ResultSet rs) throws SQLException {
        return new Produit(rs.getLong("id_produit"), rs.getString("nom"),
                rs.getString("description"), rs.getString("marque"), rs.getLong("id_categorie"));
    }
}
