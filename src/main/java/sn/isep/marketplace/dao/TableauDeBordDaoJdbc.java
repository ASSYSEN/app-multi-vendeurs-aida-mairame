package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.OffreSousSeuil;
import sn.isep.marketplace.modele.TableauDeBordAdmin;
import sn.isep.marketplace.modele.TableauDeBordVendeur;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class TableauDeBordDaoJdbc implements TableauDeBordDao {
    private static final String REQUETE_VENDEUR = "SELECT "
            + "(SELECT COUNT(*) FROM sous_commande sc "
            + "WHERE sc.id_boutique = b.id_boutique AND sc.statut IN ('PAYEE','EN_PREPARATION')) "
            + "AS sous_commandes_a_traiter, "
            + "(SELECT COUNT(*) FROM offre o WHERE o.id_boutique = b.id_boutique "
            + "AND o.seuil_alerte > 0 AND o.stock_physique - o.stock_reserve < o.seuil_alerte) "
            + "AS offres_sous_seuil, "
            + "(SELECT COALESCE(SUM(lc.prix_unitaire * lc.quantite), 0) "
            + "FROM ligne_commande lc "
            + "JOIN sous_commande sc ON sc.id_sous_commande = lc.id_sous_commande "
            + "JOIN (SELECT id_commande, MIN(id_paiement) AS id_paiement FROM paiement "
            + "WHERE statut = 'ACCEPTE' GROUP BY id_commande) pa ON pa.id_commande = sc.id_commande "
            + "JOIN paiement p ON p.id_paiement = pa.id_paiement "
            + "WHERE sc.id_boutique = b.id_boutique "
            + "AND sc.statut IN ('PAYEE','EN_PREPARATION','EXPEDIEE','LIVREE') "
            + "AND p.date_paiement >= ? AND p.date_paiement < ?) AS chiffre_affaires_mois "
            + "FROM boutique b WHERE b.id_utilisateur = ? AND b.statut = 'VALIDEE'";

    private static final String REQUETE_OFFRES_ALERTE = "SELECT o.id_offre, p.nom, "
            + "(o.stock_physique - o.stock_reserve) AS stock_disponible, o.seuil_alerte "
            + "FROM offre o JOIN boutique b ON b.id_boutique = o.id_boutique "
            + "JOIN produit p ON p.id_produit = o.id_produit "
            + "WHERE b.id_utilisateur = ? AND b.statut = 'VALIDEE' "
            + "AND o.seuil_alerte > 0 AND o.stock_physique - o.stock_reserve < o.seuil_alerte "
            + "ORDER BY o.id_offre LIMIT 10";

    private static final String REQUETE_ADMIN = "SELECT "
            + "(SELECT COUNT(*) FROM boutique WHERE statut = 'EN_ATTENTE') AS boutiques_a_valider, "
            + "COALESCE(totaux.commissions_total, 0) AS commissions_total, "
            + "COALESCE(totaux.commissions_mois, 0) AS commissions_mois "
            + "FROM (SELECT SUM(lc.montant_commission) AS commissions_total, "
            + "SUM(CASE WHEN p.date_paiement >= ? AND p.date_paiement < ? "
            + "THEN lc.montant_commission ELSE 0 END) AS commissions_mois "
            + "FROM ligne_commande lc "
            + "JOIN sous_commande sc ON sc.id_sous_commande = lc.id_sous_commande "
            + "JOIN (SELECT id_commande, MIN(id_paiement) AS id_paiement FROM paiement "
            + "WHERE statut = 'ACCEPTE' GROUP BY id_commande) pa ON pa.id_commande = sc.id_commande "
            + "JOIN paiement p ON p.id_paiement = pa.id_paiement "
            + "WHERE sc.statut IN ('PAYEE','EN_PREPARATION','EXPEDIEE','LIVREE') "
            + "AND p.date_paiement IS NOT NULL) totaux";

    @Override
    public Optional<TableauDeBordVendeur> chargerVendeur(Connection cx, Long idVendeur,
                                                         LocalDateTime debutMois,
                                                         LocalDateTime debutMoisSuivant) throws SQLException {
        long aTraiter;
        long sousSeuil;
        BigDecimal chiffreAffaires;
        try (PreparedStatement pstmt = cx.prepareStatement(REQUETE_VENDEUR)) {
            pstmt.setTimestamp(1, java.sql.Timestamp.valueOf(debutMois));
            pstmt.setTimestamp(2, java.sql.Timestamp.valueOf(debutMoisSuivant));
            pstmt.setLong(3, idVendeur);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                aTraiter = rs.getLong("sous_commandes_a_traiter");
                sousSeuil = rs.getLong("offres_sous_seuil");
                chiffreAffaires = rs.getBigDecimal("chiffre_affaires_mois");
            }
        }
        List<OffreSousSeuil> alertes = listerOffresAlerte(cx, idVendeur);
        return Optional.of(new TableauDeBordVendeur(aTraiter, sousSeuil, chiffreAffaires, alertes));
    }

    private List<OffreSousSeuil> listerOffresAlerte(Connection cx, Long idVendeur) throws SQLException {
        List<OffreSousSeuil> offres = new ArrayList<>();
        try (PreparedStatement pstmt = cx.prepareStatement(REQUETE_OFFRES_ALERTE)) {
            pstmt.setLong(1, idVendeur);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    offres.add(new OffreSousSeuil(rs.getLong("id_offre"), rs.getString("nom"),
                            rs.getInt("stock_disponible"), rs.getInt("seuil_alerte")));
                }
            }
        }
        return offres;
    }

    @Override
    public TableauDeBordAdmin chargerAdmin(Connection cx, LocalDateTime debutMois,
                                           LocalDateTime debutMoisSuivant) throws SQLException {
        try (PreparedStatement pstmt = cx.prepareStatement(REQUETE_ADMIN)) {
            pstmt.setTimestamp(1, java.sql.Timestamp.valueOf(debutMois));
            pstmt.setTimestamp(2, java.sql.Timestamp.valueOf(debutMoisSuivant));
            try (ResultSet rs = pstmt.executeQuery()) {
                rs.next();
                return new TableauDeBordAdmin(rs.getLong("boutiques_a_valider"),
                        rs.getBigDecimal("commissions_total"), rs.getBigDecimal("commissions_mois"));
            }
        }
    }
}
