package sn.isep.marketplace.ui.admin.pages;

import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Font;

/** Suivi des paiements et des commissions de la marketplace. */
public class PaiementsPanel extends AdminPagePanel {
    public PaiementsPanel() {
        super("Paiements", "Consultez les paiements reçus et les commissions de la marketplace.");
        JPanel contenu = new JPanel(new BorderLayout(0, 10));
        contenu.setOpaque(false);
        JLabel etat = new JLabel("Les paiements et commissions apparaîtront ici lorsque le service correspondant sera raccordé.");
        etat.setForeground(TEXTE_SECONDAIRE);
        etat.setFont(new Font("SansSerif", Font.PLAIN, 13));
        contenu.add(etat, BorderLayout.NORTH);
        contenu.add(creerTableauVide(new String[]{"N° commande", "Méthode", "Montant", "Commission", "Statut"}), BorderLayout.CENTER);
        definirContenu(contenu);
    }
}
