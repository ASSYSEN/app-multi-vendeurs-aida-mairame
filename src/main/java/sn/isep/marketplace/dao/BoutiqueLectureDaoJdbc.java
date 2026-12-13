package sn.isep.marketplace.dao;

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

/** Implémentation JDBC des lectures de boutique utilisées par le service Offre. */
public class BoutiqueLectureDaoJdbc implements BoutiqueLectureDao {
    private static final String COLONNES_BOUTIQUE = "id_boutique, nom, description, statut, "
            + "coordonnees_reversement, taux_commission, id_utilisateur";

    private Boutique construireBoutique(ResultSet rs) throws SQLException {
        return new Boutique(
                rs.getLong("id_boutique"),
                rs.getString("nom"),
                rs.getString("description"),
                StatutBoutique.valueOf(rs.getString("statut")),
                rs.getString("coordonnees_reversement"),
                rs.getBigDecimal("taux_commission"),
                rs.getLong("id_utilisateur"));
    }

    @Override
    public Boutique enregistrer(Connection cx, Boutique boutique) throws SQLException {
        String requete = "INSERT INTO boutique "
                + "(nom, description, statut, coordonnees_reversement, taux_commission, id_utilisateur) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try (PreparedStatement pstmt = cx.prepareStatement(requete, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, boutique.getNom());
            pstmt.setString(2, boutique.getDescription());
            pstmt.setString(3, boutique.getStatut().name());
            pstmt.setString(4, boutique.getCoordonneesReversement());
            pstmt.setBigDecimal(5, boutique.getTauxCommission());
            pstmt.setLong(6, boutique.getProprietaireId());

            if (pstmt.executeUpdate() != 1) {
                throw new SQLException("L'enregistrement de la boutique a échoué.");
            }

            try (ResultSet cles = pstmt.getGeneratedKeys()) {
                if (!cles.next()) {
                    throw new SQLException("La base n'a pas renvoyé l'identifiant de la boutique.");
                }
                boutique.setId(cles.getLong(1));
                return boutique;
            }
        }
    }

    @Override
    public void mettreAJour(Connection cx, Boutique boutique) throws SQLException {
        if (boutique.getId() == null || boutique.getId() <= 0) {
            throw new IllegalArgumentException("L'identifiant de la boutique est obligatoire pour la modifier.");
        }

        String requete = "UPDATE boutique SET nom = ?, description = ?, statut = ?, "
                + "coordonnees_reversement = ?, taux_commission = ?, id_utilisateur = ? "
                + "WHERE id_boutique = ?";
        try (PreparedStatement pstmt = cx.prepareStatement(requete)) {
            pstmt.setString(1, boutique.getNom());
            pstmt.setString(2, boutique.getDescription());
            pstmt.setString(3, boutique.getStatut().name());
            pstmt.setString(4, boutique.getCoordonneesReversement());
            pstmt.setBigDecimal(5, boutique.getTauxCommission());
            pstmt.setLong(6, boutique.getProprietaireId());
            pstmt.setLong(7, boutique.getId());

            int lignesModifiees = pstmt.executeUpdate();
            if (lignesModifiees == 0 && trouverParId(cx, boutique.getId()).isEmpty()) {
                throw new SQLException("Aucune boutique trouvée avec cet identifiant.");
            }
        }
    }

    @Override
    public Optional<Boutique> trouverParId(Connection cx, Long id) throws SQLException {
        String requete = "SELECT " + COLONNES_BOUTIQUE + " FROM boutique WHERE id_boutique = ?";

        try (PreparedStatement pstmt = cx.prepareStatement(requete)) {
            pstmt.setLong(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }

                Boutique boutique = construireBoutique(rs);
                return Optional.of(boutique);
            }
        }
    }

    @Override
    public Optional<Boutique> trouverParProprietaire(Connection cx, Long idUtilisateur) throws SQLException {
        String requete = "SELECT " + COLONNES_BOUTIQUE + " FROM boutique WHERE id_utilisateur = ?";
        try (PreparedStatement pstmt = cx.prepareStatement(requete)) {
            pstmt.setLong(1, idUtilisateur);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }

                Boutique boutique = construireBoutique(rs);
                return Optional.of(boutique);
            }
        }
    }

    @Override
    public List<Boutique> listerParStatut(Connection cx, StatutBoutique statut, int page, int taille)
            throws SQLException {
        if (statut == null) {
            throw new IllegalArgumentException("Le statut de boutique est obligatoire.");
        }
        if (page < 0 || taille <= 0) {
            throw new IllegalArgumentException("La page doit être positive ou nulle et la taille strictement positive.");
        }

        int offset;
        try {
            offset = Math.multiplyExact(page, taille);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("La pagination demandée est trop grande.", e);
        }

        String requete = "SELECT " + COLONNES_BOUTIQUE + " FROM boutique "
                + "WHERE statut = ? ORDER BY id_boutique LIMIT ? OFFSET ?";
        List<Boutique> boutiques = new ArrayList<>();
        try (PreparedStatement pstmt = cx.prepareStatement(requete)) {
            pstmt.setString(1, statut.name());
            pstmt.setInt(2, taille);
            pstmt.setInt(3, offset);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    boutiques.add(construireBoutique(rs));
                }
            }
        }
        return boutiques;
    }
}
