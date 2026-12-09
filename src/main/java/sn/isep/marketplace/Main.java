package sn.isep.marketplace;

import sn.isep.marketplace.dao.UtilisateurDao;
import sn.isep.marketplace.dao.UtilisateurDaoJdbc;
import sn.isep.marketplace.service.UtilisateurService;
import sn.isep.marketplace.util.ConnexionBd;
import sn.isep.marketplace.ui.AuthFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.io.IOException;

public class Main {
    public static void main(String[] args) {
        try {
            ConnexionBd db =
                    ConnexionBd.chargerProperties("config.properties");

            UtilisateurDao dao = new UtilisateurDaoJdbc();
            UtilisateurService service =
                    new UtilisateurService(dao, db);

            SwingUtilities.invokeLater(() -> {
                AuthFrame fenetre = new AuthFrame(service);
                fenetre.setVisible(true);
            });

        } catch (IOException e) {
            SwingUtilities.invokeLater(() ->
                    JOptionPane.showMessageDialog(
                            null,
                            "Impossible de lire config.properties : " + e.getMessage(),
                            "Erreur de configuration",
                            JOptionPane.ERROR_MESSAGE
                    )
            );
        }
    }
}