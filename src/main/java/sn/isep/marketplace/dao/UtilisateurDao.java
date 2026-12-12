package sn.isep.marketplace.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.modele.UtilisateurResume;
import sn.isep.marketplace.modele.Role;

public interface UtilisateurDao {
    Utilisateur inserer (Connection cx, Utilisateur utilisateur) throws SQLException;
    Optional<Utilisateur> trouverParId(Connection cx, long id) throws SQLException;
    Optional<Utilisateur> trouverParEmail(Connection cx, String email) throws SQLException;
    void modifierRole(Connection cx, long idUtilisateur, Role role)throws SQLException;
    List<UtilisateurResume> lister(Connection cx) throws SQLException;
}
