package sn.isep.marketplace.ui.admin.pages;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;

/** Base visuelle commune aux pages d'administration. */
public abstract class AdminPagePanel extends JPanel {
    protected static final Color FOND = new Color(246, 248, 247);
    protected static final Color TEXTE = new Color(38, 49, 45);
    protected static final Color TEXTE_SECONDAIRE = new Color(100, 113, 107);

    protected AdminPagePanel(String titre, String description) {
        super(new BorderLayout(0, 20));
        setBackground(FOND);
        setBorder(BorderFactory.createEmptyBorder(30, 32, 30, 32));

        JPanel entete = new JPanel(new BorderLayout(0, 8));
        entete.setOpaque(false);
        JLabel titreLabel = new JLabel(titre);
        titreLabel.setForeground(TEXTE);
        titreLabel.setFont(new Font("SansSerif", Font.BOLD, 25));
        JLabel descriptionLabel = new JLabel(description);
        descriptionLabel.setForeground(TEXTE_SECONDAIRE);
        descriptionLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        entete.add(titreLabel, BorderLayout.NORTH);
        entete.add(descriptionLabel, BorderLayout.CENTER);
        add(entete, BorderLayout.NORTH);
    }

    protected final void definirContenu(java.awt.Component contenu) {
        add(contenu, BorderLayout.CENTER);
    }

    protected final JScrollPane creerTableauVide(String[] colonnes) {
        DefaultTableModel modele = new DefaultTableModel(colonnes, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tableau = new JTable(modele);
        tableau.setRowHeight(28);
        tableau.setFillsViewportHeight(true);
        tableau.getTableHeader().setReorderingAllowed(false);
        return new JScrollPane(tableau);
    }

    protected final JPanel creerEtatVide(String texte) {
        JPanel panneau = new JPanel(new BorderLayout());
        panneau.setBackground(Color.WHITE);
        panneau.setBorder(BorderFactory.createLineBorder(new Color(226, 233, 229)));
        JLabel message = new JLabel(texte, JLabel.CENTER);
        message.setForeground(TEXTE_SECONDAIRE);
        message.setFont(new Font("SansSerif", Font.PLAIN, 14));
        panneau.add(message, BorderLayout.CENTER);
        return panneau;
    }
}
