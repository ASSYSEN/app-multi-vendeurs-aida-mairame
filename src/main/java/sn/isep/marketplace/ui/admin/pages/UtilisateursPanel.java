package sn.isep.marketplace.ui.admin.pages;

import sn.isep.marketplace.modele.UtilisateurResume;
import sn.isep.marketplace.service.UtilisateurService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Font;
import java.util.List;
import java.util.concurrent.ExecutionException;

/** Liste les comptes depuis le service utilisateur, sans charger les secrets de connexion. */
public class UtilisateursPanel extends AdminPagePanel {
    private final UtilisateurService service;
    private final DefaultTableModel modele = new DefaultTableModel(
            new String[]{"ID", "Nom", "E-mail", "Téléphone", "Rôle"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JLabel etat = new JLabel(" ");
    private final JButton actualiser = new JButton("Actualiser");

    public UtilisateursPanel(UtilisateurService service) {
        super("Utilisateurs", "Consultation et gestion des comptes clients, vendeurs et administrateurs.");
        this.service = service;

        JTable tableau = new JTable(modele);
        tableau.setRowHeight(28);
        tableau.setFillsViewportHeight(true);
        tableau.setAutoCreateRowSorter(true);
        tableau.getTableHeader().setReorderingAllowed(false);

        JPanel barreActions = new JPanel(new BorderLayout());
        barreActions.setOpaque(false);
        etat.setForeground(TEXTE_SECONDAIRE);
        etat.setFont(new Font("SansSerif", Font.PLAIN, 13));
        actualiser.addActionListener(e -> chargerUtilisateurs());
        barreActions.add(etat, BorderLayout.CENTER);
        barreActions.add(actualiser, BorderLayout.EAST);

        JPanel contenu = new JPanel(new BorderLayout(0, 12));
        contenu.setOpaque(false);
        contenu.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        contenu.add(barreActions, BorderLayout.NORTH);
        contenu.add(new JScrollPane(tableau), BorderLayout.CENTER);
        definirContenu(contenu);

        chargerUtilisateurs();
    }

    private void chargerUtilisateurs() {
        actualiser.setEnabled(false);
        etat.setText("Chargement des comptes…");

        new SwingWorker<List<UtilisateurResume>, Void>() {
            @Override
            protected List<UtilisateurResume> doInBackground() {
                return service.listerUtilisateurs();
            }

            @Override
            protected void done() {
                actualiser.setEnabled(true);
                try {
                    afficherUtilisateurs(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    etat.setText("Le chargement a été interrompu.");
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    etat.setText(cause != null && cause.getMessage() != null
                            ? cause.getMessage()
                            : "Impossible de récupérer les comptes.");
                }
            }
        }.execute();
    }

    private void afficherUtilisateurs(List<UtilisateurResume> utilisateurs) {
        modele.setRowCount(0);
        for (UtilisateurResume utilisateur : utilisateurs) {
            modele.addRow(new Object[]{
                    utilisateur.getId(),
                    utilisateur.getNom(),
                    utilisateur.getEmail(),
                    utilisateur.getTelephone(),
                    utilisateur.getRole()
            });
        }
        etat.setText(utilisateurs.isEmpty()
                ? "Aucun compte utilisateur trouvé."
                : utilisateurs.size() + " compte(s) utilisateur(s).");
    }
}
