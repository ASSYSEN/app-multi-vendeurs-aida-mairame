package sn.isep.marketplace.ui.client.pages;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;

public class PanierPanel extends JPanel {
    public PanierPanel() {
        super(new BorderLayout(0, 12));
        setBackground(new Color(246, 248, 247));
        setBorder(BorderFactory.createEmptyBorder(36, 34, 30, 34));

        JLabel titre = new JLabel("Mon panier");
        titre.setForeground(new Color(38, 49, 45));
        titre.setFont(new Font("SansSerif", Font.BOLD, 25));
        JLabel etat = new JLabel("Votre panier est actuellement vide.");
        etat.setForeground(new Color(100, 113, 107));
        etat.setFont(new Font("SansSerif", Font.PLAIN, 15));

        add(titre, BorderLayout.NORTH);
        add(etat, BorderLayout.CENTER);
    }
}
