package sn.isep.marketplace.ui.client.pages;

import sn.isep.marketplace.modele.Offre;
import sn.isep.marketplace.modele.Produit;
import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.service.BoutiqueServiceTemporaire;
import sn.isep.marketplace.service.OffreService;
import sn.isep.marketplace.service.PanierService;
import sn.isep.marketplace.service.ProduitService;
import sn.isep.marketplace.ui.Theme;
import sn.isep.marketplace.util.FormateurMontant;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Catalogue client affiché sous forme de cartes d'offres disponibles. */
public class CataloguePanel extends JPanel {
    private static final Color VERT = Theme.VERT;
    private static final Color FOND = new Color(246, 248, 247);
    private static final Color TEXTE = new Color(38, 49, 45);
    private static final Color TEXTE_SECONDAIRE = new Color(100, 113, 107);

    private final OffreService offreService;
    private final ProduitService produitService;
    private final BoutiqueServiceTemporaire boutiqueService;
    private final PanierService panierService;
    private final JPanel cartes = new JPanel(new GridLayout(0, 3, 14, 14));
    private final JPanel zoneCatalogue = new JPanel(new BorderLayout(0, 10));
    private final JPanel navigationPages = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
    private final JButton pagePrecedente = Theme.boutonSecondaire("Précédent");
    private final JButton pageSuivante = Theme.boutonSecondaire("Suivant");
    private final JLabel indicateurPage = new JLabel("Page 1 / 1");
    private final List<JPanel> toutesLesCartes = new ArrayList<>();
    private final JLabel etat = new JLabel(" ");
    private int colonnes = 3;
    private int rangees = 1;
    private int pageActuelle;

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
        JButton actualiser = Theme.boutonSecondaire("Actualiser");
        actualiser.addActionListener(e -> recharger());
        entete.add(titre, BorderLayout.WEST);
        entete.add(actualiser, BorderLayout.EAST);

