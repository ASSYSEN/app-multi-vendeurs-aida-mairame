package sn.isep.marketplace.ui.vendeur.pages;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;

public class StocksPanel extends VendeurPagePanel {
    public StocksPanel() {
        super("Stocks", "Ajustez les quantités et consultez les mouvements de stock.");

        JPanel contenu = new JPanel(new BorderLayout(0, 12));
        contenu.setOpaque(false);
        JPanel barreActions = new JPanel(new BorderLayout());
        barreActions.setOpaque(false);
        JButton ajuster = new JButton("Ajuster le stock");
        ajuster.setEnabled(false);
        ajuster.setToolTipText("L’ajustement sera disponible après raccordement du service de stock.");
        barreActions.add(ajuster, BorderLayout.EAST);

        JTabbedPane onglets = new JTabbedPane();
        onglets.addTab("Niveaux de stock", creerTableauVide("Produit", "Stock physique", "Stock réservé", "Disponible", "Seuil d’alerte"));
        onglets.addTab("Historique des mouvements", creerTableauVide("Date", "Offre", "Type", "Quantité", "Commentaire"));

        contenu.add(barreActions, BorderLayout.NORTH);
        contenu.add(onglets, BorderLayout.CENTER);
        contenu.add(creerEtat("Les niveaux et mouvements seront affichés après raccordement du service de stock."), BorderLayout.SOUTH);
        definirContenu(contenu);
    }
}
