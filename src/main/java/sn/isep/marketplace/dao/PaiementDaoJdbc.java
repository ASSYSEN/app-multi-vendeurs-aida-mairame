package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.MethodePaiement;
import sn.isep.marketplace.modele.Paiement;
import sn.isep.marketplace.modele.StatutPaiement;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.Optional;

public class PaiementDaoJdbc implements PaiementDao {
    @Override
    public Paiement enregistrer(Connection cx, Paiement paiement) throws SQLException {
        String requete = "INSERT INTO paiement (montant, date_paiement, reference_transaction, statut, methode, id_commande) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = cx.prepareStatement(requete, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setBigDecimal(1, paiement.getMontant());
            if (paiement.getDatePaiement() == null) pstmt.setNull(2, Types.TIMESTAMP);
            else pstmt.setTimestamp(2, Timestamp.valueOf(paiement.getDatePaiement()));
            if (paiement.getReferenceTransaction() == null) pstmt.setNull(3, Types.VARCHAR);
            else pstmt.setString(3, paiement.getReferenceTransaction());
            pstmt.setString(4, paiement.getStatut().name());
            pstmt.setString(5, paiement.getMethode().name());
            pstmt.setLong(6, paiement.getCommandeId());
            if (pstmt.executeUpdate() != 1) throw new SQLException("L'enregistrement du paiement a échoué.");
            try (ResultSet cles = pstmt.getGeneratedKeys()) {
                if (!cles.next()) throw new SQLException("La base n'a pas renvoyé l'identifiant du paiement.");
                paiement.setId(cles.getLong(1));
            }
        }
        return paiement;
    }

    @Override
    public Optional<Paiement> trouverParReference(Connection cx, String reference) throws SQLException {
        String requete = "SELECT id_paiement, montant, date_paiement, reference_transaction, statut, methode, id_commande "
                + "FROM paiement WHERE reference_transaction = ?";
        try (PreparedStatement pstmt = cx.prepareStatement(requete)) {
            pstmt.setString(1, reference);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                Timestamp date = rs.getTimestamp("date_paiement");
                return Optional.of(new Paiement(rs.getLong("id_paiement"), rs.getBigDecimal("montant"),
                        date == null ? null : date.toLocalDateTime(), rs.getString("reference_transaction"),
                        StatutPaiement.valueOf(rs.getString("statut")),
                        MethodePaiement.valueOf(rs.getString("methode")), rs.getLong("id_commande")));
            }
        }
    }
}
