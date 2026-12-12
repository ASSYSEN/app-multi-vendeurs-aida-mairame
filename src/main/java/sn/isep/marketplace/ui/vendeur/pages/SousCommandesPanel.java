package sn.isep.marketplace.ui.vendeur.pages;

import javax.swing.JButton;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

public class SousCommandesPanel extends VendeurPagePanel {
    public SousCommandesPanel() {
        super("Sous-commandes", "Préparez les commandes de votre boutique et suivez leur expédition.");

        JPanel contenu = new JPanel(new BorderLayout(0, 12));
        contenu.setOpaque(false);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(boutonEnAttente("Préparer la sous-commande"));
        actions.add(boutonEnAttente("Créer une expédition"));
        actions.add(boutonEnAttente("Suivre le colis"));

        contenu.add(actions, BorderLayout.NORTH);
        contenu.add(creerTableauVide("N° sous-commande", "Date", "Client", "Montant", "Statut", "Expédition"), BorderLayout.CENTER);
        contenu.add(creerEtat("Le traitement et le suivi seront disponibles lorsque les services de commande et de livraison seront raccordés."), BorderLayout.SOUTH);
        definirContenu(contenu);
    }

    private static JButton boutonEnAttente(String texte) {
        JButton bouton = new JButton(texte);
        bouton.setEnabled(false);
        bouton.setToolTipText("Cette action sera disponible après raccordement du service concerné.");
        return bouton;
    }
}
