package sn.isep.marketplace.ui;

import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.UtilisateurService;
import sn.isep.marketplace.service.UtilisateurSession;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;

/** Fenêtre d'accueil et de navigation réservée au client connecté. */
public class ClientFrame extends JFrame {
    private static final Color VERT_FONCE = new Color(22, 91, 70);
    private static final Color VERT = new Color(35, 132, 96);
    private static final Color FOND = new Color(246, 248, 247);
    private static final Color TEXTE = new Color(38, 49, 45);

    private final UtilisateurService service;
    private final CardLayout pagesLayout = new CardLayout();
    private final JPanel pages = new JPanel(pagesLayout);

    public ClientFrame(Utilisateur utilisateur, UtilisateurService service) {
        this.service = service;
        setTitle("LoumaBi — Espace client");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 600));
        setSize(1120, 720);
        setLocationRelativeTo(null);

        JPanel racine = new JPanel(new BorderLayout());
        racine.setBackground(FOND);
        racine.add(creerMenu(utilisateur), BorderLayout.WEST);
        racine.add(creerZonePrincipale(utilisateur), BorderLayout.CENTER);
        setContentPane(racine);
        afficherPage("Accueil");
    }

    private JPanel creerMenu(Utilisateur utilisateur) {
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
        ajouterBoutonMenu(navigation, "Accueil");
        ajouterBoutonMenu(navigation, "Catalogue");
        ajouterBoutonMenu(navigation, "Mon panier");
        ajouterBoutonMenu(navigation, "Mes commandes");
        ajouterBoutonMenu(navigation, "Mon compte");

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

    private void ajouterBoutonMenu(JPanel menu, String nomPage) {
        JButton bouton = new JButton(nomPage);
        bouton.setHorizontalAlignment(SwingConstants.LEFT);
        bouton.setForeground(Color.WHITE);
        bouton.setBackground(new Color(30, 104, 80));
        bouton.setFont(new Font("SansSerif", Font.PLAIN, 14));
        bouton.setFocusPainted(false);
        bouton.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 10));
        bouton.addActionListener(e -> afficherPage(nomPage));
        menu.add(bouton);
    }

    private JPanel creerZonePrincipale(Utilisateur utilisateur) {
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
        ouvrirBoutique.addActionListener(e -> JOptionPane.showMessageDialog(
                this,
                "La fonctionnalité d’ouverture de boutique sera bientôt disponible.",
                "Ouvrir une boutique",
                JOptionPane.INFORMATION_MESSAGE));
        barre.add(titre, BorderLayout.WEST);
        barre.add(ouvrirBoutique, BorderLayout.EAST);

        pages.setBackground(FOND);
        pages.add(creerAccueil(), "Accueil");
        pages.add(creerPageSimple("Catalogue", "Les produits disponibles apparaîtront ici."), "Catalogue");
        pages.add(creerPageSimple("Mon panier", "Votre panier est actuellement vide."), "Mon panier");
        pages.add(creerPageSimple("Mes commandes", "Vos commandes apparaîtront ici après vos achats."), "Mes commandes");
        pages.add(creerPageSimple("Mon compte", "Vos informations de compte."), "Mon compte");

        zone.add(barre, BorderLayout.NORTH);
        zone.add(pages, BorderLayout.CENTER);
        return zone;
    }

    private JPanel creerAccueil() {
        JPanel contenu = new JPanel(new BorderLayout(0, 22));
        contenu.setBackground(FOND);
        contenu.setBorder(BorderFactory.createEmptyBorder(30, 32, 30, 32));

        JLabel titre = new JLabel("Votre catalogue");
        titre.setForeground(TEXTE);
        titre.setFont(new Font("SansSerif", Font.BOLD, 25));

        JPanel espaceCatalogue = new JPanel(new GridLayout(1, 1));
        espaceCatalogue.setBackground(Color.WHITE);
        espaceCatalogue.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 233, 229)),
                BorderFactory.createEmptyBorder(24, 24, 24, 24)));
        JLabel messageCatalogue = new JLabel("Votre catalogue s’affichera ici.", SwingConstants.CENTER);
        messageCatalogue.setForeground(new Color(100, 113, 107));
        messageCatalogue.setFont(new Font("SansSerif", Font.PLAIN, 16));
        espaceCatalogue.add(messageCatalogue);

        contenu.add(titre, BorderLayout.NORTH);
        contenu.add(espaceCatalogue, BorderLayout.CENTER);
        return contenu;
    }

    private JPanel creerPageSimple(String titre, String description) {
        JPanel panneau = new JPanel(new BorderLayout(0, 12));
        panneau.setBackground(FOND);
        panneau.setBorder(BorderFactory.createEmptyBorder(36, 34, 30, 34));
        JLabel titreLabel = new JLabel(titre);
        titreLabel.setForeground(TEXTE);
        titreLabel.setFont(new Font("SansSerif", Font.BOLD, 25));
        JLabel descriptionLabel = new JLabel("<html><div style='width:600px'>" + description
                + "<br><br>Cette rubrique est prête à être reliée aux fonctionnalités du projet.</div></html>");
        descriptionLabel.setForeground(new Color(100, 113, 107));
        descriptionLabel.setFont(new Font("SansSerif", Font.PLAIN, 15));
        panneau.add(titreLabel, BorderLayout.NORTH);
        panneau.add(descriptionLabel, BorderLayout.CENTER);
        return panneau;
    }

    private void afficherPage(String nomPage) {
        pagesLayout.show(pages, nomPage);
    }

    private void deconnecter() {
        UtilisateurSession.fermer();
        dispose();
        AuthFrame connexion = new AuthFrame(service);
        connexion.setVisible(true);
    }
}
