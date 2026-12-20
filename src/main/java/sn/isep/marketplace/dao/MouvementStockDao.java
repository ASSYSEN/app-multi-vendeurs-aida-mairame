package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.MouvementStock;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public interface MouvementStockDao {
    MouvementStock enregistrer(Connection cx, MouvementStock mouvement) throws SQLException;

    List<MouvementStock> listerParOffre(Connection cx, Long offreId, int offset, int taille)
            throws SQLException;
}
