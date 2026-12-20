package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.Paiement;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

public interface PaiementDao {
    Paiement enregistrer(Connection cx, Paiement paiement) throws SQLException;

    Optional<Paiement> trouverParReference(Connection cx, String reference) throws SQLException;
}
