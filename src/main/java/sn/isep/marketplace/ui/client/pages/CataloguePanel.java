package sn.isep.marketplace.ui.client.pages;

import sn.isep.marketplace.modele.Categorie;
import sn.isep.marketplace.modele.CritereRecherche;
import sn.isep.marketplace.modele.EtatOffre;
import sn.isep.marketplace.modele.FacettesRecherche;
import sn.isep.marketplace.modele.Offre;
import sn.isep.marketplace.modele.OffreRecherche;
import sn.isep.marketplace.modele.ResultatRecherche;
import sn.isep.marketplace.modele.TriRecherche;
import sn.isep.marketplace.modele.ValeurFacette;
import sn.isep.marketplace.service.CategorieService;
import sn.isep.marketplace.service.PanierService;
import sn.isep.marketplace.service.RechercheService;
import sn.isep.marketplace.ui.Theme;
import sn.isep.marketplace.util.FormateurMontant;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.Scrollable;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Graphics;
import java.awt.Rectangle;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;

/**
 * Catalogue client : les résultats et leurs facettes sont chargés par
 * RechercheService.
 */
public class CataloguePanel extends JPanel {
    private final CategorieService categorieService;
    private final RechercheService rechercheService;
    private final PanierService panierService;
    private final ChampRecherche texte = new ChampRecherche();
    private final JTextField prixMinimum = Theme.champTexte();
    private final JTextField prixMaximum = Theme.champTexte();
    private final JComboBox<CategorieOption> categories = new JComboBox<>();
    private final JCheckBox inclureEpuises = new JCheckBox("Inclure les produits épuisés");
    private final JComboBox<TriOption> tri = new JComboBox<>(TriOption.values());
    private final JPanel contenuFiltres = new JPanel();
    private static final int TAILLE_PAGE_CATALOGUE = 6;
    private final JPanel cartes = new JPanel(new GridLayout(0, 3, 14, 14));
    private final JPanel conteneurCartes = new JPanel(new BorderLayout());
    private final JScrollPane defilementCartes = new JScrollPane(conteneurCartes);
    private final JLabel nombreResultats = new JLabel("0 résultat");
    private final JLabel statut = new JLabel(" ");
    private final JPanel affichage = new JPanel(new BorderLayout());
    private final JLabel messageVide = new JLabel("Aucun résultat, essayez d'autres filtres", SwingConstants.CENTER);
    private final JLabel messageErreurRecherche = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel indicateurPage = new JLabel("Page 1 / 1");
    private final JButton pagePrecedente = Theme.boutonSecondaire("Précédent");
    private final JButton pageSuivante = Theme.boutonSecondaire("Suivant");
    private final Set<String> marquesSelectionnees = new LinkedHashSet<>();
    private final Set<String> boutiquesSelectionnees = new LinkedHashSet<>();
    private final Set<String> etatsSelectionnes = new LinkedHashSet<>();
    private final Map<String, Set<String>> attributsSelectionnes = new LinkedHashMap<>();
    private final Set<String> sectionsRepliees = new LinkedHashSet<>();
    private final Set<String> sectionsEtendues = new LinkedHashSet<>();
    private final Timer antiRebondTexte;
    private final Timer antiRebondPrix;
    private SwingWorker<?, ?> rechercheEnCours;
    private FacettesRecherche facettesCourantes;
    private long numeroRecherche;
    private boolean reconstruireFacettes;
    private boolean modifierCategories;
    private int page;

    public CataloguePanel(CategorieService categorieService, RechercheService rechercheService,
            PanierService panierService) {
        super(new BorderLayout(16, 0));
        this.categorieService = categorieService;
        this.rechercheService = rechercheService;
        this.panierService = panierService;
        setBackground(Theme.FOND);
        setBorder(BorderFactory.createEmptyBorder(24, 26, 22, 26));

        antiRebondTexte = new Timer(300, event -> rechercherDepuisLaPremierePage());
        antiRebondTexte.setRepeats(false);
        antiRebondPrix = new Timer(300, event -> rechercherDepuisLaPremierePage());
        antiRebondPrix.setRepeats(false);

        add(creerVoletFiltres(), BorderLayout.WEST);
        add(creerZoneResultats(), BorderLayout.CENTER);
        connecterEvenements();
        chargerCategories();
        rechercherDepuisLaPremierePage();
    }

