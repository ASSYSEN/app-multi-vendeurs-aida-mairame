package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.AdresseLivraison;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AdresseLivraisonDaoJdbc implements AdresseLivraisonDao {
    @Override
    public void verrouillerUtilisateur(Connection cx, Long idUtilisateur) throws SQLException {
        try (PreparedStatement pstmt = cx.prepareStatement(
                "SELECT id_utilisateur FROM utilisateur WHERE id_utilisateur = ? FOR UPDATE")) {
            pstmt.setLong(1, idUtilisateur);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (!rs.next()) throw new SQLException("Utilisateur introuvable.");
            }
        }
    }

    @Override
    public AdresseLivraison ajouter(Connection cx, AdresseLivraison adresse) throws SQLException {
        String req = "INSERT INTO adresse_livraison (ville, quartier, indications, est_par_defaut, id_utilisateur) VALUES (?,?,?,?,?)";
        try (PreparedStatement pstmt = cx.prepareStatement(req, Statement.RETURN_GENERATED_KEYS)) {
            binder(pstmt, adresse);
            if (pstmt.executeUpdate() != 1) throw new SQLException("L'ajout de l'adresse a échoué.");
            try (ResultSet cles = pstmt.getGeneratedKeys()) {
                if (!cles.next()) throw new SQLException("La base n'a pas renvoyé l'identifiant généré.");
                adresse.setId(cles.getLong(1));
                return adresse;
            }
        }
    }

    @Override
    public void modifier(Connection cx, AdresseLivraison adresse) throws SQLException {
        String req = "UPDATE adresse_livraison SET ville = ?, quartier = ?, indications = ?, est_par_defaut = ? WHERE id_adresse = ? AND id_utilisateur = ?";
        try (PreparedStatement pstmt = cx.prepareStatement(req)) {
            pstmt.setString(1, adresse.getVille());
            pstmt.setString(2, adresse.getQuartier());
            setIndications(pstmt, 3, adresse.getIndications());
            pstmt.setBoolean(4, adresse.isParDefaut());
            pstmt.setLong(5, adresse.getId());
            pstmt.setLong(6, adresse.getIdUtilisateur());
            pstmt.executeUpdate();
        }
    }

    @Override
    public void supprimer(Connection cx, Long id) throws SQLException {
        try (PreparedStatement pstmt = cx.prepareStatement("DELETE FROM adresse_livraison WHERE id_adresse = ?")) {
            pstmt.setLong(1, id);
            pstmt.executeUpdate();
        }
    }

    @Override
    public List<AdresseLivraison> listerParUtilisateur(Connection cx, Long idUtilisateur) throws SQLException {
        List<AdresseLivraison> adresses = new ArrayList<>();
        String req = "SELECT id_adresse, ville, quartier, indications, est_par_defaut, id_utilisateur FROM adresse_livraison WHERE id_utilisateur = ? ORDER BY id_adresse";
        try (PreparedStatement pstmt = cx.prepareStatement(req)) {
            pstmt.setLong(1, idUtilisateur);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) adresses.add(construire(rs));
            }
        }
        return adresses;
    }

    @Override
    public Optional<AdresseLivraison> trouverParId(Connection cx, Long id) throws SQLException {
        String req = "SELECT id_adresse, ville, quartier, indications, est_par_defaut, id_utilisateur FROM adresse_livraison WHERE id_adresse = ?";
        try (PreparedStatement pstmt = cx.prepareStatement(req)) {
            pstmt.setLong(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() ? Optional.of(construire(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public void retirerStatutParDefautAutres(Connection cx, Long idUtilisateur, Long idAdresseConservee)
            throws SQLException {
        String req = "UPDATE adresse_livraison SET est_par_defaut = FALSE WHERE id_utilisateur = ? AND id_adresse <> ?";
        try (PreparedStatement pstmt = cx.prepareStatement(req)) {
            pstmt.setLong(1, idUtilisateur);
            pstmt.setLong(2, idAdresseConservee);
            pstmt.executeUpdate();
        }
    }

    private static void binder(PreparedStatement pstmt, AdresseLivraison a) throws SQLException {
        pstmt.setString(1, a.getVille());
        pstmt.setString(2, a.getQuartier());
        setIndications(pstmt, 3, a.getIndications());
        pstmt.setBoolean(4, a.isParDefaut());
        pstmt.setLong(5, a.getIdUtilisateur());
    }

    private static void setIndications(PreparedStatement pstmt, int index, String indications) throws SQLException {
        if (indications == null) pstmt.setNull(index, Types.VARCHAR);
        else pstmt.setString(index, indications);
    }

    private static AdresseLivraison construire(ResultSet rs) throws SQLException {
        return new AdresseLivraison(rs.getLong("id_adresse"), rs.getString("ville"),
                rs.getString("quartier"), rs.getString("indications"),
                rs.getBoolean("est_par_defaut"), rs.getLong("id_utilisateur"));
    }
}
