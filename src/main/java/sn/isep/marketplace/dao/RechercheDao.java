package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.CritereRecherche;
import sn.isep.marketplace.modele.ResultatRecherche;

import java.sql.Connection;
import java.sql.SQLException;

public interface RechercheDao {
    ResultatRecherche rechercher(Connection cx, CritereRecherche criteres) throws SQLException;
}
