package sn.isep.marketplace.ui.client;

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
import sn.isep.marketplace.ui.Theme;
import sn.isep.marketplace.ui.client.pages.AccueilPanel;
import sn.isep.marketplace.ui.client.pages.CataloguePanel;
import sn.isep.marketplace.ui.client.pages.CommandesPanel;
import sn.isep.marketplace.ui.client.pages.MonComptePanel;
import sn.isep.marketplace.ui.client.pages.PanierPanel;
import sn.isep.marketplace.ui.client.pages.AdressesPanel;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.Map;

/** Fenêtre de navigation réservée à l'utilisateur dont la session a le rôle CLIENT. */
public class ClientFrame extends JFrame {
    private static final Color VERT_FONCE = new Color(22, 91, 70);
    private static final Color VERT = new Color(35, 132, 96);
    private static final Color FOND = new Color(246, 248, 247);
    private static final Color TEXTE = new Color(38, 49, 45);

    private static final String ACCUEIL = "Accueil";
    private static final String CATALOGUE = "Catalogue";
    private static final String PANIER = "Mon panier";
    private static final String COMMANDES = "Mes commandes";
    private static final String ADRESSES = "Mes adresses";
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
    private final Utilisateur utilisateur;
    private final CardLayout pagesLayout = new CardLayout();
    private final JPanel pages = new JPanel(pagesLayout);
    private final Map<String, JToggleButton> boutonsNavigation = new LinkedHashMap<>();

    public ClientFrame(UtilisateurService service, CategorieService categorieService,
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
        this.utilisateur = UtilisateurSession.getUtilisateurConnecte()
                .filter(connecte -> connecte.getRole() == Role.CLIENT)
                .orElseThrow(() -> new IllegalStateException(
                        "L'espace client nécessite une session ouverte avec le rôle CLIENT."));

        setTitle("LoumaBi — Espace client");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 600));
        setSize(1120, 720);
        setLocationRelativeTo(null);

        JPanel racine = new JPanel(new BorderLayout());
        racine.setBackground(FOND);
        racine.add(creerMenu(), BorderLayout.WEST);
        racine.add(creerZonePrincipale(), BorderLayout.CENTER);
        setContentPane(racine);
        Theme.appliquer(racine);
        afficherPage(ACCUEIL);
    }

    private JPanel creerMenu() {
        JPanel menu = new JPanel(new BorderLayout());
        menu.setPreferredSize(new Dimension(235, 0));
        menu.setBackground(VERT_FONCE);
        menu.setBorder(BorderFactory.createEmptyBorder(24, 16, 18, 16));

        JPanel haut = new JPanel(new BorderLayout(0, 8));
        haut.setOpaque(false);
        JLabel marque = new JLabel("LoumaBi");
        marque.setForeground(Color.WHITE);
        marque.setFont(new Font("SansSerif", Font.BOLD, 20));
        JLabel sousTitre = new JLabel("Votre espace client");
        sousTitre.setForeground(new Color(202, 225, 216));
        sousTitre.setFont(new Font("SansSerif", Font.PLAIN, 13));
        haut.add(marque, BorderLayout.NORTH);
        haut.add(sousTitre, BorderLayout.CENTER);

        JPanel navigation = new JPanel(new GridLayout(0, 1, 0, 9));
        navigation.setOpaque(false);
        navigation.setBorder(BorderFactory.createEmptyBorder(34, 0, 0, 0));
        ButtonGroup groupe = new ButtonGroup();
        ajouterBoutonMenu(navigation, groupe, ACCUEIL);
        ajouterBoutonMenu(navigation, groupe, CATALOGUE);
        ajouterBoutonMenu(navigation, groupe, PANIER);
        ajouterBoutonMenu(navigation, groupe, COMMANDES);
        ajouterBoutonMenu(navigation, groupe, ADRESSES);
        ajouterBoutonMenu(navigation, groupe, COMPTE);

        JPanel bas = new JPanel(new BorderLayout(0, 10));
        bas.setOpaque(false);
        JLabel nom = new JLabel("Connecté : " + utilisateur.getNom());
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

    private void ajouterBoutonMenu(JPanel menu, ButtonGroup groupe, String nomPage) {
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
        JLabel titre = new JLabel("Bienvenue, " + utilisateur.getNom());
        titre.setForeground(TEXTE);
        titre.setFont(new Font("SansSerif", Font.BOLD, 20));
        JButton ouvrirBoutique = new JButton("Ouvrir une boutique");
        ouvrirBoutique.setForeground(Color.WHITE);
        ouvrirBoutique.setBackground(VERT);
        ouvrirBoutique.setFocusPainted(false);
        ouvrirBoutique.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        ouvrirBoutique.addActionListener(e -> afficherFormulaireDemandeBoutique());
        barre.add(titre, BorderLayout.WEST);
        barre.add(ouvrirBoutique, BorderLayout.EAST);

        pages.setBackground(FOND);
        pages.add(new AccueilPanel(), ACCUEIL);
        pages.add(new CataloguePanel(categorieService, rechercheService, panierService), CATALOGUE);
        pages.add(new PanierPanel(panierService, commandeService, offreService,
                produitService, boutiqueService, adresseLivraisonService), PANIER);
        pages.add(new CommandesPanel(commandeService, paiementService, boutiqueService, expeditionService,
                offreService, produitService), COMMANDES);
        pages.add(new AdressesPanel(adresseLivraisonService), ADRESSES);
        pages.add(new MonComptePanel(utilisateur), COMPTE);

        zone.add(barre, BorderLayout.NORTH);
        zone.add(pages, BorderLayout.CENTER);
        return zone;
    }

    private void afficherPage(String nomPage) {
        pagesLayout.show(pages, nomPage);
        boutonsNavigation.forEach((nom, bouton) -> {
            boolean actif = nom.equals(nomPage);
            bouton.setSelected(actif);
            bouton.setBackground(actif ? Color.WHITE : VERT_FONCE);
            bouton.setForeground(actif ? VERT_FONCE : Color.WHITE);
            bouton.setFont(bouton.getFont().deriveFont(actif ? Font.BOLD : Font.PLAIN));
        });
    }

    private void afficherFormulaireDemandeBoutique() {
        JTextField nomBoutique = new JTextField();
        JTextArea description = new JTextArea(4, 24);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        JTextField coordonnees = new JTextField();

        JPanel formulaire = new JPanel(new GridLayout(0, 1, 6, 6));
        formulaire.add(new JLabel("Nom de la boutique :"));
        formulaire.add(nomBoutique);
        formulaire.add(new JLabel("Description :"));
        formulaire.add(new javax.swing.JScrollPane(description));
        formulaire.add(new JLabel("Coordonnées de reversement :"));
        formulaire.add(coordonnees);
        Theme.appliquer(formulaire);

        int choix = JOptionPane.showConfirmDialog(this, formulaire,
                "Demander l'ouverture d'une boutique", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (choix != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            boutiqueService.demanderOuverture(utilisateur, nomBoutique.getText(),
                    description.getText(), coordonnees.getText());
            JOptionPane.showMessageDialog(this,
                    "Votre demande a été envoyée. Vous pourrez vous connecter comme vendeur après validation par l'administrateur.",
                    "Demande envoyée", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException e) {
            String message = e.getMessage() == null || e.getMessage().isBlank()
                    ? "Impossible d'enregistrer la demande."
                    : e.getMessage();
            JOptionPane.showMessageDialog(this, message,
                    "Demande de boutique", JOptionPane.ERROR_MESSAGE);
        }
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
