package sn.isep.marketplace.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.StatutBoutique;

/** Implémentation JDBC des lectures de boutique utilisées par le service Offre. */
public class BoutiqueLectureDaoJdbc implements BoutiqueLectureDao {

    private Boutique construireBoutique(ResultSet rs) throws SQLException{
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
    public Optional<Boutique> trouverParId(Connection cx, Long id) throws SQLException {
        String requete = "SELECT id_boutique, nom, description, statut, "
                + "coordonnees_reversement, taux_commission, id_utilisateur "
                + "FROM boutique WHERE id_boutique = ?";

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
    public Optional<Boutique> trouverParProprietaire(Connection cx, Long idUtilisateur) throws SQLException{
        String requete = "SELECT id_boutique, nom, description, statut, "
                + "coordonnees_reversement, taux_commission, id_utilisateur "
                + "FROM boutique WHERE id_utilisateur = ?";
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
 }
