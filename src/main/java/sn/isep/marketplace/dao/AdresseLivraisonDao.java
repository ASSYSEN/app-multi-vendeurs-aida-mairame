package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.AdresseLivraison;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface AdresseLivraisonDao {
    void verrouillerUtilisateur(Connection cx, Long idUtilisateur) throws SQLException;
    AdresseLivraison ajouter(Connection cx, AdresseLivraison adresse) throws SQLException;
    void modifier(Connection cx, AdresseLivraison adresse) throws SQLException;
    void supprimer(Connection cx, Long id) throws SQLException;
    List<AdresseLivraison> listerParUtilisateur(Connection cx, Long idUtilisateur) throws SQLException;
    Optional<AdresseLivraison> trouverParId(Connection cx, Long id) throws SQLException;
    void retirerStatutParDefautAutres(Connection cx, Long idUtilisateur, Long idAdresseConservee)
            throws SQLException;
}
