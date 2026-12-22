package sn.isep.marketplace.ui.vendeur;

import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.UtilisateurService;
import sn.isep.marketplace.service.CategorieService;
import sn.isep.marketplace.service.OffreService;
import sn.isep.marketplace.service.BoutiqueServiceTemporaire;
import sn.isep.marketplace.service.ProduitService;
import sn.isep.marketplace.service.PanierService;
import sn.isep.marketplace.service.CommandeService;
import sn.isep.marketplace.service.AdresseLivraisonService;
import sn.isep.marketplace.service.PaiementService;
import sn.isep.marketplace.service.ExpeditionService;
import sn.isep.marketplace.service.ReleveService;
import sn.isep.marketplace.service.TableauDeBordService;
import sn.isep.marketplace.service.AdministrationService;
import sn.isep.marketplace.service.RechercheService;
import sn.isep.marketplace.service.UtilisateurSession;
import sn.isep.marketplace.ui.AuthFrame;
import sn.isep.marketplace.ui.client.pages.MonComptePanel;
import sn.isep.marketplace.ui.vendeur.pages.MesOffresPanel;
import sn.isep.marketplace.ui.vendeur.pages.RelevePanel;
import sn.isep.marketplace.ui.vendeur.pages.SousCommandesPanel;
import sn.isep.marketplace.ui.vendeur.pages.StocksPanel;
import sn.isep.marketplace.ui.vendeur.pages.TableauDeBordVendeurPanel;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.Map;

/** Fenêtre de navigation réservée à un utilisateur connecté avec le rôle VENDEUR. */
public class VendeurFrame extends JFrame {
    private static final Color VERT_FONCE = new Color(22, 91, 70);
    private static final Color VERT = new Color(35, 132, 96);
    private static final Color FOND = new Color(246, 248, 247);
    private static final Color TEXTE = new Color(38, 49, 45);

    private static final String TABLEAU_DE_BORD = "Tableau de bord";
    private static final String OFFRES = "Mes offres";
    private static final String STOCKS = "Stocks";
    private static final String SOUS_COMMANDES = "Sous-commandes";
    private static final String RELEVE = "Relevé";
    private static final String COMPTE = "Mon compte";

    private final UtilisateurService service;
    private final CategorieService categorieService;
    private final OffreService offreService;
    private final BoutiqueServiceTemporaire boutiqueService;
    private final ProduitService produitService;
    private final PanierService panierService;
    private final CommandeService commandeService;
    private final AdresseLivraisonService adresseLivraisonService;
    private final PaiementService paiementService;
    private final ExpeditionService expeditionService;
    private final ReleveService releveService;
    private final TableauDeBordService tableauDeBordService;
    private final AdministrationService administrationService;
    private final RechercheService rechercheService;
    private final Utilisateur vendeur;
    private final CardLayout pagesLayout = new CardLayout();
    private final JPanel pages = new JPanel(pagesLayout);
    private final Map<String, JToggleButton> boutonsNavigation = new LinkedHashMap<>();
    private SousCommandesPanel sousCommandesPanel;

    public VendeurFrame(UtilisateurService service, CategorieService categorieService,
                        OffreService offreService, BoutiqueServiceTemporaire boutiqueService,
                        ProduitService produitService, PanierService panierService,
                        CommandeService commandeService, AdresseLivraisonService adresseLivraisonService,
                        PaiementService paiementService, ExpeditionService expeditionService,
                        ReleveService releveService, TableauDeBordService tableauDeBordService,
                        AdministrationService administrationService, RechercheService rechercheService) {
        this.service = service;
        this.categorieService = categorieService;
        this.offreService = offreService;
        this.boutiqueService = boutiqueService;
        this.produitService = produitService;
        this.panierService = panierService;
        this.commandeService = commandeService;
        this.adresseLivraisonService = adresseLivraisonService;
        this.paiementService = paiementService;
        this.expeditionService = expeditionService;
        this.releveService = releveService;
        this.tableauDeBordService = tableauDeBordService;
        this.administrationService = administrationService;
        this.rechercheService = rechercheService;
        this.vendeur = UtilisateurSession.getUtilisateurConnecte()
                .filter(connecte -> connecte.getRole() == Role.VENDEUR)
                .orElseThrow(() -> new IllegalStateException(
                        "L'espace vendeur nécessite une session ouverte avec le rôle VENDEUR."));

        setTitle("LoumaBi — Espace vendeur");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(960, 620));
        setSize(1180, 760);
        setLocationRelativeTo(null);

