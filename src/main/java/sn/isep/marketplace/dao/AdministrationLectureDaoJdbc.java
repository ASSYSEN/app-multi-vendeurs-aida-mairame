package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.BoutiqueAdminResume;
import sn.isep.marketplace.modele.CommandeAdminResume;
import sn.isep.marketplace.modele.MethodePaiement;
import sn.isep.marketplace.modele.PaiementAdminResume;
import sn.isep.marketplace.modele.StatutBoutique;
import sn.isep.marketplace.modele.StatutCommande;
import sn.isep.marketplace.modele.StatutPaiement;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class AdministrationLectureDaoJdbc implements AdministrationLectureDao {
    private static final String REQUETE_COMMANDES = "SELECT c.id_commande, u.nom AS nom_client, "
            + "c.date_creation, c.statut, c.montant_total FROM commande c "
            + "JOIN utilisateur u ON u.id_utilisateur = c.id_utilisateur "
            + "ORDER BY c.date_creation DESC, c.id_commande DESC LIMIT ?";

    private static final String REQUETE_PAIEMENTS = "SELECT p.id_paiement, p.id_commande, u.nom AS nom_client, "
            + "p.methode, p.montant, p.statut, p.date_paiement, "
            + "CASE WHEN p.statut = 'ACCEPTE' THEN COALESCE((SELECT SUM(lc.montant_commission) "
            + "FROM ligne_commande lc JOIN sous_commande sc ON sc.id_sous_commande = lc.id_sous_commande "
            + "WHERE sc.id_commande = p.id_commande "
            + "AND sc.statut IN ('PAYEE','EN_PREPARATION','EXPEDIEE','LIVREE')), 0) ELSE 0 END AS commission "
            + "FROM paiement p JOIN commande c ON c.id_commande = p.id_commande "
            + "JOIN utilisateur u ON u.id_utilisateur = c.id_utilisateur "
            + "ORDER BY p.date_paiement DESC, p.id_paiement DESC LIMIT ?";

    @Override
    public List<CommandeAdminResume> listerCommandes(Connection cx, int limite) throws SQLException {
        List<CommandeAdminResume> commandes = new ArrayList<>();
        try (PreparedStatement pstmt = cx.prepareStatement(REQUETE_COMMANDES)) {
            pstmt.setInt(1, limite);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Timestamp date = rs.getTimestamp("date_creation");
                    commandes.add(new CommandeAdminResume(rs.getLong("id_commande"), rs.getString("nom_client"),
                            date == null ? null : date.toLocalDateTime(),
                            StatutCommande.valueOf(rs.getString("statut")), rs.getBigDecimal("montant_total")));
                }
            }
        }
        return commandes;
    }

    @Override
    public List<PaiementAdminResume> listerPaiements(Connection cx, int limite) throws SQLException {
        List<PaiementAdminResume> paiements = new ArrayList<>();
        try (PreparedStatement pstmt = cx.prepareStatement(REQUETE_PAIEMENTS)) {
            pstmt.setInt(1, limite);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Timestamp date = rs.getTimestamp("date_paiement");
                    paiements.add(new PaiementAdminResume(rs.getLong("id_paiement"), rs.getLong("id_commande"),
                            rs.getString("nom_client"), MethodePaiement.valueOf(rs.getString("methode")),
                            rs.getBigDecimal("montant"), rs.getBigDecimal("commission"),
                            StatutPaiement.valueOf(rs.getString("statut")),
                            date == null ? null : date.toLocalDateTime()));
                }
            }
        }
        return paiements;
    }

    @Override
    public List<BoutiqueAdminResume> listerBoutiques(Connection cx, StatutBoutique statut) throws SQLException {
        String requete = "SELECT b.id_boutique, b.nom AS nom_boutique, u.nom AS nom_proprietaire, "
                + "b.statut, b.coordonnees_reversement FROM boutique b "
                + "JOIN utilisateur u ON u.id_utilisateur = b.id_utilisateur "
                + (statut == null ? "" : "WHERE b.statut = ? ")
                + "ORDER BY CASE b.statut WHEN 'EN_ATTENTE' THEN 0 WHEN 'SUSPENDUE' THEN 1 ELSE 2 END, "
                + "b.nom";
        List<BoutiqueAdminResume> boutiques = new ArrayList<>();
        try (PreparedStatement pstmt = cx.prepareStatement(requete)) {
            if (statut != null) pstmt.setString(1, statut.name());
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    boutiques.add(new BoutiqueAdminResume(rs.getLong("id_boutique"), rs.getString("nom_boutique"),
                            rs.getString("nom_proprietaire"), StatutBoutique.valueOf(rs.getString("statut")),
                            rs.getString("coordonnees_reversement")));
                }
            }
        }
        return boutiques;
    }
}
