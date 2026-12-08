package sn.isep.marketplace.util;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;

public class TestConnexion {
    public static void main(String[] args) {
        try {
            ConnexionBd bd = ConnexionBd.chargerProperties("config.properties");
            try (Connection conn = bd.ouvrir()) {
                DatabaseMetaData dbMeta = conn.getMetaData();
                System.out.println(
                        "Connectée à " + dbMeta.getDatabaseProductName() + " " + dbMeta.getDatabaseProductVersion());
                } catch (SQLException e) {
                System.out.println("Erreur de connexion à la base de données : " + e.getMessage());
            }
        } catch (IOException e) {

            System.out.println("Erreur de lecture du fichier : " + e.getMessage());
        }           
    }
}
