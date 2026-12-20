package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.LigneReleve;
import sn.isep.marketplace.modele.StatutSousCommande;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ReleveDaoJdbc implements ReleveDao {
    private static final String REQUETE = "SELECT c.id_commande, sc.id_sous_commande, "
            + "lc.id_ligne_commande, p.date_paiement, pr.id_produit, pr.nom AS nom_produit, "
            + "lc.quantite, lc.prix_unitaire, (lc.prix_unitaire * lc.quantite) AS montant_brut, "
            + "lc.taux_commission, lc.montant_commission, lc.montant_net_vendeur, sc.statut "
            + "FROM ligne_commande lc "
            + "JOIN sous_commande sc ON sc.id_sous_commande = lc.id_sous_commande "
            + "JOIN commande c ON c.id_commande = sc.id_commande "
            + "JOIN paiement p ON p.id_commande = c.id_commande "
            + "AND p.statut = 'ACCEPTE' AND p.date_paiement IS NOT NULL "
            + "JOIN offre o ON o.id_offre = lc.id_offre "
            + "JOIN produit pr ON pr.id_produit = o.id_produit "
            + "JOIN boutique b ON b.id_boutique = sc.id_boutique "
            + "WHERE b.id_utilisateur = ? AND b.statut = 'VALIDEE' "
            + "AND sc.statut IN ('PAYEE', 'EN_PREPARATION', 'EXPEDIEE', 'LIVREE') "
            + "AND p.date_paiement >= ? AND p.date_paiement < ? "
            + "ORDER BY p.date_paiement, c.id_commande, sc.id_sous_commande, lc.id_ligne_commande";

    @Override
    public List<LigneReleve> listerLignes(Connection cx, Long idVendeur,
                                          LocalDateTime debutInclus,
                                          LocalDateTime finExclusive) throws SQLException {
        List<LigneReleve> lignes = new ArrayList<>();
        try (PreparedStatement pstmt = cx.prepareStatement(REQUETE)) {
            pstmt.setLong(1, idVendeur);
            pstmt.setTimestamp(2, Timestamp.valueOf(debutInclus));
            pstmt.setTimestamp(3, Timestamp.valueOf(finExclusive));
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    lignes.add(new LigneReleve(rs.getLong("id_commande"),
                            rs.getLong("id_sous_commande"), rs.getLong("id_ligne_commande"),
                            rs.getTimestamp("date_paiement").toLocalDateTime(),
                            rs.getLong("id_produit"), rs.getString("nom_produit"),
                            rs.getInt("quantite"), rs.getBigDecimal("prix_unitaire"),
                            rs.getBigDecimal("montant_brut"), rs.getBigDecimal("taux_commission"),
                            rs.getBigDecimal("montant_commission"), rs.getBigDecimal("montant_net_vendeur"),
                            StatutSousCommande.valueOf(rs.getString("statut"))));
                }
            }
        }
        return lignes;
    }
}
