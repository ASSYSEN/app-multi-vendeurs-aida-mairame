 package sn.isep.marketplace.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.StatutBoutique;
import sn.isep.marketplace.util.ConnexionPool;

public class BoutiqueDaoJdbc implements BoutiqueDao {

    private static final int TAILLE_MAX = 50;

    private static final String COLONNES =
        "id_boutique, nom, description, statut, coordonnees_reversement, "
        + "taux_commission, id_utilisateur";

    @Override
    public Boutique enregistrer(Boutique boutique) {
        String sql = "INSERT INTO boutique "
            + "(nom, description, statut, coordonnees_reversement, "
            + "taux_commission, id_utilisateur) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection cn = ConnexionPool.getConnexion();
             PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, boutique.getNom());
            ps.setString(2, boutique.getDescription());
            ps.setString(3, boutique.getStatut().name());
            ps.setString(4, boutique.getCoordonneesReversement());
            ps.setBigDecimal(5, boutique.getTauxCommission()); // peut être null
            ps.setLong(6, boutique.getProprietaireId());
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (cles.next()) {
                    boutique.setId(cles.getLong(1));
                }
            }
            return boutique;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de l'enregistrement de la boutique", e);
        }
    }

    @Override
    public void mettreAJour(Boutique boutique) {
        String sql = "UPDATE boutique SET nom = ?, description = ?, statut = ?, "
            + "coordonnees_reversement = ?, taux_commission = ? WHERE id_boutique = ?";
        try (Connection cn = ConnexionPool.getConnexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, boutique.getNom());
            ps.setString(2, boutique.getDescription());
            ps.setString(3, boutique.getStatut().name());
            ps.setString(4, boutique.getCoordonneesReversement());
            ps.setBigDecimal(5, boutique.getTauxCommission());
            ps.setLong(6, boutique.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la mise à jour de la boutique", e);
        }
    }

    @Override
    public Optional<Boutique> trouverParId(Long id) {
        String sql = "SELECT " + COLONNES + " FROM boutique WHERE id_boutique = ?";
        try (Connection cn = ConnexionPool.getConnexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(versBoutique(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la recherche de la boutique", e);
        }
    }

    @Override
    public Optional<Boutique> trouverParProprietaire(Long proprietaireId) {
        String sql = "SELECT " + COLONNES + " FROM boutique WHERE id_utilisateur = ?";
        try (Connection cn = ConnexionPool.getConnexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, proprietaireId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(versBoutique(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la recherche par propriétaire", e);
        }
    }

    @Override
    public List<Boutique> listerParStatut(StatutBoutique statut, int page, int taille) {
        int limite = Math.min(taille, TAILLE_MAX);
        int decalage = page * limite;
        String sql = "SELECT " + COLONNES + " FROM boutique WHERE statut = ? "
            + "ORDER BY id_boutique LIMIT ? OFFSET ?";
        List<Boutique> resultat = new ArrayList<>();
        try (Connection cn = ConnexionPool.getConnexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, statut.name());
            ps.setInt(2, limite);
            ps.setInt(3, decalage);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultat.add(versBoutique(rs));
                }
            }
            return resultat;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la liste des boutiques", e);
        }
    }

    private Boutique versBoutique(ResultSet rs) throws SQLException {
        BigDecimal taux = rs.getBigDecimal("taux_commission"); // null si NULL en base
        return new Boutique(
            rs.getLong("id_boutique"),
            rs.getString("nom"),
            rs.getString("description"),
            StatutBoutique.valueOf(rs.getString("statut")),
            rs.getString("coordonnees_reversement"),
            taux,
            rs.getLong("id_utilisateur"));
    }
}