package sn.isep.marketplace.ui.admin.pages;

import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Font;

/** Gestion des catégories du catalogue. */
public class CategoriesPanel extends AdminPagePanel {
    public CategoriesPanel() {
        super("Catégories", "Consultez et gérez les catégories du catalogue.");
        JPanel contenu = new JPanel(new BorderLayout(0, 10));
        contenu.setOpaque(false);
        JLabel etat = new JLabel("La gestion des catégories sera disponible après raccordement de son service.");
        etat.setForeground(TEXTE_SECONDAIRE);
        etat.setFont(new Font("SansSerif", Font.PLAIN, 13));
        contenu.add(etat, BorderLayout.NORTH);
        contenu.add(creerTableauVide(new String[]{"Nom", "Description", "Commission", "Catégorie parente"}), BorderLayout.CENTER);
        definirContenu(contenu);
    }
}
