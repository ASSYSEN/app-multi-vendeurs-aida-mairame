package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.EvenementSuivi;
import sn.isep.marketplace.modele.Expedition;
import sn.isep.marketplace.modele.StatutLivraison;
import sn.isep.marketplace.modele.StatutSousCommande;
import sn.isep.marketplace.modele.SousCommandeExpedition;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ExpeditionDaoJdbc implements ExpeditionDao {
    private static final int TAILLE_MAX_HISTORIQUE = 100;

    @Override
    public Optional<SousCommandeExpedition> verrouillerSousCommande(Connection cx, Long idSousCommande)
            throws SQLException {
        String req = "SELECT id_sous_commande, id_commande, id_boutique, date_creation, statut "
                + "FROM sous_commande WHERE id_sous_commande = ? FOR UPDATE";
        try (PreparedStatement pstmt = cx.prepareStatement(req)) {
            pstmt.setLong(1, idSousCommande);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                return Optional.of(new SousCommandeExpedition(rs.getLong("id_sous_commande"),
                        rs.getLong("id_commande"), rs.getLong("id_boutique"),
                        rs.getTimestamp("date_creation").toLocalDateTime(),
                        StatutSousCommande.valueOf(rs.getString("statut"))));
            }
        }
    }

    @Override
    public void modifierStatutSousCommande(Connection cx, Long idSousCommande, StatutSousCommande statut)
            throws SQLException {
        try (PreparedStatement pstmt = cx.prepareStatement(
                "UPDATE sous_commande SET statut = ? WHERE id_sous_commande = ?")) {
            pstmt.setString(1, statut.name());
            pstmt.setLong(2, idSousCommande);
            if (pstmt.executeUpdate() != 1) throw new SQLException("La sous-commande est introuvable.");
        }
    }

    @Override
    public Optional<Expedition> verrouillerParId(Connection cx, Long idExpedition) throws SQLException {
        String req = "SELECT id_expedition, transporteur, numero_suivi, date_expedition, statut, id_sous_commande "
                + "FROM expedition WHERE id_expedition = ? FOR UPDATE";
        try (PreparedStatement pstmt = cx.prepareStatement(req)) {
            pstmt.setLong(1, idExpedition);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() ? Optional.of(construireExpedition(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public Optional<Expedition> trouverParSousCommande(Connection cx, Long idSousCommande) throws SQLException {
        String req = "SELECT id_expedition, transporteur, numero_suivi, date_expedition, statut, id_sous_commande "
                + "FROM expedition WHERE id_sous_commande = ?";
        try (PreparedStatement pstmt = cx.prepareStatement(req)) {
            pstmt.setLong(1, idSousCommande);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() ? Optional.of(construireExpedition(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public Expedition enregistrer(Connection cx, Expedition expedition) throws SQLException {
        String req = "INSERT INTO expedition (transporteur, numero_suivi, date_expedition, statut, id_sous_commande) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = cx.prepareStatement(req, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, expedition.getTransporteur());
            pstmt.setString(2, expedition.getNumeroSuivi());
            if (expedition.getDateExpedition() == null) pstmt.setNull(3, Types.TIMESTAMP);
            else pstmt.setTimestamp(3, Timestamp.valueOf(expedition.getDateExpedition()));
            pstmt.setString(4, expedition.getStatut().name());
            pstmt.setLong(5, expedition.getIdSousCommande());
            if (pstmt.executeUpdate() != 1) throw new SQLException("L'enregistrement de l'expédition a échoué.");
            try (ResultSet cles = pstmt.getGeneratedKeys()) {
                if (!cles.next()) throw new SQLException("La base n'a pas renvoyé l'identifiant de l'expédition.");
                expedition.setId(cles.getLong(1));
            }
        }
        return expedition;
    }

    @Override
    public void modifierStatut(Connection cx, Expedition expedition) throws SQLException {
        String req = "UPDATE expedition SET statut = ?, date_expedition = ? WHERE id_expedition = ?";
        try (PreparedStatement pstmt = cx.prepareStatement(req)) {
            pstmt.setString(1, expedition.getStatut().name());
            if (expedition.getDateExpedition() == null) pstmt.setNull(2, Types.TIMESTAMP);
            else pstmt.setTimestamp(2, Timestamp.valueOf(expedition.getDateExpedition()));
            pstmt.setLong(3, expedition.getId());
            if (pstmt.executeUpdate() != 1) throw new SQLException("L'expédition est introuvable.");
        }
    }

    @Override
    public EvenementSuivi enregistrerEvenement(Connection cx, EvenementSuivi evenement) throws SQLException {
        String req = "INSERT INTO evenement_suivi (date_heure, statut, description, id_expedition) VALUES (?, ?, ?, ?)";
        try (PreparedStatement pstmt = cx.prepareStatement(req, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setTimestamp(1, Timestamp.valueOf(evenement.getDateHeure()));
            pstmt.setString(2, evenement.getStatut().name());
            pstmt.setString(3, evenement.getDescription());
            pstmt.setLong(4, evenement.getIdExpedition());
            if (pstmt.executeUpdate() != 1) throw new SQLException("L'événement de suivi n'a pas été enregistré.");
            try (ResultSet cles = pstmt.getGeneratedKeys()) {
                if (!cles.next()) throw new SQLException("La base n'a pas renvoyé l'identifiant de l'événement.");
                evenement.setId(cles.getLong(1));
            }
        }
        return evenement;
    }

    @Override
    public List<EvenementSuivi> listerEvenements(Connection cx, Long idExpedition) throws SQLException {
        List<EvenementSuivi> evenements = new ArrayList<>();
        String req = "SELECT id_evenement, date_heure, statut, description, id_expedition "
                + "FROM evenement_suivi WHERE id_expedition = ? ORDER BY date_heure, id_evenement LIMIT ?";
        try (PreparedStatement pstmt = cx.prepareStatement(req)) {
            pstmt.setLong(1, idExpedition);
            pstmt.setInt(2, TAILLE_MAX_HISTORIQUE);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    evenements.add(new EvenementSuivi(rs.getLong("id_evenement"),
                            rs.getTimestamp("date_heure").toLocalDateTime(),
                            StatutLivraison.valueOf(rs.getString("statut")),
                            rs.getString("description"), rs.getLong("id_expedition")));
                }
            }
        }
        return evenements;
    }

    @Override
    public boolean appartientAuClient(Connection cx, Long idSousCommande, Long idClient) throws SQLException {
        String req = "SELECT 1 FROM sous_commande sc JOIN commande c ON c.id_commande = sc.id_commande "
                + "WHERE sc.id_sous_commande = ? AND c.id_utilisateur = ?";
        try (PreparedStatement pstmt = cx.prepareStatement(req)) {
            pstmt.setLong(1, idSousCommande);
            pstmt.setLong(2, idClient);
            try (ResultSet rs = pstmt.executeQuery()) { return rs.next(); }
        }
    }

    private static Expedition construireExpedition(ResultSet rs) throws SQLException {
        Timestamp date = rs.getTimestamp("date_expedition");
        return new Expedition(rs.getLong("id_expedition"), rs.getString("transporteur"),
                rs.getString("numero_suivi"), date == null ? null : date.toLocalDateTime(),
                StatutLivraison.valueOf(rs.getString("statut")), rs.getLong("id_sous_commande"));
    }
}
