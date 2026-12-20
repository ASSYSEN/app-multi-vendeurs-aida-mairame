package sn.isep.marketplace;

import sn.isep.marketplace.dao.UtilisateurDao;
import sn.isep.marketplace.dao.UtilisateurDaoJdbc;
import sn.isep.marketplace.dao.BoutiqueLectureDao;
import sn.isep.marketplace.dao.BoutiqueLectureDaoJdbc;
import sn.isep.marketplace.dao.CategorieDao;
import sn.isep.marketplace.dao.CategorieDaoJdbc;
import sn.isep.marketplace.dao.OffreDao;
import sn.isep.marketplace.dao.OffreDaoJdbc;
import sn.isep.marketplace.dao.CommandeDao;
import sn.isep.marketplace.dao.CommandeDaoJdbc;
import sn.isep.marketplace.dao.PanierDao;
import sn.isep.marketplace.dao.PanierDaoJdbc;
import sn.isep.marketplace.dao.ProduitDao;
import sn.isep.marketplace.dao.ProduitDaoJdbc;
import sn.isep.marketplace.dao.AdresseLivraisonDao;
import sn.isep.marketplace.dao.AdresseLivraisonDaoJdbc;
import sn.isep.marketplace.dao.ProduitLectureDaoJdbcTemporaire;
import sn.isep.marketplace.dao.ProduitLectureDaoTemporaire;
import sn.isep.marketplace.service.CategorieService;
import sn.isep.marketplace.service.CommandeService;
import sn.isep.marketplace.service.AdresseLivraisonService;
import sn.isep.marketplace.service.BoutiqueServiceTemporaire;
import sn.isep.marketplace.service.OffreService;
import sn.isep.marketplace.service.PanierService;
import sn.isep.marketplace.service.ProduitService;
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
            CategorieDao categorieDao = new CategorieDaoJdbc();
            CategorieService categorieService = new CategorieService(categorieDao, db);
            OffreDao offreDao = new OffreDaoJdbc();
            BoutiqueLectureDao boutiqueLectureDao = new BoutiqueLectureDaoJdbc();
            OffreService offreService = new OffreService(offreDao, boutiqueLectureDao, db);
            BoutiqueServiceTemporaire boutiqueService =
                    new BoutiqueServiceTemporaire(boutiqueLectureDao, dao, db);
            ProduitLectureDaoTemporaire produitDao = new ProduitLectureDaoJdbcTemporaire();
            ProduitDao produitCompletDao = new ProduitDaoJdbc(db);
            ProduitService produitService = new ProduitService(
                    produitCompletDao, categorieDao, boutiqueLectureDao, db);
            PanierDao panierDao = new PanierDaoJdbc();
            PanierService panierService = new PanierService(
                    panierDao, offreDao, boutiqueLectureDao, db);
            CommandeDao commandeDao = new CommandeDaoJdbc();
            CommandeService commandeService = new CommandeService(panierDao, commandeDao,
                    offreDao, produitDao, categorieDao, boutiqueLectureDao, db);
            AdresseLivraisonDao adresseLivraisonDao = new AdresseLivraisonDaoJdbc();
            AdresseLivraisonService adresseLivraisonService = new AdresseLivraisonService(adresseLivraisonDao, db);
            SwingUtilities.invokeLater(() -> {
                AuthFrame fenetre = new AuthFrame(
                        service, categorieService, offreService, boutiqueService, produitService,
                        panierService, commandeService, adresseLivraisonService);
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
