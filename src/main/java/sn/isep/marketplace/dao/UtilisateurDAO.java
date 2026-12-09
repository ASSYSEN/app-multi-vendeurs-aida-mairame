package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.modele.Role;

import sn.isep.marketplace.util.ConnexionBd;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class UtilisateurDAO {
    private final ConnexionBd bd;

    public UtilisateurDAO(ConnexionBd bd) {
        this.bd = bd;
    }

    public void ajouter(Utilisateur utilisateur)
            throws SQLException {
        String req = "INSERT INTO utilisateur(nom,email,mot_de_passe_hash,sel,telephone,role) VALUES(?,?,?,?,?,?)";
        try (Connection conn = bd.ouvrir();
                PreparedStatement pstmt = conn.prepareStatement(req)) {
            pstmt.setString(1, utilisateur.getNom());
            pstmt.setString(2, utilisateur.getEmail());
            pstmt.setString(3, utilisateur.getMotDePasseHash());
            pstmt.setString(4, utilisateur.getSel());
            pstmt.setString(5, utilisateur.getTelephone());
            pstmt.setString(6, utilisateur.getRole().name());
            pstmt.executeUpdate();
        }
    }

    public Optional<Utilisateur> trouverParEmail(String email)
            throws SQLException {
        String req = "SELECT * FROM utilisateur WHERE email = ?";
        try (Connection conn = bd.ouvrir();
                PreparedStatement pstmt = conn.prepareStatement(req)) {

            pstmt.setString(1, email);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    Utilisateur utilisateur = new Utilisateur(rs.getLong("id_utilisateur"),
                            rs.getString("nom"),
                            rs.getString("email"),
                            rs.getString("mot_de_passe_hash"),
                            rs.getString("sel"),
                            rs.getString("telephone"),
                            Role.valueOf(rs.getString("role")),
                            rs.getTimestamp("date_creation").toLocalDateTime());
                            return Optional.of(utilisateur);
                }
                return Optional.empty();
            }
        }
        
    }

    public Optional<Utilisateur> trouverParId(Long id)
            throws SQLException {
        // À implémenter
        return Optional.empty();
    }

    
}