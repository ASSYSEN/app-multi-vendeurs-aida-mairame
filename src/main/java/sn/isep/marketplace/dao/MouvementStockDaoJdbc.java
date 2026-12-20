package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.MouvementStock;
import sn.isep.marketplace.modele.TypeMouvement;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class MouvementStockDaoJdbc implements MouvementStockDao {
    private static final int TAILLE_MAX = 50;

    @Override
    public MouvementStock enregistrer(Connection cx, MouvementStock mouvement) throws SQLException {
        String requete = "INSERT INTO mouvement_stock (type, quantite, commentaire, id_offre) "
                + "VALUES (?, ?, ?, ?)";
        try (PreparedStatement pstmt = cx.prepareStatement(requete, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, mouvement.getType().name());
            pstmt.setInt(2, mouvement.getQuantite());
            pstmt.setString(3, mouvement.getCommentaire());
            pstmt.setLong(4, mouvement.getOffreId());
            if (pstmt.executeUpdate() != 1) throw new SQLException("L'enregistrement du mouvement a échoué.");
            try (ResultSet cles = pstmt.getGeneratedKeys()) {
                if (!cles.next()) throw new SQLException("La base n'a pas renvoyé l'identifiant du mouvement.");
                mouvement.setId(cles.getLong(1));
            }
        }
        return mouvement;
    }

    @Override
    public List<MouvementStock> listerParOffre(Connection cx, Long offreId, int offset, int taille)
            throws SQLException {
        if (offset < 0) throw new IllegalArgumentException("Le décalage de pagination ne peut pas être négatif.");
        int tailleLimitee = Math.max(1, Math.min(taille, TAILLE_MAX));
        String requete = "SELECT id_mouvement, type, quantite, date_mouvement, commentaire, id_offre "
                + "FROM mouvement_stock WHERE id_offre = ? "
                + "ORDER BY date_mouvement DESC, id_mouvement DESC LIMIT ? OFFSET ?";
        List<MouvementStock> mouvements = new ArrayList<>();
        try (PreparedStatement pstmt = cx.prepareStatement(requete)) {
            pstmt.setLong(1, offreId);
            pstmt.setInt(2, tailleLimitee);
            pstmt.setInt(3, offset);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Timestamp date = rs.getTimestamp("date_mouvement");
                    mouvements.add(new MouvementStock(rs.getLong("id_mouvement"),
                            TypeMouvement.valueOf(rs.getString("type")), rs.getInt("quantite"),
                            date == null ? null : date.toLocalDateTime(), rs.getString("commentaire"),
                            rs.getLong("id_offre")));
                }
            }
        }
        return mouvements;
    }
}
