package sn.isep.marketplace.ui.admin.pages;

import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Font;

/** Consultation et préparation de la validation des boutiques. */
public class BoutiquesPanel extends AdminPagePanel {
    public BoutiquesPanel() {
        super("Boutiques", "Consultez les boutiques et traitez leurs demandes de validation.");
        JPanel contenu = new JPanel(new BorderLayout(0, 10));
        contenu.setOpaque(false);
        JLabel etat = new JLabel("Les boutiques et leurs demandes apparaîtront ici lorsque le service boutique sera disponible.");
        etat.setForeground(TEXTE_SECONDAIRE);
        etat.setFont(new Font("SansSerif", Font.PLAIN, 13));
        contenu.add(etat, BorderLayout.NORTH);
        contenu.add(creerTableauVide(new String[]{"Boutique", "Vendeur", "Date de demande", "Statut", "Action"}), BorderLayout.CENTER);
        definirContenu(contenu);
    }
}