    private static final class PanneauSuivantLargeur extends JPanel implements javax.swing.Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) {
            return 64;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    private JPanel creerVoletFiltres() {
        JPanel volet = new JPanel(new BorderLayout(0, 8));
        volet.setBackground(Theme.SURFACE);
        volet.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDURE), BorderFactory.createEmptyBorder(12, 14, 12, 8)));
        volet.setPreferredSize(new Dimension(290, 0));

        JPanel filtres = new PanneauSuivantLargeur();
        filtres.setLayout(new BoxLayout(filtres, BoxLayout.Y_AXIS));
        filtres.setOpaque(false);
        JPanel enteteFiltres = new JPanel(new BorderLayout());
        enteteFiltres.setOpaque(false);
        enteteFiltres.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel titre = Theme.titre("Filtres");
        titre.setFont(titre.getFont().deriveFont(Font.BOLD, 17f));
        JButton reinitialiser = Theme.boutonSecondaire("Réinitialiser");
        reinitialiser.setFont(Theme.POLICE_STANDARD.deriveFont(Font.BOLD, 11f));
        reinitialiser.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDURE_VERTE), BorderFactory.createEmptyBorder(5, 7, 5, 7)));
        reinitialiser.addActionListener(event -> reinitialiserFiltres());
        enteteFiltres.add(titre, BorderLayout.WEST);
        enteteFiltres.add(reinitialiser, BorderLayout.EAST);
        volet.add(enteteFiltres, BorderLayout.NORTH);
        filtres.add(Box.createVerticalStrut(2));
        filtres.add(separateur());
        filtres.add(labelFiltre("Rechercher"));
        filtres.add(Box.createVerticalStrut(4));
        JPanel zoneTexte = new JPanel(new BorderLayout(6, 0));
        zoneTexte.setOpaque(false);
        zoneTexte.setAlignmentX(Component.LEFT_ALIGNMENT);
        zoneTexte.add(texte, BorderLayout.CENTER);
        texte.setPreferredSize(new Dimension(190, 36));
        JButton rechercher = Theme.boutonPrincipal("OK");
        rechercher.setToolTipText("Rechercher");
        rechercher.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDURE_VERTE), BorderFactory.createEmptyBorder(7, 9, 7, 9)));
        rechercher.setPreferredSize(new Dimension(64, 36));
        rechercher.addActionListener(event -> {
            antiRebondTexte.stop();
            rechercherDepuisLaPremierePage();
        });
        zoneTexte.add(rechercher, BorderLayout.EAST);
        filtres.add(zoneTexte);
        filtres.add(Box.createVerticalStrut(10));
        filtres.add(separateur());

        filtres.add(labelFiltre("Catégorie"));
        categories.setRenderer((liste, valeur, index, selectionne, focus) -> {
            JLabel rendu = new JLabel(valeur == null ? "Toutes les catégories" : valeur.libelle());
            rendu.setOpaque(true);
            rendu.setBackground(selectionne ? Theme.SELECTION : Theme.SURFACE);
            rendu.setForeground(Theme.TEXTE);
            rendu.setBorder(BorderFactory.createEmptyBorder(5, 7, 5, 7));
            return rendu;
        });
        categories.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        categories.setAlignmentX(Component.LEFT_ALIGNMENT);
        categories.setFont(Theme.POLICE_STANDARD);
        categories.setForeground(Theme.TEXTE);
        categories.setBackground(Theme.SURFACE);
        filtres.add(categories);
        filtres.add(Box.createVerticalStrut(10));
        filtres.add(separateur());

        filtres.add(labelFiltre("Prix (FCFA)"));
        JPanel prix = new JPanel(new GridLayout(1, 2, 8, 0));
        prix.setOpaque(false);
        prix.setAlignmentX(Component.LEFT_ALIGNMENT);
        prix.add(creerChampPrix("Min", prixMinimum));
        prix.add(creerChampPrix("Max", prixMaximum));
        prixMinimum.setPreferredSize(new Dimension(0, 34));
        prixMaximum.setPreferredSize(new Dimension(0, 34));
        prixMinimum.setToolTipText("Prix minimum");
        prixMaximum.setToolTipText("Prix maximum");
        filtres.add(prix);
        filtres.add(Box.createVerticalStrut(10));
        inclureEpuises.setOpaque(false);
        inclureEpuises.setForeground(Theme.TEXTE);
        inclureEpuises.setAlignmentX(Component.LEFT_ALIGNMENT);
        filtres.add(inclureEpuises);
        filtres.add(Box.createVerticalStrut(10));
        filtres.add(separateur());

        contenuFiltres.setLayout(new BoxLayout(contenuFiltres, BoxLayout.Y_AXIS));
        contenuFiltres.setOpaque(false);
        contenuFiltres.setAlignmentX(Component.LEFT_ALIGNMENT);
        filtres.add(contenuFiltres);
        filtres.add(separateur());
        filtres.add(Box.createVerticalStrut(12));

        JScrollPane scroll = new JScrollPane(filtres);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        styliserDefilement(scroll.getVerticalScrollBar());
        volet.add(scroll, BorderLayout.CENTER);
        return volet;
    }

    private static void styliserDefilement(JScrollBar barre) {
        barre.setUI(new BasicScrollBarUI() {
            @Override
            protected void configureScrollBarColors() {
                thumbColor = Theme.BORDURE_VERTE;
                trackColor = Theme.FOND;
            }

            @Override
            protected JButton createDecreaseButton(int orientation) {
                return boutonInvisible();
            }

            @Override
            protected JButton createIncreaseButton(int orientation) {
                return boutonInvisible();
            }

            @Override
            protected void paintThumb(Graphics g, javax.swing.JComponent c, Rectangle bounds) {
                if (bounds.isEmpty() || !scrollbar.isEnabled())
                    return;
                g.setColor(Theme.BORDURE_VERTE);
                g.fillRoundRect(bounds.x + 2, bounds.y + 2, Math.max(3, bounds.width - 4),
                        Math.max(3, bounds.height - 4), 6, 6);
            }

            @Override
            protected Dimension getMinimumThumbSize() {
                return new Dimension(8, 28);
            }

            @Override
            public Dimension getPreferredSize(javax.swing.JComponent c) {
                return scrollbar.getOrientation() == JScrollBar.VERTICAL
                        ? new Dimension(9, super.getPreferredSize(c).height)
                        : new Dimension(super.getPreferredSize(c).width, 9);
            }

            private JButton boutonInvisible() {
                JButton bouton = new JButton();
                bouton.setPreferredSize(new Dimension(0, 0));
                bouton.setMinimumSize(new Dimension(0, 0));
                bouton.setMaximumSize(new Dimension(0, 0));
                return bouton;
            }
        });
    }

    private static JLabel labelFiltre(String texte) {
        JLabel label = new JLabel(texte);
        label.setFont(Theme.POLICE_STANDARD.deriveFont(Font.BOLD, 12f));
        label.setForeground(Theme.TEXTE);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private static JSeparator separateur() {
        JSeparator separateur = new JSeparator(SwingConstants.HORIZONTAL);
        separateur.setForeground(Theme.BORDURE);
        separateur.setBackground(Theme.BORDURE);
        separateur.setAlignmentX(Component.LEFT_ALIGNMENT);
        separateur.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        return separateur;
    }

    private static JPanel creerChampPrix(String libelle, JTextField champ) {
        JPanel groupe = new JPanel();
        groupe.setOpaque(false);
        groupe.setLayout(new BoxLayout(groupe, BoxLayout.Y_AXIS));
        groupe.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel label = labelFiltre(libelle);
        groupe.add(label);
        groupe.add(Box.createVerticalStrut(3));
        groupe.add(champ);
        return groupe;
    }

    private JPanel creerZoneResultats() {
        JPanel zone = new JPanel(new BorderLayout(0, 12));
        zone.setOpaque(false);
        JPanel barre = new JPanel(new BorderLayout(12, 0));
        barre.setOpaque(false);
        JPanel gauche = new JPanel(new BorderLayout(0, 4));
        gauche.setOpaque(false);
        gauche.add(Theme.titre("Catalogue"), BorderLayout.NORTH);
        nombreResultats.setForeground(Theme.TEXTE_SECONDAIRE);
        gauche.add(nombreResultats, BorderLayout.SOUTH);
        barre.add(gauche, BorderLayout.WEST);

        JPanel triZone = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        triZone.setOpaque(false);
        triZone.add(new JLabel("Trier par :"));
        tri.setFont(Theme.POLICE_STANDARD);
        tri.setForeground(Theme.TEXTE);
        tri.setBackground(Theme.SURFACE);
        tri.addActionListener(event -> {
            if (!reconstruireFacettes)
                rechercherDepuisLaPremierePage();
        });
        triZone.add(tri);
        barre.add(triZone, BorderLayout.EAST);
        zone.add(barre, BorderLayout.NORTH);

        affichage.setOpaque(false);
        cartes.setOpaque(false);
        conteneurCartes.setOpaque(false);
        conteneurCartes.add(cartes, BorderLayout.NORTH);
        defilementCartes.setBorder(BorderFactory.createEmptyBorder());
        defilementCartes.setOpaque(false);
        defilementCartes.getViewport().setBackground(Theme.FOND);
        defilementCartes.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        defilementCartes.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        defilementCartes.getVerticalScrollBar().setUnitIncrement(16);
        messageVide.setForeground(Theme.TEXTE_SECONDAIRE);
        messageVide.setFont(Theme.POLICE_STANDARD.deriveFont(Font.BOLD, 16f));
        affichage.add(defilementCartes, BorderLayout.CENTER);
        zone.add(affichage, BorderLayout.CENTER);

        JPanel bas = new JPanel(new BorderLayout());
        bas.setOpaque(false);
        statut.setForeground(Theme.TEXTE_SECONDAIRE);
        bas.add(statut, BorderLayout.WEST);
        JPanel pagination = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        pagination.setOpaque(false);
        pagePrecedente.addActionListener(event -> rechercherPage(page - 1));
        pageSuivante.addActionListener(event -> rechercherPage(page + 1));
        pagination.add(pagePrecedente);
        pagination.add(indicateurPage);
        pagination.add(pageSuivante);
        bas.add(pagination, BorderLayout.EAST);
        zone.add(bas, BorderLayout.SOUTH);
        return zone;
    }

    private void connecterEvenements() {
        texte.addActionListener(event -> {
            antiRebondTexte.stop();
            rechercherDepuisLaPremierePage();
        });
        texte.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                antiRebondTexte.restart();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                antiRebondTexte.restart();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                antiRebondTexte.restart();
            }
        });
        prixMinimum.getDocument().addDocumentListener(documentListener(antiRebondPrix));
        prixMaximum.getDocument().addDocumentListener(documentListener(antiRebondPrix));
        categories.addActionListener(event -> {
            if (!modifierCategories)
                rechercherDepuisLaPremierePage();
        });
        inclureEpuises.addActionListener(event -> rechercherDepuisLaPremierePage());
    }

    private static DocumentListener documentListener(Timer timer) {
        return new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                timer.restart();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                timer.restart();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                timer.restart();
            }
        };
    }

    private void chargerCategories() {
        new SwingWorker<List<Categorie>, Void>() {
            @Override
            protected List<Categorie> doInBackground() {
                return categorieService.listerToutes();
            }

            @Override
            protected void done() {
                try {
                    List<Categorie> resultat = get();
                    modifierCategories = true;
                    categories.removeAllItems();
                    categories.addItem(new CategorieOption(null, "Toutes les catégories"));
                    for (Categorie categorie : resultat) {
                        String libelle = (categorie.getParentId() == null ? "" : "   ↳ ") + categorie.getNom();
                        categories.addItem(new CategorieOption(categorie.getId(), libelle));
                    }
                    modifierCategories = false;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    afficherErreur("Chargement des catégories interrompu.");
                } catch (ExecutionException e) {
                    modifierCategories = false;
                    afficherErreur(messageErreur(e, "Impossible de charger les catégories."));
                }
            }
        }.execute();
    }

    private void rechercherDepuisLaPremierePage() {
        page = 0;
        lancerRecherche();
    }

    private void rechercherPage(int nouvellePage) {
        if (nouvellePage < 0)
            return;
        page = nouvellePage;
        lancerRecherche();
    }

    private void lancerRecherche() {
        final CritereRecherche criteres;
        try {
            criteres = construireCriteres(page);
        } catch (NumberFormatException e) {
            afficherErreur("Saisissez des prix valides, par exemple 12500.");
            return;
        }

        long requete = ++numeroRecherche;
        if (rechercheEnCours != null)
            rechercheEnCours.cancel(true);
        statut.setText("Chargement...");
        statut.setForeground(Theme.TEXTE_SECONDAIRE);
        pagePrecedente.setEnabled(false);
        pageSuivante.setEnabled(false);
        rechercheEnCours = new SwingWorker<ResultatRecherche, Void>() {
            @Override
            protected ResultatRecherche doInBackground() {
                return rechercheService.rechercher(criteres);
            }

            @Override
            protected void done() {
                if (requete != numeroRecherche || isCancelled())
                    return;
                try {
                    afficherResultat(get());
                    statut.setForeground(Theme.TEXTE_SECONDAIRE);
                    statut.setText(" ");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    afficherErreur("Recherche interrompue.");
                } catch (ExecutionException e) {
                    afficherErreurRecherche(messageErreur(e, "Impossible de rechercher les produits."));
                } catch (CancellationException ignored) {
                    // Une recherche plus récente a remplacé celle-ci.
                }
            }
        };
        rechercheEnCours.execute();
    }

    private CritereRecherche construireCriteres(int pageDemandee) {
        CategorieOption categorie = (CategorieOption) categories.getSelectedItem();
        List<String> marques = new ArrayList<>(marquesSelectionnees);
        List<Long> boutiques = boutiquesSelectionnees.stream().map(Long::valueOf).toList();
        List<EtatOffre> etats = etatsSelectionnes.stream().map(EtatOffre::valueOf).toList();
        Map<String, List<String>> attributs = new LinkedHashMap<>();
        attributsSelectionnes.forEach((nom, valeurs) -> {
            if (!valeurs.isEmpty())
                attributs.put(nom, new ArrayList<>(valeurs));
        });
        return new CritereRecherche(texte.getText(), categorie == null ? null : categorie.id(),
                lirePrix(prixMinimum), lirePrix(prixMaximum), null, null, attributs,
                !inclureEpuises.isSelected(), ((TriOption) tri.getSelectedItem()).tri(),
                pageDemandee, CritereRecherche.TAILLE_PAR_DEFAUT, null, marques, boutiques, etats);
    }

    private static BigDecimal lirePrix(JTextField champ) {
        String valeur = champ.getText().trim().replace(" ", "").replace(',', '.');
        return valeur.isEmpty() ? null : new BigDecimal(valeur);
    }

    private void afficherResultat(ResultatRecherche resultat) {
        page = resultat.page();
        facettesCourantes = resultat.facettes();
        nombreResultats.setText(resultat.total() + (resultat.total() == 1 ? " résultat" : " résultats"));
        cartes.removeAll();
        for (OffreRecherche offre : resultat.offres()) {
            cartes.add(creerCarte(offre));
        }
        boolean vide = resultat.offres().isEmpty();
        affichage.removeAll();
        if (vide) {
            affichage.add(creerPanneauVide(), BorderLayout.CENTER);
        } else {
            affichage.add(defilementCartes, BorderLayout.CENTER);
        }
        reconstruirePanneauFacettes(resultat.facettes());
        int nombrePages = Math.max(1, (int) ((resultat.total() + resultat.taille() - 1) / resultat.taille()));
        indicateurPage.setText("Page " + (page + 1) + " / " + nombrePages);
        pagePrecedente.setEnabled(page > 0);
        pageSuivante.setEnabled(page + 1 < nombrePages);
        cartes.revalidate();
        cartes.repaint();
        affichage.revalidate();
        affichage.repaint();
    }

    private JPanel creerPanneauVide() {
        JPanel panneau = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        panneau.setOpaque(false);
        panneau.add(messageVide);
        JButton reinitialiser = new JButton("<html><u>Réinitialiser</u></html>");
        reinitialiser.setForeground(Theme.VERT_FONCE);
        reinitialiser.setFont(Theme.POLICE_STANDARD.deriveFont(Font.BOLD));
        reinitialiser.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
        reinitialiser.setContentAreaFilled(false);
        reinitialiser.setFocusPainted(false);
        reinitialiser.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        reinitialiser.addActionListener(event -> reinitialiserFiltres());
        panneau.add(reinitialiser);
        return panneau;
    }

    private void afficherErreurRecherche(String message) {
        messageErreurRecherche.setText(message);
        messageErreurRecherche.setForeground(Theme.ROUGE);
        JPanel panneau = new JPanel();
        panneau.setLayout(new BoxLayout(panneau, BoxLayout.Y_AXIS));
        panneau.setOpaque(false);
        messageErreurRecherche.setAlignmentX(Component.CENTER_ALIGNMENT);
        panneau.add(messageErreurRecherche);
        panneau.add(Box.createVerticalStrut(10));
        JButton reessayer = Theme.boutonSecondaire("Réessayer");
        reessayer.setAlignmentX(Component.CENTER_ALIGNMENT);
        reessayer.addActionListener(event -> lancerRecherche());
        panneau.add(reessayer);
        affichage.removeAll();
        affichage.add(panneau, BorderLayout.CENTER);
        affichage.revalidate();
        affichage.repaint();
        afficherErreur(message);
    }

    private void reconstruirePanneauFacettes(sn.isep.marketplace.modele.FacettesRecherche facettes) {
        reconstruireFacettes = true;
        contenuFiltres.removeAll();
        ajouterSection("Marque", facettes.marques(), marquesSelectionnees, false);
        ajouterSection("Boutique", facettes.boutiques(), boutiquesSelectionnees, false);
        ajouterSection("État", facettes.etats(), etatsSelectionnes, false);
        facettes.attributs().forEach((nom, valeurs) -> {
            Set<String> selection = attributsSelectionnes.computeIfAbsent(nom, ignored -> new LinkedHashSet<>());
            ajouterSection(nom, valeurs, selection, true);
        });
        contenuFiltres.revalidate();
        contenuFiltres.repaint();
        reconstruireFacettes = false;
    }

    private void ajouterSection(String titre, List<ValeurFacette> valeurs, Set<String> selection, boolean attribut) {
        if (valeurs.isEmpty())
            return;
        boolean repliee = sectionsRepliees.contains(titre);
        JButton enTete = new JButton((repliee ? "▸  " : "▾  ") + titre);
        enTete.setHorizontalAlignment(SwingConstants.LEFT);
        enTete.setFont(Theme.POLICE_STANDARD.deriveFont(Font.BOLD));
        enTete.setForeground(Theme.TEXTE);
        enTete.setBackground(Theme.SURFACE);
        enTete.setBorder(BorderFactory.createEmptyBorder(9, 0, 4, 0));
        enTete.setContentAreaFilled(false);
        enTete.setFocusPainted(false);
        enTete.setAlignmentX(Component.LEFT_ALIGNMENT);
        enTete.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        enTete.addActionListener(event -> {
            if (!sectionsRepliees.add(titre))
                sectionsRepliees.remove(titre);
            if (facettesCourantes != null)
                reconstruirePanneauFacettes(facettesCourantes);
        });
        contenuFiltres.add(enTete);
        if (!repliee) {
            boolean toutAfficher = sectionsEtendues.contains(titre);
            int limite = toutAfficher ? valeurs.size() : Math.min(10, valeurs.size());
            for (int i = 0; i < limite; i++) {
                ValeurFacette valeur = valeurs.get(i);
                String cle = valeur.cle();
                JCheckBox choix = new JCheckBox(valeur.libelle() + " (" + valeur.nombre() + ")");
                choix.setOpaque(false);
                choix.setForeground(Theme.TEXTE_SECONDAIRE);
                choix.setSelected(selection.contains(cle));
                choix.setAlignmentX(Component.LEFT_ALIGNMENT);
                choix.addActionListener(event -> {
                    if (choix.isSelected()) {
                        selection.add(cle);
                    } else {
                        selection.remove(cle);
                    }
                    if (attribut && selection.isEmpty())
                        attributsSelectionnes.remove(titre);
                    rechercherDepuisLaPremierePage();
                });
                contenuFiltres.add(choix);
            }
            if (valeurs.size() > 10) {
                JButton voirPlus = new JButton(toutAfficher ? "Voir moins" : "Voir plus");
                voirPlus.setAlignmentX(Component.LEFT_ALIGNMENT);
                voirPlus.setForeground(Theme.VERT_FONCE);
                voirPlus.setFont(Theme.POLICE_STANDARD.deriveFont(Font.BOLD, 12f));
                voirPlus.setContentAreaFilled(false);
                voirPlus.setBorder(BorderFactory.createEmptyBorder(3, 0, 5, 0));
                voirPlus.setFocusPainted(false);
                voirPlus.addActionListener(event -> {
                    if (toutAfficher)
                        sectionsEtendues.remove(titre);
                    else
                        sectionsEtendues.add(titre);
                    if (facettesCourantes != null)
                        reconstruirePanneauFacettes(facettesCourantes);
                });
                contenuFiltres.add(voirPlus);
            }
        }
        contenuFiltres.add(separateur());
    }

    private void reinitialiserFiltres() {
        antiRebondTexte.stop();
        antiRebondPrix.stop();
        texte.setText("");
        prixMinimum.setText("");
        prixMaximum.setText("");
        antiRebondTexte.stop();
        antiRebondPrix.stop();
        modifierCategories = true;
        categories.setSelectedIndex(0);
        modifierCategories = false;
        inclureEpuises.setSelected(false);
        reconstruireFacettes = true;
        tri.setSelectedItem(TriOption.PERTINENCE);
        reconstruireFacettes = false;
        marquesSelectionnees.clear();
        boutiquesSelectionnees.clear();
        etatsSelectionnes.clear();
        attributsSelectionnes.clear();
        sectionsRepliees.clear();
        sectionsEtendues.clear();
        rechercherDepuisLaPremierePage();
    }

    private JPanel creerCarte(OffreRecherche resultat) {
        Offre offre = resultat.offre();
        var produit = resultat.produit();
        JPanel carte = new JPanel(new BorderLayout(0, 0));
        carte.setMinimumSize(new Dimension(0, 280));
        carte.setPreferredSize(new Dimension(250, 280));
        carte.setBackground(Theme.SURFACE);
        carte.setBorder(BorderFactory.createLineBorder(Theme.BORDURE));

        JPanel bandeau = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        bandeau.setBackground(Theme.SURFACE);
        bandeau.setBorder(BorderFactory.createEmptyBorder(10, 14, 0, 14));
        JLabel badge = new JLabel(offre.getEtat().name());
        badge.setOpaque(true);
        badge.setForeground(Color.WHITE);
        badge.setBackground(offre.getEtat() == EtatOffre.NEUF ? Theme.VERT : new Color(190, 112, 34));
        badge.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        badge.setFont(Theme.POLICE_STANDARD.deriveFont(Font.BOLD, 11f));
        bandeau.add(badge);

        JPanel contenu = new JPanel();
        contenu.setOpaque(false);
        contenu.setLayout(new BoxLayout(contenu, BoxLayout.Y_AXIS));
        contenu.setBorder(BorderFactory.createEmptyBorder(12, 14, 8, 14));
        JLabel nom = new NomProduitLabel(produit.getNom());
        nom.setAlignmentX(Component.LEFT_ALIGNMENT);
        nom.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        contenu.add(nom);

        String marque = produit.getMarque() == null || produit.getMarque().isBlank()
                ? " "
                : "Marque : " + produit.getMarque();
        contenu.add(ligne(marque, Theme.TEXTE_SECONDAIRE, Theme.POLICE_STANDARD, 20));
        String attributs = produit.getAttributs().stream().map(Object::toString)
                .collect(java.util.stream.Collectors.joining(" · "));
        contenu.add(ligne(attributs.isBlank() ? " " : attributs, Theme.TEXTE_SECONDAIRE,
                Theme.POLICE_STANDARD.deriveFont(12f), 20));
        JLabel boutique = ligne("Vendu par " + resultat.nomBoutique(), Theme.TEXTE_SECONDAIRE,
                Theme.POLICE_STANDARD.deriveFont(Font.ITALIC, 12f), 20);
        boutique.setToolTipText(boutique.getText());
        contenu.add(boutique);
        contenu.add(ligne(FormateurMontant.formater(offre.getPrix()), Theme.VERT,
                Theme.POLICE_STANDARD.deriveFont(Font.BOLD, 20f), 28));

        int stock = offre.stockDisponible();
        JLabel stockLabel = ligne(stock == 0 ? "Épuisé"
                : stock <= 5 ? "Dernières unités · " + stock + " disponible(s)" : stock + " disponible(s)",
                stock == 0 ? Theme.TEXTE_SECONDAIRE : stock <= 5 ? new Color(190, 112, 34) : Theme.TEXTE_SECONDAIRE,
                Theme.POLICE_STANDARD.deriveFont(Font.BOLD, 12f), 20);
        contenu.add(stockLabel);

        JPanel zoneBouton = new JPanel(new BorderLayout());
        zoneBouton.setOpaque(false);
        zoneBouton.setBorder(BorderFactory.createEmptyBorder(0, 14, 14, 14));
        JButton ajouter = Theme.boutonPrincipal("Ajouter au panier");
        ajouter.setEnabled(stock > 0);
        ajouter.addActionListener(event -> ajouterAuPanier(offre));
        zoneBouton.add(ajouter, BorderLayout.CENTER);
        carte.add(bandeau, BorderLayout.NORTH);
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
        if (saisie == null)
            return;
        try {
            int quantite = Integer.parseInt(saisie.trim());
            statut.setText("Ajout au panier en cours...");
            new SwingWorker<Void, Void>() {
                @Override
                protected Void doInBackground() {
                    panierService.ajouterOffre(offre.getId(), quantite);
                    return null;
                }

                @Override
                protected void done() {
                    try {
                        get();
                        statut.setText("Offre ajoutée au panier.");
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        afficherErreur("Ajout au panier interrompu.");
                    } catch (ExecutionException e) {
                        afficherErreur(messageErreur(e, "Impossible d'ajouter cette offre au panier."));
                    }
                }
            }.execute();
        } catch (NumberFormatException e) {
            afficherErreur("Saisissez une quantité entière positive.");
        }
    }

    private void afficherErreur(String message) {
        statut.setText(message);
        statut.setForeground(Theme.ROUGE);
    }

    private static String messageErreur(Exception e, String defaut) {
        Throwable cause = e.getCause();
        return cause == null || cause.getMessage() == null || cause.getMessage().isBlank()
                ? defaut
                : cause.getMessage();
    }

    private record CategorieOption(Long id, String libelle) {
        @Override
        public String toString() {
            return libelle;
        }
    }

    private enum TriOption {
        PERTINENCE("Pertinence", TriRecherche.PERTINENCE),
        PRIX_CROISSANT("Prix croissant", TriRecherche.PRIX_CROISSANT),
        PRIX_DECROISSANT("Prix décroissant", TriRecherche.PRIX_DECROISSANT),
        NOUVEAUTE("Nouveauté", TriRecherche.NOUVEAUTE);

        private final String libelle;
        private final TriRecherche tri;

        TriOption(String libelle, TriRecherche tri) {
            this.libelle = libelle;
            this.tri = tri;
        }

        TriRecherche tri() {
            return tri;
        }

        @Override
        public String toString() {
            return libelle;
        }
    }

    private static final class NomProduitLabel extends JLabel {
        private final String nomComplet;

        private NomProduitLabel(String nomComplet) {
            this.nomComplet = nomComplet == null ? "" : nomComplet;
            setFont(Theme.POLICE_STANDARD.deriveFont(Font.BOLD, 17f));
            setForeground(Theme.TEXTE);
            setToolTipText(this.nomComplet);
            setPreferredSize(new Dimension(220, 42));
            setMinimumSize(new Dimension(0, 42));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        }

        @Override
        protected void paintComponent(java.awt.Graphics graphics) {
            super.paintComponent(graphics);
            java.awt.Graphics2D copie = (java.awt.Graphics2D) graphics.create();
            copie.setFont(getFont());
            copie.setColor(getForeground());
            java.awt.FontMetrics metriques = copie.getFontMetrics();
            java.awt.Insets marges = getInsets();
            int largeur = Math.max(1, getWidth() - marges.left - marges.right);
            List<String> lignes = decouper(nomComplet, metriques, largeur);
            int hauteurLigne = metriques.getHeight();
            int y = marges.top + metriques.getAscent();
            for (int i = 0; i < Math.min(2, lignes.size()); i++) {
                boolean tronquee = metriques.stringWidth(lignes.get(i)) > largeur
                        || (i == 1 && lignes.size() > 2);
                String ligne = tronquee ? ajouterEllipsis(lignes.get(i), metriques, largeur) : lignes.get(i);
                copie.drawString(ligne, marges.left, y + i * hauteurLigne);
            }
            copie.dispose();
        }

        private static List<String> decouper(String texte, java.awt.FontMetrics metriques, int largeur) {
            List<String> lignes = new ArrayList<>();
            StringBuilder ligne = new StringBuilder();
            for (String mot : texte.trim().split("\\s+")) {
                if (mot.isEmpty())
                    continue;
                String candidate = ligne.isEmpty() ? mot : ligne + " " + mot;
                if (ligne.length() > 0 && metriques.stringWidth(candidate) > largeur) {
                    lignes.add(ligne.toString());
                    ligne.setLength(0);
                    ligne.append(mot);
                } else {
                    ligne.setLength(0);
                    ligne.append(candidate);
                }
            }
            if (ligne.length() > 0 || lignes.isEmpty())
                lignes.add(ligne.toString());
            return lignes;
        }

        private static String ajouterEllipsis(String texte, java.awt.FontMetrics metriques, int largeur) {
            String points = "…";
            String resultat = texte;
            while (!resultat.isEmpty() && metriques.stringWidth(resultat + points) > largeur) {
                resultat = resultat.substring(0, resultat.length() - 1);
            }
            return resultat + points;
        }
    }

    private static final class ChampRecherche extends JTextField {
        private static final String INDICATION = "Nom ou description";

        private ChampRecherche() {
            setFont(Theme.POLICE_STANDARD);
            setForeground(Theme.TEXTE);
            setBackground(Theme.SURFACE);
            setCaretColor(Theme.VERT_FONCE);
            setBorder(Theme.champTexte().getBorder());
            setToolTipText(INDICATION);
        }

        @Override
        protected void paintComponent(java.awt.Graphics graphics) {
            super.paintComponent(graphics);
            if (getText().isEmpty() && !isFocusOwner()) {
                java.awt.Graphics2D copie = (java.awt.Graphics2D) graphics.create();
                copie.setColor(Theme.TEXTE_SECONDAIRE);
                copie.setFont(getFont());
                java.awt.Insets marge = getInsets();
                java.awt.FontMetrics metrics = copie.getFontMetrics();
                copie.drawString(INDICATION, marge.left + 1,
                        (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
                copie.dispose();
            }
        }
    }
}
