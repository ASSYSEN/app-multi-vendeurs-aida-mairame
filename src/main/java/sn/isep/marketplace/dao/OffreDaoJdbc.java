package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.EtatOffre;
import sn.isep.marketplace.modele.Offre;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Implémentation JDBC du DAO des offres. */
public class OffreDaoJdbc implements OffreDao {
    private static final String COLONNES_OFFRE = "id_offre, prix, stock_physique, stock_reserve, "
            + "seuil_alerte, etat, actif, version, date_creation, id_produit, id_boutique";

    private Offre construireOffre(ResultSet rs) throws SQLException {
        Timestamp dateCreation = rs.getTimestamp("date_creation");
        return new Offre(
                rs.getLong("id_offre"),
                rs.getBigDecimal("prix"),
                rs.getInt("stock_physique"),
                rs.getInt("stock_reserve"),
                rs.getInt("seuil_alerte"),
                EtatOffre.valueOf(rs.getString("etat")),
                rs.getBoolean("actif"),
                rs.getLong("version"),
                dateCreation == null ? null : dateCreation.toLocalDateTime(),
                rs.getLong("id_produit"),
                rs.getLong("id_boutique"));
    }

    @Override
    public Offre enregistrer(Connection cx, Offre offre) throws SQLException {
        String requete = "INSERT INTO offre "
                + "(prix, stock_physique, stock_reserve, seuil_alerte, etat, actif, id_produit, id_boutique) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement pstmt = cx.prepareStatement(requete, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setBigDecimal(1, offre.getPrix());
            pstmt.setInt(2, offre.getStockPhysique());
            pstmt.setInt(3, offre.getStockReserve());
            pstmt.setInt(4, offre.getSeuilAlerte());
            pstmt.setString(5, offre.getEtat().name());
            pstmt.setBoolean(6, offre.isActif());
            pstmt.setLong(7, offre.getProduitId());
            pstmt.setLong(8, offre.getBoutiqueId());

            int lignesInserees = pstmt.executeUpdate();
            if (lignesInserees != 1) {
                throw new SQLException("L'enregistrement de l'offre a échoué.");
            }

            try (ResultSet cles = pstmt.getGeneratedKeys()) {
                if (!cles.next()) {
                    throw new SQLException("La base n'a pas renvoyé l'identifiant de l'offre.");
                }
                Long idGenere = cles.getLong(1);
                return trouverParId(cx, idGenere)
                        .orElseThrow(() -> new SQLException("L'offre enregistrée est introuvable."));
            }
        }
    }

    /** Met à jour les propriétés de l'offre sans modifier le stock ni sa version. */
    @Override
    public void modifier(Connection cx, Offre offre) throws SQLException {
        if (offre.getId() == null) {
            throw new IllegalArgumentException("L'identifiant de l'offre est obligatoire pour la modifier.");
        }

        String requete = "UPDATE offre SET prix = ?, seuil_alerte = ?, actif = ? "
                + "WHERE id_offre = ?";
        try (PreparedStatement pstmt = cx.prepareStatement(requete)) {
            pstmt.setBigDecimal(1, offre.getPrix());
            pstmt.setInt(2, offre.getSeuilAlerte());
            pstmt.setBoolean(3, offre.isActif());
            pstmt.setLong(4, offre.getId());

            int lignesModifiees = pstmt.executeUpdate();
            if (lignesModifiees == 0 && trouverParId(cx, offre.getId()).isEmpty()) {
                throw new SQLException("Aucune offre trouvée avec cet identifiant.");
            }
        }
    }

    @Override
    public Optional<Offre> trouverParId(Connection cx, Long id) throws SQLException {
        String requete = "SELECT " + COLONNES_OFFRE + " FROM offre WHERE id_offre = ?";
        try (PreparedStatement pstmt = cx.prepareStatement(requete)) {
            pstmt.setLong(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() ? Optional.of(construireOffre(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Offre> listerParBoutique(Connection cx, Long boutiqueId) throws SQLException {
        String requete = "SELECT " + COLONNES_OFFRE + " FROM offre WHERE id_boutique = ? ORDER BY id_offre";
        List<Offre> offres = new ArrayList<>();
        try (PreparedStatement pstmt = cx.prepareStatement(requete)) {
            pstmt.setLong(1, boutiqueId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    offres.add(construireOffre(rs));
                }
            }
        }
        return offres;
    }

    @Override
    public List<Offre> listerParProduit(Connection cx, Long produitId) throws SQLException {
        String requete = "SELECT " + COLONNES_OFFRE + " FROM offre WHERE id_produit = ? ORDER BY id_offre";
        List<Offre> offres = new ArrayList<>();
        try (PreparedStatement pstmt = cx.prepareStatement(requete)) {
            pstmt.setLong(1, produitId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    offres.add(construireOffre(rs));
                }
            }
        }
        return offres;
    }

    @Override
    public List<Offre> listerDisponibles(Connection cx) throws SQLException {
        String requete = "SELECT " + COLONNES_OFFRE + " FROM offre "
                + "WHERE actif = TRUE AND stock_physique > stock_reserve "
                + "AND id_boutique IN (SELECT id_boutique FROM boutique WHERE statut = 'VALIDEE') "
                + "ORDER BY date_creation DESC, id_offre";
        List<Offre> offres = new ArrayList<>();
        try (PreparedStatement pstmt = cx.prepareStatement(requete);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                offres.add(construireOffre(rs));
            }
        }
        return offres;
    }

    @Override
    public boolean existeOffre(Connection cx, Long boutiqueId, Long produitId, EtatOffre etat)
            throws SQLException {
        String requete = "SELECT 1 FROM offre "
                + "WHERE id_boutique = ? AND id_produit = ? AND etat = ? LIMIT 1";
        try (PreparedStatement pstmt = cx.prepareStatement(requete)) {
            pstmt.setLong(1, boutiqueId);
            pstmt.setLong(2, produitId);
            pstmt.setString(3, etat.name());
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Enregistre les stocks uniquement si la version lue par l'appelant est encore actuelle. */
    @Override
    public boolean mettreAJourStock(Connection cx, Offre offre) throws SQLException {
        if (offre.getId() == null || offre.getVersion() == null) {
            throw new IllegalArgumentException("L'offre doit avoir un identifiant et une version pour modifier son stock.");
        }

        String requete = "UPDATE offre SET stock_physique = ?, stock_reserve = ?, version = version + 1 "
                + "WHERE id_offre = ? AND version = ?";
        try (PreparedStatement pstmt = cx.prepareStatement(requete)) {
            pstmt.setInt(1, offre.getStockPhysique());
            pstmt.setInt(2, offre.getStockReserve());
            pstmt.setLong(3, offre.getId());
            pstmt.setLong(4, offre.getVersion());

            if (pstmt.executeUpdate() != 1) {
                return false;
            }

            offre.setVersion(Math.addExact(offre.getVersion(), 1L));
            return true;
        }
    }

    @Override
    public List<Offre> listerSousSeuil(Connection cx, Long boutiqueId) throws SQLException {
        String requete = "SELECT " + COLONNES_OFFRE + " FROM offre "
                + "WHERE id_boutique = ? AND stock_physique - stock_reserve <= seuil_alerte "
                + "ORDER BY id_offre";
        List<Offre> offres = new ArrayList<>();
        try (PreparedStatement pstmt = cx.prepareStatement(requete)) {
            pstmt.setLong(1, boutiqueId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    offres.add(construireOffre(rs));
                }
            }
        }
        return offres;
    }
}
