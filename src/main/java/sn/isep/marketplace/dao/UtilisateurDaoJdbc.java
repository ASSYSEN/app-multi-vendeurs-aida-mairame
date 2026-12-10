package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.modele.UtilisateurResume;
import sn.isep.marketplace.modele.Role;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UtilisateurDaoJdbc implements UtilisateurDao {
   
    @Override 
    public Utilisateur inserer(Connection cx ,Utilisateur utilisateur)
            throws SQLException {
        String req = "INSERT INTO utilisateur(nom,email,mot_de_passe_hash,sel,telephone,role) VALUES(?,?,?,?,?,?)";
        try (PreparedStatement pstmt = cx.prepareStatement(req,Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, utilisateur.getNom());
            pstmt.setString(2, utilisateur.getEmail());
            pstmt.setString(3, utilisateur.getMotDePasseHash());
            pstmt.setString(4, utilisateur.getSel());
            pstmt.setString(5, utilisateur.getTelephone());
            pstmt.setString(6, utilisateur.getRole().name());
            int lignesInserees = pstmt.executeUpdate();
            if (lignesInserees != 1) {
            throw new SQLException("L'insertion de l'utilisateur a échoué.");

            }
            try (ResultSet cles = pstmt.getGeneratedKeys()) {
            if (cles.next()) {
                utilisateur.setId(cles.getLong(1));
                return utilisateur;
            }

            throw new SQLException("La base n'a pas renvoyé l'identifiant généré.");
        }
        }
    }
    @Override 
    public Optional<Utilisateur> trouverParEmail(Connection cx, String email)
            throws SQLException {
        String req = "SELECT * FROM utilisateur WHERE email = ?";
        try (PreparedStatement pstmt = cx.prepareStatement(req)) {

            pstmt.setString(1, email);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    Utilisateur utilisateur = new Utilisateur(
                            rs.getLong("id_utilisateur"),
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
    @Override 
    public Optional<Utilisateur> trouverParId(Connection cx, long id)
            throws SQLException {
        String req = "SELECT * FROM utilisateur WHERE id_utilisateur = ?";
        try (PreparedStatement pstmt = cx.prepareStatement(req)) {

            pstmt.setLong(1, id);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    Utilisateur utilisateur = new Utilisateur(
                            rs.getLong("id_utilisateur"),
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
    @Override 
    public void modifierRole(Connection cx, long idUtilisateur, Role role) throws SQLException{
        String req = "UPDATE utilisateur SET role = ? WHERE id_utilisateur = ?";
        try (PreparedStatement pstmt = cx.prepareStatement(req)){
            pstmt.setString(1, role.name());
            pstmt.setLong(2,idUtilisateur);
            int lignesAffectees = pstmt.executeUpdate();
            if (lignesAffectees != 1) {
            throw new SQLException("Aucun utilisateur trouvé avec cet identifiant.");

            }
        }
    }
    @Override
    public List<UtilisateurResume> lister(Connection cx) throws SQLException {
        List<UtilisateurResume> utilisateurs = new ArrayList<>();
        String req = "SELECT id_utilisateur, nom, email, telephone, role "
                + "FROM utilisateur ORDER BY id_utilisateur";
        try(Statement stmt = cx.createStatement();
            ResultSet rs = stmt.executeQuery(req)){

            while (rs.next()) {
               utilisateurs.add(new UtilisateurResume(
                 rs.getLong("id_utilisateur"),
                            rs.getString("nom"),
                            rs.getString("email"),
                            rs.getString("telephone"),
                            Role.valueOf(rs.getString("role"))
               ));
            }
            return utilisateurs;
        }
    }
}
