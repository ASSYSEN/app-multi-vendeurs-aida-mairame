package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.EvenementSuivi;
import sn.isep.marketplace.modele.Expedition;
import sn.isep.marketplace.modele.StatutLivraison;
import sn.isep.marketplace.modele.StatutSousCommande;
import sn.isep.marketplace.modele.SousCommandeExpedition;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface ExpeditionDao {
    Optional<SousCommandeExpedition> verrouillerSousCommande(Connection cx, Long idSousCommande)
            throws SQLException;
    void modifierStatutSousCommande(Connection cx, Long idSousCommande, StatutSousCommande statut)
            throws SQLException;
    Optional<Expedition> verrouillerParId(Connection cx, Long idExpedition) throws SQLException;
    Optional<Expedition> trouverParSousCommande(Connection cx, Long idSousCommande) throws SQLException;
    Expedition enregistrer(Connection cx, Expedition expedition) throws SQLException;
    void modifierStatut(Connection cx, Expedition expedition) throws SQLException;
    EvenementSuivi enregistrerEvenement(Connection cx, EvenementSuivi evenement) throws SQLException;
    List<EvenementSuivi> listerEvenements(Connection cx, Long idExpedition) throws SQLException;
    boolean appartientAuClient(Connection cx, Long idSousCommande, Long idClient) throws SQLException;
}
