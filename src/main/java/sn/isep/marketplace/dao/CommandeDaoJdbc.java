package sn.isep.marketplace.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import sn.isep.marketplace.modele.Commande;
import sn.isep.marketplace.modele.LigneCommande;
import sn.isep.marketplace.modele.SousCommande;
import sn.isep.marketplace.modele.StatutCommande;
import sn.isep.marketplace.modele.StatutSousCommande;
import sn.isep.marketplace.modele.SousCommandeVendeur;
import sn.isep.marketplace.modele.FiltreSousCommandes;

public class CommandeDaoJdbc implements CommandeDao {

    private static final int TAILLE_MAX = 50;

    private static final String COLONNES_COMMANDE =
        "id_commande, date_creation, date_expiration, statut, montant_total, "
        + "livraison_destinataire, livraison_ville, livraison_quartier, "
        + "livraison_indications, id_utilisateur";

    private Commande construireCommande(ResultSet rs) throws SQLException {
        return new Commande(
            rs.getLong("id_commande"),
            rs.getLong("id_utilisateur"),
            rs.getTimestamp("date_creation").toLocalDateTime(),
            rs.getTimestamp("date_expiration").toLocalDateTime(),
            StatutCommande.valueOf(rs.getString("statut")),
            rs.getBigDecimal("montant_total"),
            rs.getString("livraison_destinataire"),
            rs.getString("livraison_ville"),
            rs.getString("livraison_quartier"),
            rs.getString("livraison_indications"));
    }

    private long lireCle(PreparedStatement pstmt) throws SQLException {
        try (ResultSet cles = pstmt.getGeneratedKeys()) {
            if (cles.next()) {
                return cles.getLong(1);
            }
            throw new SQLException("La base n'a pas renvoyé l'identifiant généré.");
        }
    }

