package sn.isep.marketplace.ui.admin.pages;

import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.BoutiqueServiceTemporaire;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

/** Liste et validation provisoire des demandes d'ouverture de boutique. */
public class BoutiquesPanel extends AdminPagePanel {
    private final BoutiqueServiceTemporaire boutiqueService;
    private final Utilisateur administrateur;
    private final DefaultTableModel modele = new DefaultTableModel(
            new String[]{"ID", "Boutique", "ID propriétaire", "Statut", "Coordonnées de reversement"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tableau = new JTable(modele);
    private final JLabel etat = new JLabel("Chargement des demandes…");

    public BoutiquesPanel(BoutiqueServiceTemporaire boutiqueService, Utilisateur administrateur) {
        super("Boutiques", "Consultez les demandes et validez les boutiques des vendeurs.");
        this.boutiqueService = boutiqueService;
        this.administrateur = administrateur;

        JPanel contenu = new JPanel(new BorderLayout(0, 10));
        contenu.setOpaque(false);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        JButton valider = new JButton("Valider la demande sélectionnée");
        JButton actualiser = new JButton("Actualiser");
        valider.addActionListener(e -> validerDemandeSelectionnee());
        actualiser.addActionListener(e -> rechargerDemandes());
        actions.add(valider);
        actions.add(actualiser);

        tableau.setRowHeight(28);
        tableau.setFillsViewportHeight(true);
        tableau.setAutoCreateRowSorter(true);
        tableau.getTableHeader().setReorderingAllowed(false);
        tableau.removeColumn(tableau.getColumnModel().getColumn(0));

        etat.setForeground(TEXTE_SECONDAIRE);
        contenu.add(actions, BorderLayout.NORTH);
        contenu.add(new JScrollPane(tableau), BorderLayout.CENTER);
        contenu.add(etat, BorderLayout.SOUTH);
        definirContenu(contenu);
        rechargerDemandes();
    }

    private void rechargerDemandes() {
        try {
            List<Boutique> demandes = boutiqueService.listerDemandesEnAttente(administrateur, 0, 100);
            modele.setRowCount(0);
            for (Boutique boutique : demandes) {
                modele.addRow(new Object[]{boutique.getId(), boutique.getNom(),
                        boutique.getProprietaireId(), boutique.getStatut(),
                        boutique.getCoordonneesReversement()});
            }
            etat.setText(demandes.isEmpty()
                    ? "Aucune demande en attente."
                    : demandes.size() + " demande(s) en attente.");
        } catch (RuntimeException e) {
            modele.setRowCount(0);
            etat.setText(messageErreur(e));
        }
    }

    private void validerDemandeSelectionnee() {
        int ligneVue = tableau.getSelectedRow();
        if (ligneVue < 0) {
            afficherErreur("Sélectionnez d'abord une demande.");
            return;
        }
        int ligneModele = tableau.convertRowIndexToModel(ligneVue);
        Long idBoutique = (Long) modele.getValueAt(ligneModele, 0);
        String nomBoutique = String.valueOf(modele.getValueAt(ligneModele, 1));
        int confirmation = JOptionPane.showConfirmDialog(this,
                "Valider la boutique « " + nomBoutique + " » ? Son propriétaire deviendra vendeur.",
                "Confirmer la validation", JOptionPane.YES_NO_OPTION);
        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            boutiqueService.valider(administrateur, idBoutique);
            etat.setText("Boutique validée. Le propriétaire a maintenant le rôle vendeur.");
            rechargerDemandes();
        } catch (RuntimeException e) {
            afficherErreur(messageErreur(e));
        }
    }

    private void afficherErreur(String message) {
        JOptionPane.showMessageDialog(this, message,
                "Validation d'une boutique", JOptionPane.ERROR_MESSAGE);
    }

    private static String messageErreur(RuntimeException e) {
        return e.getMessage() == null || e.getMessage().isBlank()
                ? "Une erreur est survenue pendant le traitement des boutiques."
                : e.getMessage();
    }
}
