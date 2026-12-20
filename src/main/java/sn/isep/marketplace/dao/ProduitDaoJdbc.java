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
import java.util.LinkedHashMap;
import java.util.Map;

public class ProduitDaoJdbc implements ProduitDao {
    private final ConnexionBd db;

    public ProduitDaoJdbc(ConnexionBd db) {
        this.db = db;
    }

    @Override
    public Produit enregistrer(Connection cx, Produit produit) throws SQLException {
        String req = "INSERT INTO produit (nom, description, marque, id_categorie) VALUES (?,?,?,?)";
        try (PreparedStatement pstmt = cx.prepareStatement(req, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, produit.getNom());
            pstmt.setString(2, produit.getDescription());
            pstmt.setString(3, produit.getMarque());
            pstmt.setLong(4, produit.getCategorieId());
            if (pstmt.executeUpdate() != 1) throw new SQLException("L'ajout du produit a échoué.");
            try (ResultSet cles = pstmt.getGeneratedKeys()) {
                if (!cles.next()) throw new SQLException("La base n'a pas renvoyé l'identifiant généré.");
                produit.setId(cles.getLong(1));
            }
        }
        String reqAttribut = "INSERT INTO attribut_produit (nom, valeur, id_produit) VALUES (?,?,?)";
        try (PreparedStatement pstmt = cx.prepareStatement(reqAttribut)) {
            for (var attribut : produit.getAttributs()) {
                pstmt.setString(1, attribut.getNom());
                pstmt.setString(2, attribut.getValeur());
                pstmt.setLong(3, produit.getId());
                pstmt.addBatch();
            }
            if (!produit.getAttributs().isEmpty()) pstmt.executeBatch();
        }
        return produit;
    }

    @Override
    public Optional<Produit> trouverParId(Long id) {
        String req = selectComplet() + " WHERE p.id_produit = ? ORDER BY a.id_attribut";
        try (Connection cx = db.ouvrir(); PreparedStatement pstmt = cx.prepareStatement(req)) {
            pstmt.setLong(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                List<Produit> produits = construireProduits(rs);
                return produits.stream().findFirst();
            }
        } catch (SQLException e) {
            throw new AccesDonneesException("Impossible de récupérer le produit.", e);
        }
    }

    @Override
    public List<Produit> listerParCategorie(Long categorieId) {
        String req = selectComplet() + " WHERE p.id_categorie = ? ORDER BY p.nom, p.id_produit, a.id_attribut";
        try (Connection cx = db.ouvrir(); PreparedStatement pstmt = cx.prepareStatement(req)) {
            pstmt.setLong(1, categorieId);
            try (ResultSet rs = pstmt.executeQuery()) {
                return construireProduits(rs);
            }
        } catch (SQLException e) {
            throw new AccesDonneesException("Impossible de lister les produits de cette catégorie.", e);
        }
    }

    @Override
    public List<Produit> listerTous() {
        String req = selectComplet() + " ORDER BY p.nom, p.id_produit, a.id_attribut";
        try (Connection cx = db.ouvrir();
             PreparedStatement pstmt = cx.prepareStatement(req);
             ResultSet rs = pstmt.executeQuery()) {
            return construireProduits(rs);
        } catch (SQLException e) {
            throw new AccesDonneesException("Impossible de récupérer les produits.", e);
        }
    }

    @Override
    public List<Produit> rechercherParNom(String texte) {
        String req = selectComplet()
                + " INNER JOIN (SELECT id_produit FROM produit WHERE LOWER(nom) LIKE LOWER(?) "
                + "ORDER BY nom, id_produit LIMIT 20) resultats ON resultats.id_produit = p.id_produit "
                + "ORDER BY p.nom, p.id_produit, a.id_attribut";
        try (Connection cx = db.ouvrir(); PreparedStatement pstmt = cx.prepareStatement(req)) {
            pstmt.setString(1, "%" + texte + "%");
            try (ResultSet rs = pstmt.executeQuery()) {
                return construireProduits(rs);
            }
        } catch (SQLException e) {
            throw new AccesDonneesException("Impossible de rechercher les produits.", e);
        }
    }

    private static String selectComplet() {
        return "SELECT p.id_produit, p.nom, p.description, p.marque, p.id_categorie, "
                + "a.id_attribut AS id_attribut, a.nom AS nom_attribut, a.valeur AS valeur_attribut "
                + "FROM produit p LEFT JOIN attribut_produit a ON a.id_produit = p.id_produit";
    }

    private static List<Produit> construireProduits(ResultSet rs) throws SQLException {
        Map<Long, Produit> produits = new LinkedHashMap<>();
        while (rs.next()) {
            Long id = rs.getLong("id_produit");
            Produit produit = produits.get(id);
            if (produit == null) {
                produit = construireProduit(rs);
                produits.put(id, produit);
            }
            long idAttribut = rs.getLong("id_attribut");
            if (!rs.wasNull()) produit.ajouterAttribut(rs.getString("nom_attribut"), rs.getString("valeur_attribut"));
        }
        return new ArrayList<>(produits.values());
    }

    private static Produit construireProduit(ResultSet rs) throws SQLException {
        return new Produit(rs.getLong("id_produit"), rs.getString("nom"),
                rs.getString("description"), rs.getString("marque"), rs.getLong("id_categorie"));
    }
}