    @Override
    public Commande enregistrer(Connection cx, Commande c) throws SQLException {
        String req = "INSERT INTO commande (date_creation, date_expiration, statut, "
            + "montant_total, livraison_destinataire, livraison_ville, "
            + "livraison_quartier, livraison_indications, id_utilisateur) "
            + "VALUES (?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement pstmt = cx.prepareStatement(req, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setTimestamp(1, Timestamp.valueOf(c.getDateCreation()));
            pstmt.setTimestamp(2, Timestamp.valueOf(c.getDateExpiration()));
            pstmt.setString(3, c.getStatut().name());
            pstmt.setBigDecimal(4, c.getMontantTotal());
            pstmt.setString(5, c.getLivraisonDestinataire());
            pstmt.setString(6, c.getLivraisonVille());
            pstmt.setString(7, c.getLivraisonQuartier());
            pstmt.setString(8, c.getLivraisonIndications()); // peut être null
            pstmt.setLong(9, c.getIdUtilisateur());
            if (pstmt.executeUpdate() != 1) {
                throw new SQLException("L'ajout de la commande a échoué.");
            }
            c.setId(lireCle(pstmt));
        }
        for (SousCommande sc : c.getSousCommandes()) {
            enregistrerSousCommande(cx, c.getId(), sc);
        }
        return c;
    }

    private void enregistrerSousCommande(Connection cx, Long idCommande, SousCommande sc)
            throws SQLException {
        String req = "INSERT INTO sous_commande (date_creation, statut, sous_total, "
            + "id_commande, id_boutique) VALUES (?,?,?,?,?)";
        try (PreparedStatement pstmt = cx.prepareStatement(req, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setTimestamp(1, Timestamp.valueOf(sc.getDateCreation()));
            pstmt.setString(2, sc.getStatut().name());
            pstmt.setBigDecimal(3, sc.getSousTotal());
            pstmt.setLong(4, idCommande);
            pstmt.setLong(5, sc.getIdBoutique());
            if (pstmt.executeUpdate() != 1) {
                throw new SQLException("L'ajout de la sous-commande a échoué.");
            }
            sc.setId(lireCle(pstmt));
        }
        // Écritures groupées : une seule exécution pour toutes les lignes
        String reqLigne = "INSERT INTO ligne_commande (quantite, prix_unitaire, "
            + "taux_commission, montant_commission, montant_net_vendeur, "
            + "id_sous_commande, id_offre) VALUES (?,?,?,?,?,?,?)";
        try (PreparedStatement pstmt = cx.prepareStatement(reqLigne)) {
            for (LigneCommande l : sc.getLignes()) {
                pstmt.setInt(1, l.getQuantite());
                pstmt.setBigDecimal(2, l.getPrixUnitaire());
                pstmt.setBigDecimal(3, l.getTauxCommission());
                pstmt.setBigDecimal(4, l.getMontantCommission());
                pstmt.setBigDecimal(5, l.getMontantNetVendeur());
                pstmt.setLong(6, sc.getId());
                pstmt.setLong(7, l.getIdOffre());
                pstmt.addBatch();
            }
            pstmt.executeBatch();
        }
    }

    @Override
    public Optional<Commande> trouverParId(Connection cx, Long id) throws SQLException {
        Commande commande;
        String req = "SELECT " + COLONNES_COMMANDE + " FROM commande WHERE id_commande = ?";
        try (PreparedStatement pstmt = cx.prepareStatement(req)) {
            pstmt.setLong(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                commande = construireCommande(rs);
            }
        }

        // Requête 2 : les sous-commandes
        Map<Long, SousCommande> sousCommandes = new LinkedHashMap<>();
        String reqSc = "SELECT id_sous_commande, id_boutique, date_creation, statut "
            + "FROM sous_commande WHERE id_commande = ? ORDER BY id_sous_commande";
        try (PreparedStatement pstmt = cx.prepareStatement(reqSc)) {
            pstmt.setLong(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    SousCommande sc = new SousCommande(
                        rs.getLong("id_sous_commande"),
                        rs.getLong("id_boutique"),
                        rs.getTimestamp("date_creation").toLocalDateTime(),
                        StatutSousCommande.valueOf(rs.getString("statut")));
                    sousCommandes.put(sc.getId(), sc);
                }
            }
        }

        // Requête 3 : toutes les lignes en une fois, avec une jointure (pas de N+1)
        String reqL = "SELECT lc.id_ligne_commande, lc.quantite, lc.prix_unitaire, "
            + "lc.taux_commission, lc.montant_commission, lc.montant_net_vendeur, "
            + "lc.id_offre, lc.id_sous_commande "
            + "FROM ligne_commande lc "
            + "JOIN sous_commande sc ON sc.id_sous_commande = lc.id_sous_commande "
            + "WHERE sc.id_commande = ? ORDER BY lc.id_ligne_commande";
        try (PreparedStatement pstmt = cx.prepareStatement(reqL)) {
            pstmt.setLong(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    LigneCommande ligne = new LigneCommande(
                        rs.getLong("id_ligne_commande"),
                        rs.getLong("id_offre"),
                        rs.getInt("quantite"),
                        rs.getBigDecimal("prix_unitaire"),
                        rs.getBigDecimal("taux_commission"),
                        rs.getBigDecimal("montant_commission"),
                        rs.getBigDecimal("montant_net_vendeur"));
                    sousCommandes.get(rs.getLong("id_sous_commande")).ajouterLigne(ligne);
                }
            }
        }

        // On ajoute les sous-commandes à la commande seulement quand leurs lignes
        // sont chargées : ajouterSousCommande recalcule le montant total.
        for (SousCommande sc : sousCommandes.values()) {
            commande.ajouterSousCommande(sc);
        }
        return Optional.of(commande);
    }

    @Override
    public Optional<Commande> verrouillerParId(Connection cx, Long id) throws SQLException {
        String requete = "SELECT id_commande FROM commande WHERE id_commande = ? FOR UPDATE";
        try (PreparedStatement pstmt = cx.prepareStatement(requete)) {
            pstmt.setLong(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (!rs.next()) return Optional.empty();
            }
        }
        return trouverParId(cx, id);
    }

    @Override
    public List<Commande> listerParUtilisateur(Connection cx, Long idUtilisateur,
                                               int page, int taille) throws SQLException {
        int limite = Math.min(taille, TAILLE_MAX);
        int decalage = page * limite;
        List<Commande> commandes = new ArrayList<>();
        String req = "SELECT " + COLONNES_COMMANDE + " FROM commande "
            + "WHERE id_utilisateur = ? ORDER BY date_creation DESC, id_commande DESC "
            + "LIMIT ? OFFSET ?";
        try (PreparedStatement pstmt = cx.prepareStatement(req)) {
            pstmt.setLong(1, idUtilisateur);
            pstmt.setInt(2, limite);
            pstmt.setInt(3, decalage);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    commandes.add(construireCommande(rs));
                }
                return commandes;
            }
        }
    }

    @Override
    public List<SousCommandeVendeur> listerSousCommandesParBoutique(Connection cx, Long idBoutique,
                                                                    FiltreSousCommandes filtre,
                                                                    int page, int taille) throws SQLException {
        int limite = Math.min(taille, TAILLE_MAX);
        int decalage = page * limite;
        List<SousCommandeVendeur> sousCommandes = new ArrayList<>();
        String marqueursStatut = String.join(", ", java.util.Collections.nCopies(filtre.getStatuts().size(), "?"));
        String req = "SELECT sc.id_sous_commande, c.id_commande, sc.date_creation, u.nom AS nom_client, "
                + "c.livraison_destinataire, c.livraison_ville, c.livraison_quartier, "
                + "sc.sous_total, sc.statut, "
                + "(SELECT GROUP_CONCAT(CONCAT(p.nom, ' × ', lc.quantite) "
                + "ORDER BY lc.id_ligne_commande SEPARATOR ' · ') "
                + "FROM ligne_commande lc JOIN offre o ON o.id_offre = lc.id_offre "
                + "JOIN produit p ON p.id_produit = o.id_produit "
                + "WHERE lc.id_sous_commande = sc.id_sous_commande) AS articles "
                + "FROM sous_commande sc "
                + "JOIN commande c ON c.id_commande = sc.id_commande "
                + "JOIN utilisateur u ON u.id_utilisateur = c.id_utilisateur "
                + "WHERE sc.id_boutique = ? AND sc.statut <> 'EN_ATTENTE' "
                + "AND sc.statut IN (" + marqueursStatut + ") "
                + "ORDER BY sc.date_creation DESC, sc.id_sous_commande DESC LIMIT ? OFFSET ?";
        try (PreparedStatement pstmt = cx.prepareStatement(req)) {
            pstmt.setLong(1, idBoutique);
            int index = 2;
            for (sn.isep.marketplace.modele.StatutSousCommande statut : filtre.getStatuts()) {
                pstmt.setString(index++, statut.name());
            }
            pstmt.setInt(index++, limite);
            pstmt.setInt(index, decalage);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    sousCommandes.add(new SousCommandeVendeur(rs.getLong("id_sous_commande"),
                            rs.getLong("id_commande"), rs.getTimestamp("date_creation").toLocalDateTime(),
                            rs.getString("nom_client"), rs.getString("articles"),
                            rs.getString("livraison_destinataire"),
                            rs.getString("livraison_ville"), rs.getString("livraison_quartier"),
                            rs.getBigDecimal("sous_total"),
                            StatutSousCommande.valueOf(rs.getString("statut"))));
                }
                return sousCommandes;
            }
        }
    }

    @Override
    public void mettreAJourStatuts(Connection cx, Commande c) throws SQLException {
        try (PreparedStatement pstmt = cx.prepareStatement(
                "UPDATE commande SET statut = ? WHERE id_commande = ?")) {
            pstmt.setString(1, c.getStatut().name());
            pstmt.setLong(2, c.getId());
            if (pstmt.executeUpdate() != 1) {
                throw new SQLException("Aucune commande trouvée avec cet identifiant.");
            }
        }
        try (PreparedStatement pstmt = cx.prepareStatement(
                "UPDATE sous_commande SET statut = ? WHERE id_sous_commande = ?")) {
            for (SousCommande sc : c.getSousCommandes()) {
                pstmt.setString(1, sc.getStatut().name());
                pstmt.setLong(2, sc.getId());
                pstmt.addBatch();
            }
            pstmt.executeBatch();
        }
    }

    @Override
    public List<Long> listerIdsExpires(Connection cx, LocalDateTime maintenant, int limite)
            throws SQLException {
        List<Long> ids = new ArrayList<>();
        String req = "SELECT id_commande FROM commande "
            + "WHERE statut = 'EN_ATTENTE' AND date_expiration < ? "
            + "ORDER BY id_commande LIMIT ?";
        try (PreparedStatement pstmt = cx.prepareStatement(req)) {
            pstmt.setTimestamp(1, Timestamp.valueOf(maintenant));
            pstmt.setInt(2, Math.min(limite, TAILLE_MAX));
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getLong("id_commande"));
                }
                return ids;
            }
        }
    }
}
