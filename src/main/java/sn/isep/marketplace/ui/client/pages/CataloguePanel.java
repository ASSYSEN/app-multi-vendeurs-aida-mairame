package sn.isep.marketplace.ui.client.pages;

import sn.isep.marketplace.modele.Offre;
import sn.isep.marketplace.modele.Produit;
import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.service.BoutiqueServiceTemporaire;
import sn.isep.marketplace.service.OffreService;
import sn.isep.marketplace.service.PanierService;
import sn.isep.marketplace.service.ProduitService;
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
    private final ProduitService produitService;
    private final BoutiqueServiceTemporaire boutiqueService;
    private final PanierService panierService;
    private final JPanel cartes = new JPanel(new GridLayout(0, 3, 14, 14));
    private final JLabel etat = new JLabel(" ");

    public CataloguePanel(OffreService offreService, ProduitService produitService,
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
        etat.setText("Chargement des offres disponibles…");
        new javax.swing.SwingWorker<DonneesCatalogue, Void>() {
            @Override protected DonneesCatalogue doInBackground() {
                List<Offre> offres = offreService.listerOffresDisponibles();
                Map<Long, Produit> produitsParId = new HashMap<>();
                for (Produit produit : produitService.listerTous()) produitsParId.put(produit.getId(), produit);
                Map<Long, String> boutiquesParId = new HashMap<>();
                for (Offre offre : offres) {
                    if (!boutiquesParId.containsKey(offre.getBoutiqueId())) {
                        Boutique boutique = boutiqueService.trouverParId(offre.getBoutiqueId()).orElse(null);
                        boutiquesParId.put(offre.getBoutiqueId(), boutique == null ? "Boutique" : boutique.getNom());
                    }
                }
                return new DonneesCatalogue(offres, produitsParId, boutiquesParId);
            }
            @Override protected void done() {
                cartes.removeAll();
                try {
                    DonneesCatalogue donnees = get();
                    int nombreCartes = 0;
                    for (Offre offre : donnees.offres()) {
                        Produit produit = donnees.produitsParId().get(offre.getProduitId());
                        if (produit != null) {
                            cartes.add(creerCarte(produit, offre,
                                    donnees.boutiquesParId().getOrDefault(offre.getBoutiqueId(), "Boutique")));
                            nombreCartes++;
                        }
                    }
                    etat.setText(nombreCartes == 0 ? "Aucune offre disponible pour le moment."
                            : nombreCartes + " offre(s) disponible(s).");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt(); etat.setText("Chargement interrompu.");
                } catch (java.util.concurrent.ExecutionException e) {
                    Throwable cause = e.getCause();
                    etat.setText(cause == null || cause.getMessage() == null || cause.getMessage().isBlank()
                            ? "Impossible de récupérer le catalogue." : cause.getMessage());
                }
                cartes.revalidate(); cartes.repaint();
            }
        }.execute();
    }

    private record DonneesCatalogue(List<Offre> offres, Map<Long, Produit> produitsParId,
                                    Map<Long, String> boutiquesParId) { }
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
        JPanel informationsProduit = new JPanel(new BorderLayout(0, 4));
        informationsProduit.setOpaque(false);
        informationsProduit.add(description, BorderLayout.NORTH);
        String valeursAttributs = produit.getAttributs().stream()
                .map(sn.isep.marketplace.modele.AttributProduit::toString)
                .collect(java.util.stream.Collectors.joining(" · "));
        if (!valeursAttributs.isBlank()) {
            JTextArea attributs = new JTextArea(valeursAttributs);
            attributs.setRows(2); attributs.setLineWrap(true); attributs.setWrapStyleWord(true);
            attributs.setEditable(false); attributs.setFocusable(false); attributs.setOpaque(false);
            attributs.setForeground(TEXTE_SECONDAIRE); attributs.setFont(new Font("SansSerif", Font.PLAIN, 12));
            informationsProduit.add(attributs, BorderLayout.CENTER);
        }
        details.add(informationsProduit, BorderLayout.CENTER);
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
            etat.setText("Ajout au panier en cours…");
            new javax.swing.SwingWorker<Void, Void>() {
                @Override protected Void doInBackground() {
                    panierService.ajouterOffre(offre.getId(), quantite);
                    return null;
                }
                @Override protected void done() {
                    try { get(); etat.setText("Offre ajoutée au panier."); }
                    catch (InterruptedException e) {
                        Thread.currentThread().interrupt(); afficherErreur("Ajout au panier interrompu.");
                    } catch (java.util.concurrent.ExecutionException e) {
                        Throwable cause = e.getCause();
                        afficherErreur(cause == null || cause.getMessage() == null
                                ? "Impossible d'ajouter cette offre au panier." : cause.getMessage());
                    }
                }
            }.execute();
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
