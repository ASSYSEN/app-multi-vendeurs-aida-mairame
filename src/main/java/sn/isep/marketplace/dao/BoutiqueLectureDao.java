package sn.isep.marketplace.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

import sn.isep.marketplace.modele.Boutique;

/** Accès en lecture aux boutiques requis par les services qui ne les gèrent pas. */
public interface BoutiqueLectureDao {

    Optional<Boutique> trouverParId(Connection cx, Long id) throws SQLException;
    Optional<Boutique> trouverParProprietaire(Connection cx, Long idUtilisateur) throws SQLException;
}
