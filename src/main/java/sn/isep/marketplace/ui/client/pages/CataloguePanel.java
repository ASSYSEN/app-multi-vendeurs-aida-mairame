package sn.isep.marketplace.ui.client.pages;

import sn.isep.marketplace.modele.Offre;
import sn.isep.marketplace.modele.Produit;
import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.service.BoutiqueServiceTemporaire;
import sn.isep.marketplace.service.OffreService;
import sn.isep.marketplace.service.PanierService;
import sn.isep.marketplace.service.ProduitServiceTemporaire;
import sn.isep.marketplace.util.FormateurMontant;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Catalogue client affiché sous forme de cartes d'offres disponibles. */
public class CataloguePanel extends JPanel {
    private static final Color VERT = new Color(35, 132, 96);
    private static final Color FOND = new Color(246, 248, 247);
    private static final Color TEXTE = new Color(38, 49, 45);
    private static final Color TEXTE_SECONDAIRE = new Color(100, 113, 107);

    private final OffreService offreService;
    private final ProduitServiceTemporaire produitService;
    private final BoutiqueServiceTemporaire boutiqueService;
    private final PanierService panierService;
    private final JPanel cartes = new JPanel(new GridLayout(0, 3, 14, 14));
    private final JLabel etat = new JLabel(" ");

