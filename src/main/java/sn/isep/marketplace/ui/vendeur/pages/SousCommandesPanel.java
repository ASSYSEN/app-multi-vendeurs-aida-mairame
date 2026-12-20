package sn.isep.marketplace.ui.vendeur.pages;

import sn.isep.marketplace.modele.SousCommandeVendeur;
import sn.isep.marketplace.service.CommandeService;
import sn.isep.marketplace.util.FormateurMontant;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ExecutionException;

public class SousCommandesPanel extends VendeurPagePanel {
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final CommandeService commandeService;
    private final DefaultTableModel modele = new DefaultTableModel(
            new String[]{"N° sous-commande", "N° commande", "Date", "Client", "Articles", "Livraison", "Montant", "Statut"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable tableau = new JTable(modele);
    private final JButton actualiser = new JButton("Actualiser");
    private final JLabel etat = new JLabel(" ");

    public SousCommandesPanel(CommandeService commandeService) {
        super("Sous-commandes", "Consultez les commandes destinées à votre boutique.");
        this.commandeService = commandeService;

        JPanel contenu = new JPanel(new BorderLayout(0, 12));
        contenu.setOpaque(false);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actualiser.addActionListener(e -> recharger());
        actions.add(actualiser);
        tableau.setRowHeight(28);
        tableau.setFillsViewportHeight(true);
        tableau.setAutoCreateRowSorter(true);
        tableau.getTableHeader().setReorderingAllowed(false);
        etat.setForeground(new java.awt.Color(100, 113, 107));
        contenu.add(actions, BorderLayout.NORTH);
        contenu.add(new JScrollPane(tableau), BorderLayout.CENTER);
        contenu.add(etat, BorderLayout.SOUTH);
        definirContenu(contenu);
    }

    public void recharger() {
        actualiser.setEnabled(false);
        etat.setText("Chargement des sous-commandes…");
        new SwingWorker<List<SousCommandeVendeur>, Void>() {
            @Override protected List<SousCommandeVendeur> doInBackground() {
                return commandeService.listerMesSousCommandes(0, 50);
            }

            @Override protected void done() {
                actualiser.setEnabled(true);
                try {
                    List<SousCommandeVendeur> sousCommandes = get();
                    modele.setRowCount(0);
                    for (SousCommandeVendeur sousCommande : sousCommandes) {
                        String destination = sousCommande.destinataire() + " — "
                                + sousCommande.ville() + ", " + sousCommande.quartier();
                        modele.addRow(new Object[]{sousCommande.id(), sousCommande.idCommande(),
                                sousCommande.dateCreation().format(FORMAT_DATE), sousCommande.nomClient(),
                                sousCommande.articles(), destination,
                                FormateurMontant.formater(sousCommande.montant()),
                                sousCommande.statut().name()});
                    }
                    etat.setText(sousCommandes.isEmpty()
                            ? "Aucune sous-commande pour votre boutique."
                            : sousCommandes.size() + " sous-commande(s).");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    afficherErreur("Le chargement des sous-commandes a été interrompu.");
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    afficherErreur(cause != null && cause.getMessage() != null
                            ? cause.getMessage() : "Impossible de récupérer les sous-commandes.");
                }
            }
        }.execute();
    }

    private void afficherErreur(String message) {
        etat.setText(message);
    }
}
