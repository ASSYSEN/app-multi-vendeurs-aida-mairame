package sn.isep.marketplace.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.Optional;

import sn.isep.marketplace.modele.LignePanier;
import sn.isep.marketplace.modele.Panier;

public class PanierDaoJdbc implements PanierDao {

    @Override
    public Optional<Panier> trouverParUtilisateur(Connection cx, Long idUtilisateur)
            throws SQLException {
        String req = "SELECT id_panier, date_creation FROM panier WHERE id_utilisateur = ?";
        Panier panier;
        try (PreparedStatement pstmt = cx.prepareStatement(req)) {
            pstmt.setLong(1, idUtilisateur);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                panier = new Panier(
                    rs.getLong("id_panier"),
                    idUtilisateur,
                    rs.getTimestamp("date_creation").toLocalDateTime());
            }
        }
        String reqLignes = "SELECT id_ligne_panier, id_offre, quantite FROM ligne_panier "
            + "WHERE id_panier = ? ORDER BY id_ligne_panier";
        try (PreparedStatement pstmt = cx.prepareStatement(reqLignes)) {
            pstmt.setLong(1, panier.getId());
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    panier.chargerLigne(new LignePanier(
                        rs.getLong("id_ligne_panier"),
                        rs.getLong("id_offre"),
                        rs.getInt("quantite")));
                }
            }
        }
        return Optional.of(panier);
    }

    @Override
    public Panier enregistrer(Connection cx, Panier panier) throws SQLException {
        String req = "INSERT INTO panier (date_creation, id_utilisateur) VALUES (?,?)";
        try (PreparedStatement pstmt = cx.prepareStatement(req, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setTimestamp(1, Timestamp.valueOf(panier.getDateCreation()));
            pstmt.setLong(2, panier.getIdUtilisateur());
            if (pstmt.executeUpdate() != 1) {
                throw new SQLException("L'ajout du panier a échoué.");
            }
            try (ResultSet cles = pstmt.getGeneratedKeys()) {
                if (cles.next()) {
                    panier.setId(cles.getLong(1));
                    return panier;
                }
                throw new SQLException("La base n'a pas renvoyé l'identifiant généré.");
            }
        }
    }

    @Override
    public void sauvegarderLignes(Connection cx, Panier panier) throws SQLException {
        try (PreparedStatement suppr = cx.prepareStatement(
                "DELETE FROM ligne_panier WHERE id_panier = ?")) {
            suppr.setLong(1, panier.getId());
            suppr.executeUpdate();
        }
        String req = "INSERT INTO ligne_panier (quantite, id_panier, id_offre) VALUES (?,?,?)";
        try (PreparedStatement pstmt = cx.prepareStatement(req)) {
            for (LignePanier l : panier.getLignes()) {
                pstmt.setInt(1, l.getQuantite());
                pstmt.setLong(2, panier.getId());
                pstmt.setLong(3, l.getIdOffre());
                pstmt.addBatch();
            }
            pstmt.executeBatch();
        }
    }
}