    public CataloguePanel(OffreService offreService, ProduitServiceTemporaire produitService,
                          BoutiqueServiceTemporaire boutiqueService, PanierService panierService) {
        super(new BorderLayout(0, 16));
        this.offreService = offreService;
        this.produitService = produitService;
        this.boutiqueService = boutiqueService;
        this.panierService = panierService;
        setBackground(FOND);
        setBorder(BorderFactory.createEmptyBorder(30, 32, 30, 32));

        JPanel entete = new JPanel(new BorderLayout());
        entete.setOpaque(false);
        JLabel titre = new JLabel("Catalogue");
        titre.setForeground(TEXTE);
        titre.setFont(new Font("SansSerif", Font.BOLD, 25));
        JButton actualiser = new JButton("Actualiser");
        actualiser.addActionListener(e -> recharger());
        entete.add(titre, BorderLayout.WEST);
        entete.add(actualiser, BorderLayout.EAST);

        cartes.setBackground(FOND);
        cartes.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        etat.setForeground(TEXTE_SECONDAIRE);
        add(entete, BorderLayout.NORTH);
        JScrollPane defilement = new JScrollPane(cartes,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        defilement.setBorder(BorderFactory.createEmptyBorder());
        add(defilement, BorderLayout.CENTER);
        add(etat, BorderLayout.SOUTH);
        recharger();
    }

    private void recharger() {
        cartes.removeAll();
        etat.setText("Chargement des offres disponibles…");
        try {
            List<Offre> offres = offreService.listerOffresDisponibles();
            Map<Long, Produit> produitsParId = new HashMap<>();
            for (Produit produit : produitService.listerTous()) {
                produitsParId.put(produit.getId(), produit);
            }
            Map<Long, String> boutiquesParId = new HashMap<>();

            int nombreCartes = 0;
            for (Offre offre : offres) {
                Produit produit = produitsParId.get(offre.getProduitId());
                if (produit != null) {
                    String nomBoutique = boutiquesParId.get(offre.getBoutiqueId());
                    if (nomBoutique == null) {
                        Boutique boutique = boutiqueService.trouverParId(offre.getBoutiqueId())
                                .orElse(null);
                        nomBoutique = boutique == null ? "Boutique" : boutique.getNom();
                        boutiquesParId.put(offre.getBoutiqueId(), nomBoutique);
                    }
                    cartes.add(creerCarte(produit, offre, nomBoutique));
                    nombreCartes++;
                }
            }

            if (nombreCartes == 0) {
                etat.setText("Aucune offre disponible pour le moment.");
            } else {
                etat.setText(nombreCartes + " offre(s) disponible(s).");
            }
        } catch (RuntimeException e) {
            etat.setText(e.getMessage() == null || e.getMessage().isBlank()
                    ? "Impossible de récupérer le catalogue."
                    : e.getMessage());
        }
        cartes.revalidate();
        cartes.repaint();
    }

    private JPanel creerCarte(Produit produit, Offre offre, String nomBoutique) {
        JPanel carte = new JPanel(new BorderLayout(0, 9));
        carte.setPreferredSize(new Dimension(180, 180));
        carte.setMinimumSize(new Dimension(0, 0));
        carte.setBackground(Color.WHITE);
        carte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(220, 230, 224)),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)));

        JLabel nom = new JLabel(produit.getNom());
        nom.setForeground(TEXTE);
        nom.setFont(new Font("SansSerif", Font.BOLD, 17));

        String marque = produit.getMarque() == null || produit.getMarque().isBlank()
                ? "" : "Marque : " + produit.getMarque();
        JTextArea description = new JTextArea(produit.getDescription() == null
                ? "Aucune description." : produit.getDescription());
        description.setRows(2);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setEditable(false);
        description.setFocusable(false);
        description.setOpaque(false);
        description.setForeground(TEXTE_SECONDAIRE);
        description.setFont(new Font("SansSerif", Font.PLAIN, 13));

        JPanel details = new JPanel(new BorderLayout(0, 5));
        details.setOpaque(false);
        JLabel marqueLabel = new JLabel(marque);
        marqueLabel.setForeground(TEXTE_SECONDAIRE);
        details.add(marqueLabel, BorderLayout.NORTH);
        details.add(description, BorderLayout.CENTER);
        JLabel vendeur = new JLabel("Vendu par " + nomBoutique);
        vendeur.setForeground(TEXTE_SECONDAIRE);
        vendeur.setFont(new Font("SansSerif", Font.ITALIC, 12));
        details.add(vendeur, BorderLayout.SOUTH);

        JPanel pied = new JPanel(new BorderLayout(0, 5));
        pied.setOpaque(false);
        JLabel prix = new JLabel(FormateurMontant.formater(offre.getPrix()));
        prix.setForeground(VERT);
        prix.setFont(new Font("SansSerif", Font.BOLD, 18));
        JLabel informations = new JLabel(offre.getEtat() + " · " + offre.stockDisponible() + " disponible(s)");
        informations.setForeground(TEXTE_SECONDAIRE);
        pied.add(prix, BorderLayout.NORTH);
        JPanel piedDetails = new JPanel(new BorderLayout(0, 5));
        piedDetails.setOpaque(false);
        piedDetails.add(informations, BorderLayout.NORTH);
        JButton ajouter = new JButton("Ajouter au panier");
        ajouter.addActionListener(e -> ajouterAuPanier(offre));
        piedDetails.add(ajouter, BorderLayout.SOUTH);
        pied.add(piedDetails, BorderLayout.CENTER);

        carte.add(nom, BorderLayout.NORTH);
        carte.add(details, BorderLayout.CENTER);
        carte.add(pied, BorderLayout.SOUTH);
        return carte;
    }

    private void ajouterAuPanier(Offre offre) {
        String saisie = JOptionPane.showInputDialog(this,
                "Quantité à ajouter (" + offre.stockDisponible() + " disponible(s)) :", "1");
        if (saisie == null) {
            return;
        }
        try {
            int quantite = Integer.parseInt(saisie.trim());
            panierService.ajouterOffre(offre.getId(), quantite);
            etat.setText("Offre ajoutée au panier.");
            recharger();
        } catch (NumberFormatException e) {
            afficherErreur("Saisissez une quantité entière positive.");
        } catch (RuntimeException e) {
            afficherErreur(e.getMessage() == null || e.getMessage().isBlank()
                    ? "Impossible d'ajouter cette offre au panier."
                    : e.getMessage());
        }
    }

    private void afficherErreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Panier", JOptionPane.ERROR_MESSAGE);
    }
}
