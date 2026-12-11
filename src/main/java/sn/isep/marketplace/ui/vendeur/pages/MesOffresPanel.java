package sn.isep.marketplace.ui.vendeur.pages;

import javax.swing.JButton;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

public class MesOffresPanel extends VendeurPagePanel {
    public MesOffresPanel() {
        super("Mes offres", "Publiez et gérez les offres de votre boutique.");

        JPanel contenu = new JPanel(new BorderLayout(0, 12));
        contenu.setOpaque(false);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(boutonEnAttente("Publier une offre"));
        actions.add(boutonEnAttente("Modifier le prix"));
        actions.add(boutonEnAttente("Activer"));
        actions.add(boutonEnAttente("Désactiver"));
        contenu.add(actions, BorderLayout.NORTH);
        contenu.add(creerTableauVide("Produit", "Prix", "État", "Stock disponible", "Seuil d’alerte", "Statut"), BorderLayout.CENTER);
        contenu.add(creerEtat("Les actions seront activées lorsque le service des offres sera disponible."), BorderLayout.SOUTH);
        definirContenu(contenu);
    }

    private static JButton boutonEnAttente(String texte) {
        JButton bouton = new JButton(texte);
        bouton.setEnabled(false);
        bouton.setToolTipText("Cette action sera disponible après raccordement du service vendeur.");
        return bouton;
    }
}
