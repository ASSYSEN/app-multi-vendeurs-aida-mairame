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
import java.util.Optional;

public class ReleveDaoJdbc implements ReleveDao {
    private static final String REQUETE = "SELECT b.nom AS nom_boutique, r.id_commande, "
            + "r.id_sous_commande, r.id_ligne_commande, r.date_paiement, r.id_produit, r.nom_produit, "
            + "r.quantite, r.prix_unitaire, r.montant_brut, r.taux_commission, r.montant_commission, "
            + "r.montant_net_vendeur, r.statut FROM boutique b LEFT JOIN ("
            + "SELECT sc.id_boutique, c.id_commande, sc.id_sous_commande, lc.id_ligne_commande, "
            + "p.date_paiement, pr.id_produit, pr.nom AS nom_produit, lc.quantite, lc.prix_unitaire, "
            + "(lc.prix_unitaire * lc.quantite) AS montant_brut, lc.taux_commission, "
            + "lc.montant_commission, lc.montant_net_vendeur, sc.statut "
            + "FROM ligne_commande lc "
            + "JOIN sous_commande sc ON sc.id_sous_commande = lc.id_sous_commande "
            + "JOIN commande c ON c.id_commande = sc.id_commande "
            + "JOIN paiement p ON p.id_commande = c.id_commande "
            + "AND p.statut = 'ACCEPTE' AND p.date_paiement IS NOT NULL "
            + "JOIN offre o ON o.id_offre = lc.id_offre "
            + "JOIN produit pr ON pr.id_produit = o.id_produit "
            + "WHERE sc.statut IN ('PAYEE', 'EN_PREPARATION', 'EXPEDIEE', 'LIVREE') "
            + "AND p.date_paiement >= ? AND p.date_paiement < ?"
            + ") r ON r.id_boutique = b.id_boutique "
            + "WHERE b.id_utilisateur = ? AND b.statut = 'VALIDEE' "
            + "ORDER BY r.date_paiement, r.id_commande, r.id_sous_commande, r.id_ligne_commande";

    @Override
    public Optional<ReleveDonnees> charger(Connection cx, Long idVendeur,
                                 LocalDateTime debutInclus, LocalDateTime finExclusive) throws SQLException {
        ArrayList<LigneReleve> lignes = new ArrayList<>();
        String nomBoutique = null;
        try (PreparedStatement pstmt = cx.prepareStatement(REQUETE)) {
            pstmt.setTimestamp(1, Timestamp.valueOf(debutInclus));
            pstmt.setTimestamp(2, Timestamp.valueOf(finExclusive));
            pstmt.setLong(3, idVendeur);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    nomBoutique = rs.getString("nom_boutique");
                    if (rs.getObject("id_commande") == null) continue;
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
        return nomBoutique == null ? Optional.empty() : Optional.of(new ReleveDonnees(nomBoutique, lignes));
    }
}
