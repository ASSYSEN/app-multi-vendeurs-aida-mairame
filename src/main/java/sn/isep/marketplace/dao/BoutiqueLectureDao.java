package sn.isep.marketplace.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.StatutBoutique;

/** Accès en lecture aux boutiques requis par les services qui ne les gèrent pas. */
public interface BoutiqueLectureDao {

    Boutique enregistrer(Connection cx, Boutique boutique) throws SQLException;

    void mettreAJour(Connection cx, Boutique boutique) throws SQLException;

    Optional<Boutique> trouverParId(Connection cx, Long id) throws SQLException;

    Optional<Boutique> trouverParProprietaire(Connection cx, Long idUtilisateur) throws SQLException;

    List<Boutique> listerParStatut(Connection cx, StatutBoutique statut, int page, int taille)
            throws SQLException;
}
