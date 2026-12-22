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
import sn.isep.marketplace.dao.PaiementDao;
import sn.isep.marketplace.dao.PaiementDaoJdbc;
import sn.isep.marketplace.dao.MouvementStockDao;
import sn.isep.marketplace.dao.MouvementStockDaoJdbc;
import sn.isep.marketplace.dao.ExpeditionDao;
import sn.isep.marketplace.dao.ExpeditionDaoJdbc;
import sn.isep.marketplace.dao.ReleveDao;
import sn.isep.marketplace.dao.ReleveDaoJdbc;
import sn.isep.marketplace.dao.TableauDeBordDao;
import sn.isep.marketplace.dao.TableauDeBordDaoJdbc;
import sn.isep.marketplace.dao.AdministrationLectureDao;
import sn.isep.marketplace.dao.AdministrationLectureDaoJdbc;
import sn.isep.marketplace.dao.RechercheDaoJdbc;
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
import sn.isep.marketplace.service.PaiementService;
import sn.isep.marketplace.service.SimulateurPaiement;
import sn.isep.marketplace.service.ExpeditionService;
import sn.isep.marketplace.service.ReleveService;
import sn.isep.marketplace.service.TableauDeBordService;
import sn.isep.marketplace.service.AdministrationService;
import sn.isep.marketplace.service.RechercheService;
import sn.isep.marketplace.service.TransporteurSimuleur;
import sn.isep.marketplace.util.ConnexionBd;
import sn.isep.marketplace.ui.AuthFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Properties;

public class Main {
    public static void main(String[] args) {
        try {
            ConnexionBd db =
                    ConnexionBd.chargerProperties("config.properties");
            Properties configuration = new Properties();
            try (InputStream flux = Main.class.getClassLoader().getResourceAsStream("config.properties")) {
                if (flux == null) throw new IOException("Fichier introuvable : config.properties");
                configuration.load(flux);
            }
            String simulation = configuration.getProperty("paiement.simulation", "ACCEPTER")
                    .trim().toUpperCase(Locale.ROOT);
            if (!simulation.equals("ACCEPTER") && !simulation.equals("REFUSER")) {
                throw new IOException("paiement.simulation doit valoir ACCEPTER ou REFUSER.");
            }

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
            PaiementDao paiementDao = new PaiementDaoJdbc();
            MouvementStockDao mouvementStockDao = new MouvementStockDaoJdbc();
            PaiementService paiementService = new PaiementService(paiementDao, commandeDao, offreDao,
                    mouvementStockDao, new SimulateurPaiement(simulation.equals("ACCEPTER")), db);
            ExpeditionDao expeditionDao = new ExpeditionDaoJdbc();
            ExpeditionService expeditionService = new ExpeditionService(expeditionDao, commandeDao,
                    boutiqueLectureDao, new TransporteurSimuleur(), db);
            ReleveDao releveDao = new ReleveDaoJdbc();
            ReleveService releveService = new ReleveService(releveDao, db);
            TableauDeBordDao tableauDeBordDao = new TableauDeBordDaoJdbc();
            TableauDeBordService tableauDeBordService = new TableauDeBordService(tableauDeBordDao, db);
            AdministrationLectureDao administrationLectureDao = new AdministrationLectureDaoJdbc();
            AdministrationService administrationService = new AdministrationService(administrationLectureDao, db);
            RechercheService rechercheService = new RechercheService(new RechercheDaoJdbc(), db);
            SwingUtilities.invokeLater(() -> {
                AuthFrame fenetre = new AuthFrame(
                        service, categorieService, offreService, boutiqueService, produitService,
                        panierService, commandeService, adresseLivraisonService, paiementService, expeditionService,
                        releveService, tableauDeBordService, administrationService, rechercheService);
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
