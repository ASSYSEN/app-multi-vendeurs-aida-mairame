package sn.isep.marketplace.ui.client.pages;

import sn.isep.marketplace.modele.Commande;
import sn.isep.marketplace.service.CommandeService;
import sn.isep.marketplace.util.FormateurMontant;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.math.BigDecimal;
import java.util.List;

public class CommandesPanel extends JPanel {
    private final CommandeService commandeService;
    private final DefaultTableModel modele = new DefaultTableModel(
            new String[]{"ID", "Date", "Expiration", "Statut", "Montant"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tableau = new JTable(modele);
    private final JLabel etat = new JLabel(" ");

    public CommandesPanel(CommandeService commandeService) {
        super(new BorderLayout(0, 12));
        this.commandeService = commandeService;
        setBackground(new Color(246, 248, 247));
        setBorder(BorderFactory.createEmptyBorder(30, 32, 30, 32));

        JLabel titre = new JLabel("Mes commandes");
        titre.setForeground(new Color(38, 49, 45));
        titre.setFont(new Font("SansSerif", Font.BOLD, 25));
        JButton actualiser = new JButton("Actualiser");
        actualiser.addActionListener(e -> recharger());
        JPanel entete = new JPanel(new BorderLayout());
        entete.setOpaque(false);
        entete.add(titre, BorderLayout.WEST);
        entete.add(actualiser, BorderLayout.EAST);

        tableau.setRowHeight(28);
        tableau.setFillsViewportHeight(true);
        tableau.setAutoCreateRowSorter(true);
        tableau.getTableHeader().setReorderingAllowed(false);
        tableau.removeColumn(tableau.getColumnModel().getColumn(0));
        tableau.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object valeur) {
                if (valeur instanceof BigDecimal montant) {
                    setText(FormateurMontant.formater(montant));
                } else {
                    super.setValue(valeur);
                }
            }
        });
        etat.setForeground(new Color(100, 113, 107));

        add(entete, BorderLayout.NORTH);
        add(new JScrollPane(tableau), BorderLayout.CENTER);
        add(etat, BorderLayout.SOUTH);
        recharger();
    }

    private void recharger() {
        modele.setRowCount(0);
        try {
            List<Commande> commandes = commandeService.listerMesCommandes(0, 50);
            for (Commande commande : commandes) {
                modele.addRow(new Object[]{commande.getId(), commande.getDateCreation(),
                        commande.getDateExpiration(), commande.getStatut(), commande.getMontantTotal()});
            }
            etat.setText(commandes.isEmpty()
                    ? "Vous n'avez pas encore passé de commande."
                    : commandes.size() + " commande(s).");
        } catch (RuntimeException e) {
            etat.setText(e.getMessage() == null || e.getMessage().isBlank()
                    ? "Impossible de récupérer vos commandes."
                    : e.getMessage());
        }
    }
}
