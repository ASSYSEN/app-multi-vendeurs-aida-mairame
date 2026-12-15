package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.EtatOffre;
import sn.isep.marketplace.modele.Offre;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface OffreDao {
    Offre enregistrer(Connection cx, Offre offre) throws SQLException;

    void modifier(Connection cx, Offre offre) throws SQLException;

    Optional<Offre> trouverParId(Connection cx, Long id) throws SQLException;

    List<Offre> listerParBoutique(Connection cx, Long boutiqueId) throws SQLException;

    List<Offre> listerParProduit(Connection cx, Long produitId) throws SQLException;

    List<Offre> listerDisponibles(Connection cx) throws SQLException;

    boolean existeOffre(Connection cx, Long boutiqueId, Long produitId, EtatOffre etat)
            throws SQLException;

    boolean mettreAJourStock(Connection cx, Offre offre) throws SQLException;

    List<Offre> listerSousSeuil(Connection cx, Long boutiqueId) throws SQLException;
}
