package sn.isep.marketplace.ui.admin.pages;

import sn.isep.marketplace.modele.TableauDeBordAdmin;
import sn.isep.marketplace.service.TableauDeBordService;
import sn.isep.marketplace.util.FormateurMontant;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.concurrent.ExecutionException;

/** Synthèse des boutiques à valider et des commissions de la marketplace. */
public class TableauDeBordPanel extends AdminPagePanel {
    private final TableauDeBordService tableauService;
    private final Runnable ouvrirBoutiques;
    private final JButton actualiser = new JButton("Actualiser");
    private final JLabel etat = new JLabel(" ");
    private final JLabel boutiques = new JLabel("—");
    private final JLabel commissionsTotal = new JLabel("Total : —");
    private final JLabel commissionsMois = new JLabel("Ce mois : —");

    public TableauDeBordPanel(TableauDeBordService tableauService, Runnable ouvrirBoutiques) {
        super("Tableau de bord", "Vue générale de l’activité de la marketplace.");
        this.tableauService = tableauService;
        this.ouvrirBoutiques = ouvrirBoutiques;

        JPanel contenu = new JPanel(new BorderLayout(0, 16));
        contenu.setOpaque(false);
        JPanel barre = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        barre.setOpaque(false);
        actualiser.addActionListener(e -> charger());
        barre.add(actualiser);

        JPanel cartes = new JPanel(new GridLayout(1, 2, 16, 16));
        cartes.setOpaque(false);
        cartes.add(creerCarteBoutiques());
        cartes.add(creerCarteCommissions());
        etat.setForeground(TEXTE_SECONDAIRE);
        etat.setFont(new Font("SansSerif", Font.PLAIN, 13));
        contenu.add(barre, BorderLayout.NORTH);
        contenu.add(cartes, BorderLayout.CENTER);
        contenu.add(etat, BorderLayout.SOUTH);
        definirContenu(contenu);
        charger();
    }

    private JPanel creerCarteBoutiques() {
        JPanel carte = creerCarte();
        JLabel titre = titre("Boutiques à valider");
        styleValeur(boutiques);
        carte.add(titre, BorderLayout.NORTH);
        carte.add(boutiques, BorderLayout.CENTER);
        carte.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        carte.setToolTipText("Ouvrir les demandes de validation des boutiques");
        MouseAdapter clic = new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { ouvrirBoutiques.run(); }
        };
        carte.addMouseListener(clic);
        titre.addMouseListener(clic);
        boutiques.addMouseListener(clic);
        return carte;
    }

    private JPanel creerCarteCommissions() {
        JPanel carte = creerCarte();
        JLabel titre = titre("Commissions perçues");
        styleValeur(commissionsTotal);
        commissionsMois.setForeground(TEXTE);
        commissionsMois.setFont(new Font("SansSerif", Font.BOLD, 18));
        JPanel montants = new JPanel(new GridLayout(2, 1, 0, 8));
        montants.setOpaque(false);
        montants.add(commissionsTotal);
        montants.add(commissionsMois);
        carte.add(titre, BorderLayout.NORTH);
        carte.add(montants, BorderLayout.CENTER);
        return carte;
    }

    private JPanel creerCarte() {
        JPanel carte = new JPanel(new BorderLayout(0, 12));
        carte.setBackground(Color.WHITE);
        carte.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(226, 233, 229)),
                BorderFactory.createEmptyBorder(20, 20, 20, 20)));
        return carte;
    }

    private JLabel titre(String texte) {
        JLabel label = new JLabel(texte);
        label.setForeground(TEXTE_SECONDAIRE);
        label.setFont(new Font("SansSerif", Font.PLAIN, 15));
        return label;
    }

    private void styleValeur(JLabel label) {
        label.setForeground(new Color(35, 132, 96));
        label.setFont(new Font("SansSerif", Font.BOLD, 28));
    }

    private void charger() {
        actualiser.setEnabled(false);
        etat.setForeground(TEXTE_SECONDAIRE);
        etat.setText("Chargement...");
        new SwingWorker<TableauDeBordAdmin, Void>() {
            @Override protected TableauDeBordAdmin doInBackground() { return tableauService.chargerAdmin(); }

            @Override protected void done() {
                actualiser.setEnabled(true);
                try {
                    afficher(get());
                    etat.setText(" ");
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

    private void afficher(TableauDeBordAdmin donnees) {
        boutiques.setText(Long.toString(donnees.boutiquesAValider()));
        commissionsTotal.setText("Total : " + FormateurMontant.formater(donnees.commissionsPercuesTotal()));
        commissionsMois.setText("Ce mois : " + FormateurMontant.formater(donnees.commissionsPercuesMois()));
    }

    private void afficherErreur(String message) {
        etat.setForeground(new Color(180, 40, 40));
        etat.setText(message);
    }
}
