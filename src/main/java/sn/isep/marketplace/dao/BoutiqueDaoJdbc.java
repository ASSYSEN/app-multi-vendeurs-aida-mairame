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

public class BoutiqueDaoJdbc implements BoutiqueDao {

    private static final int TAILLE_MAX = 50;

    private static final String COLONNES =
        "id_boutique, nom, description, statut, coordonnees_reversement, "
        + "taux_commission, id_utilisateur";

    @Override
    public Boutique enregistrer(Connection cx, Boutique boutique) throws SQLException {
        String sql = "INSERT INTO boutique "
            + "(nom, description, statut, coordonnees_reversement, "
            + "taux_commission, id_utilisateur) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = cx.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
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
        }
    }

    @Override
    public void mettreAJour(Connection cx, Boutique boutique) throws SQLException {
        String sql = "UPDATE boutique SET nom = ?, description = ?, statut = ?, "
            + "coordonnees_reversement = ?, taux_commission = ? WHERE id_boutique = ?";
        try (PreparedStatement ps = cx.prepareStatement(sql)) {
            ps.setString(1, boutique.getNom());
            ps.setString(2, boutique.getDescription());
            ps.setString(3, boutique.getStatut().name());
            ps.setString(4, boutique.getCoordonneesReversement());
            ps.setBigDecimal(5, boutique.getTauxCommission());
            ps.setLong(6, boutique.getId());
            ps.executeUpdate();
        }
    }

    @Override
    public Optional<Boutique> trouverParId(Connection cx, Long id) throws SQLException {
        String sql = "SELECT " + COLONNES + " FROM boutique WHERE id_boutique = ?";
        try (PreparedStatement ps = cx.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(versBoutique(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public Optional<Boutique> trouverParProprietaire(Connection cx, Long proprietaireId)
            throws SQLException {
        String sql = "SELECT " + COLONNES + " FROM boutique WHERE id_utilisateur = ?";
        try (PreparedStatement ps = cx.prepareStatement(sql)) {
            ps.setLong(1, proprietaireId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(versBoutique(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Boutique> listerParStatut(Connection cx, StatutBoutique statut,
                                          int page, int taille) throws SQLException {
        int limite = Math.min(taille, TAILLE_MAX);
        int decalage = page * limite;
        String sql = "SELECT " + COLONNES + " FROM boutique WHERE statut = ? "
            + "ORDER BY id_boutique LIMIT ? OFFSET ?";
        List<Boutique> resultat = new ArrayList<>();
        try (PreparedStatement ps = cx.prepareStatement(sql)) {
            ps.setString(1, statut.name());
            ps.setInt(2, limite);
            ps.setInt(3, decalage);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultat.add(versBoutique(rs));
                }
            }
        }
        return resultat;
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