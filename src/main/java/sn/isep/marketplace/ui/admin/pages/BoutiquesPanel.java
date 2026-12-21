package sn.isep.marketplace.ui.admin.pages;

import sn.isep.marketplace.modele.BoutiqueAdminResume;
import sn.isep.marketplace.modele.StatutBoutique;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.AdministrationService;
import sn.isep.marketplace.service.BoutiqueServiceTemporaire;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.util.List;
import java.util.concurrent.ExecutionException;

/** Liste, filtre et validation des boutiques. */
public class BoutiquesPanel extends AdminPagePanel {
    private final BoutiqueServiceTemporaire boutiqueService;
    private final AdministrationService administrationService;
    private final Utilisateur administrateur;
    private final DefaultTableModel modele = new DefaultTableModel(
            new String[]{"ID", "Boutique", "Propriétaire", "Statut", "Coordonnées de reversement"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable tableau = new JTable(modele);
    private final JLabel etat = new JLabel(" ");
    private final JButton valider = new JButton("Valider la demande sélectionnée");
    private final JButton actualiser = new JButton("Actualiser");
    private final JComboBox<FiltreBoutique> filtre = new JComboBox<>(new FiltreBoutique[]{
            new FiltreBoutique("À valider", StatutBoutique.EN_ATTENTE),
            new FiltreBoutique("Validées", StatutBoutique.VALIDEE),
            new FiltreBoutique("Suspendues", StatutBoutique.SUSPENDUE),
            new FiltreBoutique("Toutes", null)
    });

    public BoutiquesPanel(BoutiqueServiceTemporaire boutiqueService,
                          AdministrationService administrationService, Utilisateur administrateur) {
        super("Boutiques", "Consultez les propriétaires, filtrez les statuts et validez les demandes.");
        this.boutiqueService = boutiqueService;
        this.administrationService = administrationService;
        this.administrateur = administrateur;

        JPanel contenu = new JPanel(new BorderLayout(0, 10));
        contenu.setOpaque(false);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(new JLabel("Afficher :"));
        actions.add(filtre);
        valider.setEnabled(false);
        valider.addActionListener(e -> validerSelectionnee());
        actualiser.addActionListener(e -> charger());
        actions.add(valider);
        actions.add(actualiser);

        tableau.setRowHeight(28);
        tableau.setFillsViewportHeight(true);
        tableau.setAutoCreateRowSorter(true);
        tableau.getTableHeader().setReorderingAllowed(false);
        tableau.removeColumn(tableau.getColumnModel().getColumn(0));
        tableau.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) actualiserEtatValidation();
        });
        filtre.addActionListener(e -> charger());
        etat.setForeground(TEXTE_SECONDAIRE);
        contenu.add(actions, BorderLayout.NORTH);
        contenu.add(new JScrollPane(tableau), BorderLayout.CENTER);
        contenu.add(etat, BorderLayout.SOUTH);
        definirContenu(contenu);
        charger();
    }

    private void charger() {
        actualiser.setEnabled(false);
        valider.setEnabled(false);
        etat.setForeground(TEXTE_SECONDAIRE);
        etat.setText("Chargement...");
        FiltreBoutique choix = (FiltreBoutique) filtre.getSelectedItem();
        StatutBoutique statut = choix == null ? null : choix.statut();
        new SwingWorker<List<BoutiqueAdminResume>, Void>() {
            @Override protected List<BoutiqueAdminResume> doInBackground() {
                return administrationService.listerBoutiques(statut);
            }

            @Override protected void done() {
                actualiser.setEnabled(true);
                try {
                    List<BoutiqueAdminResume> boutiques = get();
                    modele.setRowCount(0);
                    for (BoutiqueAdminResume boutique : boutiques) {
                        modele.addRow(new Object[]{boutique.idBoutique(), boutique.nomBoutique(),
                                boutique.nomProprietaire(), boutique.statut(), boutique.coordonneesReversement()});
                    }
                    etat.setText(boutiques.isEmpty() ? "Aucune boutique pour ce filtre."
                            : boutiques.size() + " boutique(s) affichée(s).");
                    actualiserEtatValidation();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    afficherErreur("Le chargement des boutiques a été interrompu.");
                } catch (ExecutionException e) {
                    afficherErreur(messageErreur(e));
                }
            }
        }.execute();
    }

    private void actualiserEtatValidation() {
        int ligneVue = tableau.getSelectedRow();
        if (ligneVue < 0) {
            valider.setEnabled(false);
            return;
        }
        int ligneModele = tableau.convertRowIndexToModel(ligneVue);
        valider.setEnabled(modele.getValueAt(ligneModele, 3) == StatutBoutique.EN_ATTENTE);
    }

    private void validerSelectionnee() {
        int ligneVue = tableau.getSelectedRow();
        if (ligneVue < 0) return;
        int ligneModele = tableau.convertRowIndexToModel(ligneVue);
        Long idBoutique = (Long) modele.getValueAt(ligneModele, 0);
        String nomBoutique = String.valueOf(modele.getValueAt(ligneModele, 1));
        int confirmation = JOptionPane.showConfirmDialog(this,
                "Valider la boutique « " + nomBoutique + " » ? Son propriétaire deviendra vendeur.",
                "Confirmer la validation", JOptionPane.YES_NO_OPTION);
        if (confirmation != JOptionPane.YES_OPTION) return;

        valider.setEnabled(false);
        actualiser.setEnabled(false);
        etat.setText("Validation en cours...");
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                boutiqueService.valider(administrateur, idBoutique);
                return null;
            }

            @Override protected void done() {
                actualiser.setEnabled(true);
                try {
                    get();
                    etat.setText("Boutique validée. Le propriétaire a maintenant le rôle vendeur.");
                    charger();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    afficherErreur("La validation a été interrompue.");
                } catch (ExecutionException e) {
                    afficherErreur(messageErreur(e));
                    actualiserEtatValidation();
                }
            }
        }.execute();
    }

    private void afficherErreur(String message) {
        etat.setForeground(new Color(180, 40, 40));
        etat.setText(message);
    }

    private static String messageErreur(ExecutionException e) {
        Throwable cause = e.getCause();
        return cause != null && cause.getMessage() != null && !cause.getMessage().isBlank()
                ? cause.getMessage() : "Une erreur est survenue pendant le traitement des boutiques.";
    }

    private record FiltreBoutique(String libelle, StatutBoutique statut) {
        @Override public String toString() { return libelle; }
    }
}
