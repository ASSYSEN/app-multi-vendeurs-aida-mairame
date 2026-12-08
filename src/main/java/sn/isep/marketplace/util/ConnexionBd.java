package sn.isep.marketplace.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class ConnexionBd {
    private  final String url;
    private final String utilisateur;
    private final String motDePasse;
    ConnexionBd(String url ,String user, String password){
        this.url = url;
        this.utilisateur = user;
        this.motDePasse = password;
    }
    
    public static ConnexionBd chargerProperties(String ressource) throws IOException{
        Properties props = new Properties();
        try (InputStream flux = ConnexionBd.class.getClassLoader().getResourceAsStream(ressource)){
            if(flux == null){
                throw new IOException("Fichier introuvable : "+ressource);
            }
            props.load(flux);
        }
        return new ConnexionBd(
            props.getProperty("db.url"), 
            props.getProperty("db.username"),
            props.getProperty("db.password"));
    }
  public Connection ouvrir() throws SQLException{
    return DriverManager.getConnection(url, utilisateur, motDePasse);
  }

}

                
                
                
               