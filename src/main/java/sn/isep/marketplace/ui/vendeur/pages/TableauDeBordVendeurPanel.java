package sn.isep.marketplace.ui.vendeur.pages;

import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.GridLayout;

public class TableauDeBordVendeurPanel extends VendeurPagePanel {
    public TableauDeBordVendeurPanel() {
        super("Tableau de bord", "Un aperçu de l’activité de votre boutique.");

        JPanel contenu = new JPanel(new BorderLayout(0, 18));
        contenu.setOpaque(false);
        JPanel indicateurs = new JPanel(new GridLayout(1, 3, 16, 16));
        indicateurs.setOpaque(false);
        indicateurs.add(creerCarte("Sous-commandes à traiter", "—"));
        indicateurs.add(creerCarte("Offres sous le seuil d’alerte", "—"));
        indicateurs.add(creerCarte("Chiffre d’affaires du mois", "—"));
        JLabel note = creerEtat("Les indicateurs seront calculés lorsque les services vendeur seront raccordés.");
        contenu.add(indicateurs, BorderLayout.NORTH);
        contenu.add(note, BorderLayout.CENTER);
        definirContenu(contenu);
    }
}