        JPanel racine = new JPanel(new BorderLayout());
        racine.setBackground(FOND);
        racine.add(creerMenu(), BorderLayout.WEST);
        racine.add(creerZonePrincipale(), BorderLayout.CENTER);
        setContentPane(racine);
        sn.isep.marketplace.ui.Theme.appliquer(racine);
        afficherPage(TABLEAU_DE_BORD);
    }

    private JPanel creerMenu() {
        JPanel menu = new JPanel(new BorderLayout());
        menu.setPreferredSize(new Dimension(245, 0));
        menu.setBackground(VERT_FONCE);
        menu.setBorder(BorderFactory.createEmptyBorder(24, 16, 18, 16));

        JPanel haut = new JPanel(new BorderLayout(0, 8));
        haut.setOpaque(false);
        JLabel marque = new JLabel("LoumaBi");
        marque.setForeground(Color.WHITE);
        marque.setFont(new Font("SansSerif", Font.BOLD, 20));
        JLabel sousTitre = new JLabel("Espace vendeur");
        sousTitre.setForeground(new Color(202, 225, 216));
        sousTitre.setFont(new Font("SansSerif", Font.PLAIN, 13));
        haut.add(marque, BorderLayout.NORTH);
        haut.add(sousTitre, BorderLayout.CENTER);

        JPanel navigation = new JPanel(new GridLayout(0, 1, 0, 9));
        navigation.setOpaque(false);
        navigation.setBorder(BorderFactory.createEmptyBorder(34, 0, 0, 0));
        ButtonGroup groupe = new ButtonGroup();
        ajouterBouton(navigation, groupe, TABLEAU_DE_BORD);
        ajouterBouton(navigation, groupe, OFFRES);
        ajouterBouton(navigation, groupe, STOCKS);
        ajouterBouton(navigation, groupe, SOUS_COMMANDES);
        ajouterBouton(navigation, groupe, RELEVE);
        ajouterBouton(navigation, groupe, COMPTE);

        JPanel bas = new JPanel(new BorderLayout(0, 10));
        bas.setOpaque(false);
        JLabel nom = new JLabel("Connecté : " + vendeur.getNom());
        nom.setForeground(new Color(220, 235, 228));
        nom.setFont(new Font("SansSerif", Font.PLAIN, 12));
        JButton deconnexion = new JButton("Se déconnecter");
        deconnexion.setFocusPainted(false);
        deconnexion.setForeground(Color.WHITE);
        deconnexion.setBackground(new Color(42, 112, 88));
        deconnexion.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        deconnexion.addActionListener(e -> deconnecter());
        bas.add(nom, BorderLayout.NORTH);
        bas.add(deconnexion, BorderLayout.SOUTH);

        menu.add(haut, BorderLayout.NORTH);
        menu.add(navigation, BorderLayout.CENTER);
        menu.add(bas, BorderLayout.SOUTH);
        return menu;
    }

    private void ajouterBouton(JPanel menu, ButtonGroup groupe, String nomPage) {
        JToggleButton bouton = new JToggleButton(nomPage);
        bouton.setHorizontalAlignment(SwingConstants.LEFT);
        bouton.setForeground(Color.WHITE);
        bouton.setBackground(VERT_FONCE);
        bouton.setFont(new Font("SansSerif", Font.PLAIN, 14));
        bouton.setFocusPainted(false);
        bouton.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 10));
        bouton.addActionListener(e -> afficherPage(nomPage));
        groupe.add(bouton);
        boutonsNavigation.put(nomPage, bouton);
        menu.add(bouton);
    }

    private JPanel creerZonePrincipale() {
        JPanel zone = new JPanel(new BorderLayout());
        zone.setBackground(FOND);

        JPanel barre = new JPanel(new BorderLayout());
        barre.setBackground(Color.WHITE);
        barre.setBorder(BorderFactory.createEmptyBorder(18, 28, 18, 28));
        JLabel titre = new JLabel("Bienvenue, " + vendeur.getNom());
        titre.setForeground(TEXTE);
        titre.setFont(new Font("SansSerif", Font.BOLD, 20));
        JLabel role = new JLabel("Vendeur");
        role.setForeground(new Color(100, 113, 107));
        barre.add(titre, BorderLayout.WEST);
        barre.add(role, BorderLayout.EAST);

        pages.setBackground(FOND);
        pages.add(new TableauDeBordVendeurPanel(tableauDeBordService,
                () -> afficherPage(SOUS_COMMANDES), () -> afficherPage(STOCKS)), TABLEAU_DE_BORD);
        pages.add(new MesOffresPanel(offreService, produitService, categorieService), OFFRES);
        pages.add(new StocksPanel(offreService, produitService), STOCKS);
        sousCommandesPanel = new SousCommandesPanel(commandeService, expeditionService);
        pages.add(sousCommandesPanel, SOUS_COMMANDES);
        pages.add(new RelevePanel(releveService), RELEVE);
        pages.add(new MonComptePanel(vendeur), COMPTE);

        zone.add(barre, BorderLayout.NORTH);
        zone.add(pages, BorderLayout.CENTER);
        return zone;
    }

    private void afficherPage(String nomPage) {
        pagesLayout.show(pages, nomPage);
        if (SOUS_COMMANDES.equals(nomPage) && sousCommandesPanel != null) {
            sousCommandesPanel.recharger();
        }
        boutonsNavigation.forEach((nom, bouton) -> {
            boolean actif = nom.equals(nomPage);
            bouton.setSelected(actif);
            bouton.setBackground(actif ? Color.WHITE : VERT_FONCE);
            bouton.setForeground(actif ? VERT_FONCE : Color.WHITE);
            bouton.setFont(bouton.getFont().deriveFont(actif ? Font.BOLD : Font.PLAIN));
        });
    }

    private void deconnecter() {
        UtilisateurSession.fermer();
        dispose();
        AuthFrame connexion = new AuthFrame(
                service, categorieService, offreService, boutiqueService, produitService,
                panierService, commandeService, adresseLivraisonService, paiementService, expeditionService,
                releveService, tableauDeBordService, administrationService, rechercheService);
        connexion.setVisible(true);
    }
}
