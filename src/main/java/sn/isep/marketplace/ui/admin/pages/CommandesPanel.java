package sn.isep.marketplace.ui.admin.pages;

import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Font;

/** Vue d'ensemble des commandes de tous les clients et vendeurs. */
public class CommandesPanel extends AdminPagePanel {
    public CommandesPanel() {
        super("Commandes", "Vue globale des commandes et de leur état d’avancement.");
        JPanel contenu = new JPanel(new BorderLayout(0, 10));
        contenu.setOpaque(false);
        JLabel etat = new JLabel("Les commandes apparaîtront ici lorsque le service de commandes sera raccordé.");
        etat.setForeground(TEXTE_SECONDAIRE);
        etat.setFont(new Font("SansSerif", Font.PLAIN, 13));
        contenu.add(etat, BorderLayout.NORTH);
        contenu.add(creerTableauVide(new String[]{"N° commande", "Client", "Date", "Statut", "Montant"}), BorderLayout.CENTER);
        definirContenu(contenu);
    }
}
