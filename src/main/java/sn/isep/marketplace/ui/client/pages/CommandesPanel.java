package sn.isep.marketplace.ui.client.pages;

import sn.isep.marketplace.modele.Commande;
import sn.isep.marketplace.modele.MethodePaiement;
import sn.isep.marketplace.modele.Paiement;
import sn.isep.marketplace.modele.StatutCommande;
import sn.isep.marketplace.modele.StatutPaiement;
import sn.isep.marketplace.service.CommandeService;
import sn.isep.marketplace.service.PaiementService;
import sn.isep.marketplace.util.FormateurMontant;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ExecutionException;

public class CommandesPanel extends JPanel {
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final CommandeService commandeService;
    private final PaiementService paiementService;
    private final DefaultTableModel modele = new DefaultTableModel(
            new String[]{"ID", "Date", "Échéance", "Statut", "Montant"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable tableau = new JTable(modele);
    private final JButton payer = new JButton("Payer");
    private final JButton actualiser = new JButton("Actualiser");
    private final JLabel etat = new JLabel(" ");

    public CommandesPanel(CommandeService commandeService, PaiementService paiementService) {
        super(new BorderLayout(0, 12));
        this.commandeService = commandeService;
        this.paiementService = paiementService;
        setBackground(new Color(246, 248, 247));
        setBorder(BorderFactory.createEmptyBorder(30, 32, 30, 32));

        JLabel titre = new JLabel("Mes commandes");
        titre.setForeground(new Color(38, 49, 45));
        titre.setFont(new Font("SansSerif", Font.BOLD, 25));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actualiser.addActionListener(e -> recharger());
        payer.setForeground(Color.WHITE);
        payer.setBackground(new Color(35, 132, 96));
        payer.setEnabled(false);
        payer.addActionListener(e -> confirmerPaiement());
        actions.add(actualiser);
        actions.add(payer);
        JPanel entete = new JPanel(new BorderLayout());
        entete.setOpaque(false);
        entete.add(titre, BorderLayout.WEST);
        entete.add(actions, BorderLayout.EAST);

        tableau.setRowHeight(28);
        tableau.setFillsViewportHeight(true);
        tableau.setAutoCreateRowSorter(true);
        tableau.getTableHeader().setReorderingAllowed(false);
        tableau.removeColumn(tableau.getColumnModel().getColumn(0));
        tableau.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) actualiserEtatPaiement(); });
        etat.setForeground(new Color(100, 113, 107));
        add(entete, BorderLayout.NORTH);
        add(new JScrollPane(tableau), BorderLayout.CENTER);
        add(etat, BorderLayout.SOUTH);
        new Timer(1000, e -> actualiserEtatPaiement()).start();
        recharger();
    }

    private void recharger() {
        actualiser.setEnabled(false);
        payer.setEnabled(false);
        etat.setText("Chargement des commandes…");
        new SwingWorker<List<Commande>, Void>() {
            @Override protected List<Commande> doInBackground() { return commandeService.listerMesCommandes(0, 50); }
            @Override protected void done() {
                actualiser.setEnabled(true);
                try {
                    List<Commande> commandes = get();
                    modele.setRowCount(0);
                    for (Commande commande : commandes) {
                        modele.addRow(new Object[]{commande, formaterDate(commande.getDateCreation()),
                                formaterDate(commande.getDateExpiration()), commande.getStatut(),
                                FormateurMontant.formater(commande.getMontantTotal())});
                    }
                    etat.setText(commandes.isEmpty() ? "Vous n'avez pas encore passé de commande."
                            : commandes.size() + " commande(s).");
                    actualiserEtatPaiement();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    afficherErreur("Le chargement des commandes a été interrompu.");
                } catch (ExecutionException e) { afficherErreur(messageErreur(e)); }
            }
        }.execute();
    }

    private void actualiserEtatPaiement() {
        Commande commande = commandeSelectionnee();
        payer.setEnabled(commande != null && paiementService != null
                && commande.getStatut() == StatutCommande.EN_ATTENTE
                && commande.getDateExpiration().isAfter(LocalDateTime.now()));
    }

    private Commande commandeSelectionnee() {
        int ligne = tableau.getSelectedRow();
        if (ligne < 0) return null;
        int ligneModele = tableau.convertRowIndexToModel(ligne);
        return (Commande) modele.getValueAt(ligneModele, 0);
    }

    private void confirmerPaiement() {
        Commande commande = commandeSelectionnee();
        if (commande == null) return;
        JComboBox<MethodePaiement> methode = new JComboBox<>(MethodePaiement.values());
        JPanel contenu = new JPanel(new BorderLayout(0, 10));
        contenu.add(new JLabel("Confirmer le paiement de " + FormateurMontant.formater(commande.getMontantTotal()) + " ?"), BorderLayout.NORTH);
        contenu.add(methode, BorderLayout.CENTER);
        int choix = JOptionPane.showConfirmDialog(this, contenu, "Confirmer le paiement",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choix != JOptionPane.OK_OPTION) return;
        payer.setEnabled(false);
        actualiser.setEnabled(false);
        etat.setText("Paiement en cours…");
        new SwingWorker<Paiement, Void>() {
            @Override protected Paiement doInBackground() {
                return paiementService.payer(commande.getId(), (MethodePaiement) methode.getSelectedItem());
            }
            @Override protected void done() {
                actualiser.setEnabled(true);
                try {
                    Paiement resultat = get();
                    if (resultat.getStatut() == StatutPaiement.ACCEPTE) {
                        JOptionPane.showMessageDialog(CommandesPanel.this,
                                "Commande payée. Référence : " + resultat.getReferenceTransaction(),
                                "Paiement confirmé", JOptionPane.INFORMATION_MESSAGE);
                        recharger();
                    } else {
                        afficherErreur("Le paiement a été refusé. Vous pouvez réessayer.");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    afficherErreur("Le paiement a été interrompu.");
                } catch (ExecutionException e) { afficherErreur(messageErreur(e)); }
                actualiserEtatPaiement();
            }
        }.execute();
    }

    private static String formaterDate(LocalDateTime date) {
        return date == null ? "—" : date.format(FORMAT_DATE);
    }

    private static String messageErreur(ExecutionException e) {
        Throwable cause = e.getCause();
        return cause != null && cause.getMessage() != null && !cause.getMessage().isBlank()
                ? cause.getMessage() : "Une erreur est survenue. Réessayez.";
    }

    private void afficherErreur(String message) {
        etat.setText(message);
        JOptionPane.showMessageDialog(this, message, "Mes commandes", JOptionPane.ERROR_MESSAGE);
    }
}
