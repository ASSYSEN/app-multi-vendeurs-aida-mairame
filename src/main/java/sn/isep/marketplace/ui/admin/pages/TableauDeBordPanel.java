package sn.isep.marketplace.ui.admin.pages;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;

/** Page de synthèse des indicateurs généraux de la marketplace. */
public class TableauDeBordPanel extends AdminPagePanel {
    public TableauDeBordPanel() {
        super("Tableau de bord", "Vue générale de l’activité de la marketplace.");

        JPanel contenu = new JPanel(new BorderLayout(0, 20));
        contenu.setOpaque(false);

        JPanel statistiques = new JPanel(new GridLayout(2, 2, 16, 16));
        statistiques.setOpaque(false);
        statistiques.add(creerCarteStatistique("Utilisateurs", "—"));
        statistiques.add(creerCarteStatistique("Boutiques", "—"));
        statistiques.add(creerCarteStatistique("Commandes", "—"));
        statistiques.add(creerCarteStatistique("Commissions", "—"));

        JLabel note = new JLabel("Les statistiques s’afficheront lorsque les services de données seront raccordés.");
        note.setForeground(TEXTE_SECONDAIRE);
        note.setFont(new Font("SansSerif", Font.PLAIN, 14));

        contenu.add(statistiques, BorderLayout.CENTER);
        contenu.add(note, BorderLayout.SOUTH);
        definirContenu(contenu);
    }

    private JPanel creerCarteStatistique(String titre, String valeur) {
        JPanel carte = new JPanel(new BorderLayout(0, 12));
        carte.setBackground(Color.WHITE);
        carte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 233, 229)),
                BorderFactory.createEmptyBorder(20, 20, 20, 20)));
        JLabel titreLabel = new JLabel(titre);
        titreLabel.setForeground(TEXTE_SECONDAIRE);
        titreLabel.setFont(new Font("SansSerif", Font.PLAIN, 15));
        JLabel valeurLabel = new JLabel(valeur);
        valeurLabel.setForeground(new Color(35, 132, 96));
        valeurLabel.setFont(new Font("SansSerif", Font.BOLD, 30));
        carte.add(titreLabel, BorderLayout.NORTH);
        carte.add(valeurLabel, BorderLayout.CENTER);
        return carte;
    }
}
