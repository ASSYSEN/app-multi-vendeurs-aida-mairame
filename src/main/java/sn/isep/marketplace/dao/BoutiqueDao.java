package sn.isep.marketplace.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.StatutBoutique;

public interface BoutiqueDao {

    /** API transactionnelle JDBC. Les anciens DAO en mémoire restent compatibles via les surcharges ci-dessous. */
    default Boutique enregistrer(Connection cx, Boutique boutique) throws SQLException {
        throw new UnsupportedOperationException("Cette implémentation n'expose pas l'API JDBC transactionnelle.");
    }

    default void mettreAJour(Connection cx, Boutique boutique) throws SQLException {
        throw new UnsupportedOperationException("Cette implémentation n'expose pas l'API JDBC transactionnelle.");
    }

    default Optional<Boutique> trouverParId(Connection cx, Long id) throws SQLException {
        throw new UnsupportedOperationException("Cette implémentation n'expose pas l'API JDBC transactionnelle.");
    }

    default Optional<Boutique> trouverParProprietaire(Connection cx, Long proprietaireId) throws SQLException {
        throw new UnsupportedOperationException("Cette implémentation n'expose pas l'API JDBC transactionnelle.");
    }

    default List<Boutique> listerParStatut(Connection cx, StatutBoutique statut, int page, int taille)
            throws SQLException {
        throw new UnsupportedOperationException("Cette implémentation n'expose pas l'API JDBC transactionnelle.");
    }

    /** Surcharges de compatibilité utilisées par l'ancien service et ses DAO en mémoire. */
    @Deprecated
    default Boutique enregistrer(Boutique boutique) {
        throw new UnsupportedOperationException("Utilisez enregistrer(Connection, Boutique).");
    }

    @Deprecated
    default void mettreAJour(Boutique boutique) {
        throw new UnsupportedOperationException("Utilisez mettreAJour(Connection, Boutique).");
    }

    @Deprecated
    default Optional<Boutique> trouverParId(Long id) {
        throw new UnsupportedOperationException("Utilisez trouverParId(Connection, Long).");
    }

    @Deprecated
    default Optional<Boutique> trouverParProprietaire(Long proprietaireId) {
        throw new UnsupportedOperationException("Utilisez trouverParProprietaire(Connection, Long).");
    }

    @Deprecated
    default List<Boutique> listerParStatut(StatutBoutique statut, int page, int taille) {
        throw new UnsupportedOperationException("Utilisez listerParStatut(Connection, ...).");
    }
}
