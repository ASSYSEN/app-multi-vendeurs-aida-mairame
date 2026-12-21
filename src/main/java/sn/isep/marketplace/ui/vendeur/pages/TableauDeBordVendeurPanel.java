package sn.isep.marketplace.ui.vendeur.pages;

import sn.isep.marketplace.modele.OffreSousSeuil;
import sn.isep.marketplace.modele.TableauDeBordVendeur;
import sn.isep.marketplace.service.TableauDeBordService;
import sn.isep.marketplace.util.FormateurMontant;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.concurrent.ExecutionException;

public class TableauDeBordVendeurPanel extends VendeurPagePanel {
    private final TableauDeBordService tableauService;
    private final Runnable ouvrirSousCommandes;
    private final Runnable ouvrirStocks;
    private final JButton actualiser = new JButton("Actualiser");
    private final JLabel etat = creerEtat(" ");
    private final JLabel valeurATraiter = new JLabel("—");
    private final JLabel valeurAlertes = new JLabel("—");
    private final JLabel valeurCA = new JLabel("—");
    private final DefaultTableModel modeleAlertes = new DefaultTableModel(
            new String[]{"Produit", "Stock disponible", "Seuil"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };

    public TableauDeBordVendeurPanel(TableauDeBordService tableauService,
                                     Runnable ouvrirSousCommandes, Runnable ouvrirStocks) {
        super("Tableau de bord", "Un aperçu de l’activité de votre boutique.");
        this.tableauService = tableauService;
        this.ouvrirSousCommandes = ouvrirSousCommandes;
        this.ouvrirStocks = ouvrirStocks;

        JPanel contenu = new JPanel(new BorderLayout(0, 14));
        contenu.setOpaque(false);
        JPanel barre = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        barre.setOpaque(false);
        actualiser.addActionListener(e -> charger());
        barre.add(actualiser);

        JPanel cartes = new JPanel(new GridLayout(1, 3, 16, 16));
        cartes.setOpaque(false);
        cartes.add(creerCarte("À traiter", valeurATraiter, ouvrirSousCommandes));
        cartes.add(creerCarte("Alertes de stock", valeurAlertes, ouvrirStocks));
        cartes.add(creerCarte("Chiffre d'affaires du mois", valeurCA, null));

        JTable tableau = new JTable(modeleAlertes);
        tableau.setRowHeight(28);
        tableau.setFillsViewportHeight(true);
        tableau.setAutoCreateRowSorter(true);
        tableau.getTableHeader().setReorderingAllowed(false);
        JPanel liste = new JPanel(new BorderLayout(0, 8));
        liste.setOpaque(false);
        JLabel titre = new JLabel("Offres sous le seuil");
        titre.setForeground(TEXTE);
        titre.setFont(new Font("SansSerif", Font.BOLD, 16));
        liste.add(titre, BorderLayout.NORTH);
        liste.add(new JScrollPane(tableau), BorderLayout.CENTER);
        liste.add(etat, BorderLayout.SOUTH);

        JPanel centre = new JPanel(new BorderLayout(0, 14));
        centre.setOpaque(false);
        centre.add(cartes, BorderLayout.NORTH);
        centre.add(liste, BorderLayout.CENTER);
        contenu.add(barre, BorderLayout.NORTH);
        contenu.add(centre, BorderLayout.CENTER);
        definirContenu(contenu);
        charger();
    }

    private JPanel creerCarte(String titre, JLabel valeur, Runnable action) {
        JPanel carte = new JPanel(new BorderLayout(0, 12));
        carte.setBackground(Color.WHITE);
        carte.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(226, 233, 229)),
                BorderFactory.createEmptyBorder(20, 20, 20, 20)));
        JLabel labelTitre = new JLabel(titre);
        labelTitre.setForeground(TEXTE_SECONDAIRE);
        labelTitre.setFont(new Font("SansSerif", Font.PLAIN, 14));
        valeur.setForeground(new Color(35, 132, 96));
        valeur.setFont(new Font("SansSerif", Font.BOLD, 26));
        carte.add(labelTitre, BorderLayout.NORTH);
        carte.add(valeur, BorderLayout.CENTER);
        if (action != null) {
            carte.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            carte.setToolTipText("Ouvrir l'écran correspondant");
            MouseAdapter clic = new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { action.run(); }
            };
            carte.addMouseListener(clic);
            labelTitre.addMouseListener(clic);
            valeur.addMouseListener(clic);
        }
        return carte;
    }

    private void charger() {
        actualiser.setEnabled(false);
        etat.setForeground(TEXTE_SECONDAIRE);
        etat.setText("Chargement...");
        new SwingWorker<TableauDeBordVendeur, Void>() {
            @Override protected TableauDeBordVendeur doInBackground() { return tableauService.chargerVendeur(); }

            @Override protected void done() {
                actualiser.setEnabled(true);
                try {
                    afficher(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    afficherErreur("Le chargement a été interrompu.");
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    afficherErreur(cause == null || cause.getMessage() == null
                            ? "Impossible de charger le tableau de bord." : cause.getMessage());
                }
            }
        }.execute();
    }

    private void afficher(TableauDeBordVendeur donnees) {
        valeurATraiter.setText(Long.toString(donnees.sousCommandesATraiter()));
        valeurAlertes.setText(Long.toString(donnees.offresSousSeuil()));
        valeurAlertes.setForeground(donnees.offresSousSeuil() > 0 ? new Color(190, 45, 45) : new Color(35, 132, 96));
        valeurCA.setText(FormateurMontant.formater(donnees.chiffreAffairesMois()));
        modeleAlertes.setRowCount(0);
        for (OffreSousSeuil offre : donnees.offresEnAlerte()) {
            modeleAlertes.addRow(new Object[]{offre.nomProduit(), offre.stockDisponible(), offre.seuilAlerte()});
        }
        etat.setForeground(TEXTE_SECONDAIRE);
        etat.setText(donnees.offresEnAlerte().isEmpty() ? "Aucune alerte"
                : donnees.offresEnAlerte().size() + " offre(s) sous le seuil affichée(s). ");
    }

    private void afficherErreur(String message) {
        etat.setForeground(new Color(180, 40, 40));
        etat.setText(message);
    }
}
