package sn.isep.marketplace.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import sn.isep.marketplace.modele.Commande;
import sn.isep.marketplace.modele.SousCommandeVendeur;
import sn.isep.marketplace.modele.FiltreSousCommandes;

public interface CommandeDao {

    // Enregistre la commande, ses sous-commandes et leurs lignes
    Commande enregistrer(Connection cx, Commande commande) throws SQLException;

    // Charge la commande avec ses sous-commandes et leurs lignes (3 requêtes)
    Optional<Commande> trouverParId(Connection cx, Long id) throws SQLException;

    /** Charge et verrouille une commande pendant la transaction courante. */
    Optional<Commande> verrouillerParId(Connection cx, Long id) throws SQLException;

    // Historique du client, paginé : en-têtes seulement, sans sous-commandes
    List<Commande> listerParUtilisateur(Connection cx, Long idUtilisateur,
                                        int page, int taille) throws SQLException;

    /** Historique des sous-commandes destinées à une boutique vendeur. */
    List<SousCommandeVendeur> listerSousCommandesParBoutique(Connection cx, Long idBoutique,
                                                              FiltreSousCommandes filtre,
                                                              int page, int taille) throws SQLException;

    // Sauvegarde le statut de la commande et de chacune de ses sous-commandes
    void mettreAJourStatuts(Connection cx, Commande commande) throws SQLException;

    // RG-06 : commandes EN_ATTENTE dont la date d'expiration est dépassée
    List<Long> listerIdsExpires(Connection cx, LocalDateTime maintenant, int limite)
            throws SQLException;
}
