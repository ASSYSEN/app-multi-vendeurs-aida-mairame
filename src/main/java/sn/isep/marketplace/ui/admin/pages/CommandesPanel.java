package sn.isep.marketplace.ui.admin.pages;

import sn.isep.marketplace.modele.CommandeAdminResume;
import sn.isep.marketplace.service.AdministrationService;
import sn.isep.marketplace.util.FormateurMontant;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ExecutionException;

/** Vue d'ensemble des commandes de tous les clients. */
public class CommandesPanel extends AdminPagePanel {
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final AdministrationService administrationService;
    private final DefaultTableModel modele = new DefaultTableModel(
            new String[]{"N° commande", "Client", "Date", "Statut", "Montant"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JLabel etat = new JLabel(" ");
    private final JButton actualiser = new JButton("Actualiser");

    public CommandesPanel(AdministrationService administrationService) {
        super("Commandes", "Vue globale des commandes et de leur état d'avancement.");
        this.administrationService = administrationService;
        JPanel contenu = new JPanel(new BorderLayout(0, 10));
        contenu.setOpaque(false);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actualiser.addActionListener(e -> charger());
        actions.add(actualiser);

        JTable tableau = new JTable(modele);
        tableau.setRowHeight(28);
        tableau.setFillsViewportHeight(true);
        tableau.setAutoCreateRowSorter(true);
        tableau.getTableHeader().setReorderingAllowed(false);
        etat.setForeground(TEXTE_SECONDAIRE);
        contenu.add(actions, BorderLayout.NORTH);
        contenu.add(new JScrollPane(tableau), BorderLayout.CENTER);
        contenu.add(etat, BorderLayout.SOUTH);
        definirContenu(contenu);
        charger();
    }

    private void charger() {
        actualiser.setEnabled(false);
        etat.setForeground(TEXTE_SECONDAIRE);
        etat.setText("Chargement...");
        new SwingWorker<List<CommandeAdminResume>, Void>() {
            @Override protected List<CommandeAdminResume> doInBackground() {
                return administrationService.listerCommandes();
            }

            @Override protected void done() {
                actualiser.setEnabled(true);
                try {
                    List<CommandeAdminResume> commandes = get();
                    modele.setRowCount(0);
                    for (CommandeAdminResume commande : commandes) {
                        modele.addRow(new Object[]{commande.idCommande(), commande.nomClient(),
                                formaterDate(commande.dateCreation()), commande.statut(),
                                FormateurMontant.formater(commande.montantTotal())});
                    }
                    etat.setText(commandes.isEmpty() ? "Aucune commande à afficher."
                            : commandes.size() + " commande(s) récentes affichée(s). ");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    afficherErreur("Le chargement des commandes a été interrompu.");
                } catch (ExecutionException e) {
                    afficherErreur(messageErreur(e));
                }
            }
        }.execute();
    }

    private static String formaterDate(LocalDateTime date) {
        return date == null ? "—" : date.format(FORMAT_DATE);
    }

    private void afficherErreur(String message) {
        etat.setForeground(new Color(180, 40, 40));
        etat.setText(message);
    }

    private static String messageErreur(ExecutionException e) {
        Throwable cause = e.getCause();
        return cause != null && cause.getMessage() != null && !cause.getMessage().isBlank()
                ? cause.getMessage() : "Impossible de charger les commandes.";
    }
}
