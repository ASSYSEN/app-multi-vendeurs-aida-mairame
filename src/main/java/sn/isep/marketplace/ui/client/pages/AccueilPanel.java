package sn.isep.marketplace.ui.client.pages;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;

/** Page d'accueil du client, avec l'emplacement prévu pour le catalogue. */
public class AccueilPanel extends JPanel {
    private static final Color FOND = new Color(246, 248, 247);

    public AccueilPanel() {
        super(new BorderLayout(0, 22));
        setBackground(FOND);
        setBorder(BorderFactory.createEmptyBorder(30, 32, 30, 32));

        JLabel titre = new JLabel("Votre catalogue");
        titre.setForeground(new Color(38, 49, 45));
        titre.setFont(new Font("SansSerif", Font.BOLD, 25));

        JPanel espaceCatalogue = new JPanel(new GridLayout(1, 1));
        espaceCatalogue.setBackground(Color.WHITE);
        espaceCatalogue.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 233, 229)),
                BorderFactory.createEmptyBorder(24, 24, 24, 24)));
        JLabel messageCatalogue = new JLabel("Votre catalogue s’affichera ici.", SwingConstants.CENTER);
        messageCatalogue.setForeground(new Color(100, 113, 107));
        messageCatalogue.setFont(new Font("SansSerif", Font.PLAIN, 16));
        espaceCatalogue.add(messageCatalogue);

        add(titre, BorderLayout.NORTH);
        add(espaceCatalogue, BorderLayout.CENTER);
    }
}