        cartes.setBackground(FOND);
        cartes.setBorder(BorderFactory.createEmptyBorder(12, 4, 12, 4));
        zoneCatalogue.setOpaque(false);
        navigationPages.setOpaque(false);
        pagePrecedente.addActionListener(e -> afficherPage(pageActuelle - 1));
        pageSuivante.addActionListener(e -> afficherPage(pageActuelle + 1));
        navigationPages.add(pagePrecedente);
        navigationPages.add(indicateurPage);
        navigationPages.add(pageSuivante);
        zoneCatalogue.add(cartes, BorderLayout.NORTH);
        zoneCatalogue.add(navigationPages, BorderLayout.SOUTH);
        zoneCatalogue.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent e) {
                ajusterPagination();
            }
        });
        etat.setForeground(TEXTE_SECONDAIRE);
        add(entete, BorderLayout.NORTH);
        add(zoneCatalogue, BorderLayout.CENTER);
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
                toutesLesCartes.clear();
                try {
                    DonneesCatalogue donnees = get();
                    int nombreCartes = 0;
                    for (Offre offre : donnees.offres()) {
                        Produit produit = donnees.produitsParId().get(offre.getProduitId());
                        if (produit != null) {
                            toutesLesCartes.add(creerCarte(produit, offre,
                                    donnees.boutiquesParId().getOrDefault(offre.getBoutiqueId(), "Boutique")));
                            nombreCartes++;
                        }
                    }
                    etat.setText(nombreCartes == 0 ? "Aucune offre disponible pour le moment."
                            : nombreCartes + " offre(s) disponible(s).");
                    pageActuelle = 0;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt(); etat.setText("Chargement interrompu.");
                } catch (java.util.concurrent.ExecutionException e) {
                    Throwable cause = e.getCause();
                    etat.setText(cause == null || cause.getMessage() == null || cause.getMessage().isBlank()
                            ? "Impossible de récupérer le catalogue." : cause.getMessage());
                }
                afficherPage(pageActuelle);
            }
        }.execute();
    }

    private void ajusterPagination() {
        int nouvellesColonnes = zoneCatalogue.getWidth() >= 760 ? 3 : 2;
        int hauteurCartes = Math.max(1, zoneCatalogue.getHeight()
                - navigationPages.getPreferredSize().height - 10 - 24);
        int nouvellesRangees = Math.max(1, Math.min(2, (hauteurCartes + 14) / (330 + 14)));
        if (nouvellesColonnes != colonnes || nouvellesRangees != rangees) {
            colonnes = nouvellesColonnes;
            rangees = nouvellesRangees;
            afficherPage(pageActuelle);
        }
    }

    private void afficherPage(int page) {
        int taillePage = colonnes * rangees;
        int pages = Math.max(1, (toutesLesCartes.size() + taillePage - 1) / taillePage);
        pageActuelle = Math.max(0, Math.min(page, pages - 1));
        cartes.removeAll();
        int debut = pageActuelle * taillePage;
        int fin = Math.min(toutesLesCartes.size(), debut + taillePage);
        for (int i = debut; i < fin; i++) cartes.add(toutesLesCartes.get(i));
        ((GridLayout) cartes.getLayout()).setColumns(colonnes);
        indicateurPage.setText("Page " + (pageActuelle + 1) + " / " + pages);
        pagePrecedente.setEnabled(pageActuelle > 0);
        pageSuivante.setEnabled(pageActuelle + 1 < pages);
        cartes.revalidate();
        cartes.repaint();
    }

    private record DonneesCatalogue(List<Offre> offres, Map<Long, Produit> produitsParId,
                                    Map<Long, String> boutiquesParId) { }
    private JPanel creerCarte(Produit produit, Offre offre, String nomBoutique) {
        JPanel carte = new JPanel(new BorderLayout(0, 0));
        carte.setMinimumSize(new Dimension(0, 310));
        carte.setPreferredSize(new Dimension(250, 330));
        carte.setBackground(Theme.SURFACE);
        carte.setBorder(BorderFactory.createLineBorder(Theme.BORDURE));

        JPanel zoneBadge = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        zoneBadge.setBackground(Theme.SURFACE);
        zoneBadge.setBorder(BorderFactory.createEmptyBorder(10, 14, 0, 14));
        JLabel badge = new JLabel(offre.getEtat().name());
        badge.setOpaque(true);
        badge.setForeground(Color.WHITE);
        badge.setBackground(offre.getEtat().name().equals("NEUF") ? Theme.VERT : new Color(190, 112, 34));
        badge.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        badge.setFont(Theme.POLICE_STANDARD.deriveFont(Font.BOLD, 11f));
        zoneBadge.add(badge);

        JPanel contenu = new JPanel();
        contenu.setOpaque(false);
        contenu.setLayout(new javax.swing.BoxLayout(contenu, javax.swing.BoxLayout.Y_AXIS));
        contenu.setBorder(BorderFactory.createEmptyBorder(12, 14, 8, 14));

        JTextArea nom = new JTextArea(produit.getNom());
        nom.setRows(2);
        nom.setLineWrap(true);
        nom.setWrapStyleWord(true);
        nom.setEditable(false);
        nom.setFocusable(false);
        nom.setOpaque(false);
        nom.setForeground(Theme.TEXTE);
        nom.setFont(Theme.POLICE_STANDARD.deriveFont(Font.BOLD, 17f));
        nom.setToolTipText(produit.getNom());
        nom.setAlignmentX(Component.LEFT_ALIGNMENT);
        nom.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        contenu.add(nom);

        String marque = produit.getMarque() == null || produit.getMarque().isBlank()
                ? " " : "Marque : " + produit.getMarque();
        JLabel marqueLabel = ligne(marque, Theme.TEXTE_SECONDAIRE, Theme.POLICE_STANDARD, 20);
        contenu.add(marqueLabel);

        String valeursAttributs = produit.getAttributs().stream()
                .map(sn.isep.marketplace.modele.AttributProduit::toString)
                .collect(java.util.stream.Collectors.joining(" · "));
        if (!valeursAttributs.isBlank()) {
            JLabel attributs = ligne(valeursAttributs, Theme.TEXTE_SECONDAIRE,
                    Theme.POLICE_STANDARD.deriveFont(12f), 20);
            attributs.setToolTipText(valeursAttributs);
            contenu.add(attributs);
        }

        contenu.add(ligne("Vendu par " + nomBoutique, Theme.TEXTE_SECONDAIRE,
                Theme.POLICE_STANDARD.deriveFont(Font.ITALIC, 12f), 20));
        JLabel prix = ligne(FormateurMontant.formater(offre.getPrix()), VERT,
                Theme.POLICE_STANDARD.deriveFont(Font.BOLD, 20f), 28);
        contenu.add(prix);

        int stockDisponible = offre.stockDisponible();
        JLabel stock = ligne(stockDisponible == 0 ? "Épuisé"
                        : stockDisponible <= 5 ? "Dernières unités · " + stockDisponible + " disponible(s)"
                        : stockDisponible + " disponible(s)",
                stockDisponible == 0 ? Theme.TEXTE_SECONDAIRE
                        : stockDisponible <= 5 ? new Color(190, 112, 34) : Theme.TEXTE_SECONDAIRE,
                Theme.POLICE_STANDARD.deriveFont(Font.BOLD, 12f), 20);
        contenu.add(stock);

        JPanel zoneBouton = new JPanel(new BorderLayout());
        zoneBouton.setOpaque(false);
        zoneBouton.setBorder(BorderFactory.createEmptyBorder(0, 14, 14, 14));
        JButton ajouter = Theme.boutonPrincipal("Ajouter au panier");
        ajouter.setEnabled(stockDisponible > 0);
        ajouter.addActionListener(e -> ajouterAuPanier(offre));
        zoneBouton.add(ajouter, BorderLayout.CENTER);

        carte.add(zoneBadge, BorderLayout.NORTH);
        carte.add(contenu, BorderLayout.CENTER);
        carte.add(zoneBouton, BorderLayout.SOUTH);
        return carte;
    }

    private static JLabel ligne(String texte, Color couleur, Font police, int hauteur) {
        JLabel label = new JLabel(texte);
        label.setForeground(couleur);
        label.setFont(police);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, hauteur));
        return label;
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
