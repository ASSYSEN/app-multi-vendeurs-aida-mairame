package sn.isep.marketplace.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

import sn.isep.marketplace.modele.Panier;

public interface PanierDao {

    Optional<Panier> trouverParUtilisateur(Connection cx, Long idUtilisateur) throws SQLException;

    Panier enregistrer(Connection cx, Panier panier) throws SQLException;

    // Remplace toutes les lignes du panier en base par celles de l'objet
    void sauvegarderLignes(Connection cx, Panier panier) throws SQLException;
}