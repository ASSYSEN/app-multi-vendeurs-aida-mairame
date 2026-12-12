package sn.isep.marketplace.ui.vendeur.pages;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;

public class RelevePanel extends VendeurPagePanel {
    public RelevePanel() {
        super("Relevé", "Consultez le chiffre d’affaires et les reversements sur une période.");

        JPanel contenu = new JPanel(new BorderLayout(0, 18));
        contenu.setOpaque(false);

        JPanel choixPeriode = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        choixPeriode.setOpaque(false);
        choixPeriode.add(new JLabel("Période :"));
        JComboBox<String> periode = new JComboBox<>(new String[]{"Ce mois", "Mois précédent", "Cette année", "Toute la période"});
        choixPeriode.add(periode);
        JButton imprimer = new JButton("Imprimer le relevé");
        imprimer.setEnabled(false);
        imprimer.setToolTipText("L’impression sera disponible lorsque le service de relevé sera raccordé.");
        choixPeriode.add(imprimer);

        JPanel montants = new JPanel(new GridLayout(1, 3, 16, 16));
        montants.setOpaque(false);
        montants.add(creerCarte("Chiffre d’affaires brut", "—"));
        montants.add(creerCarte("Commissions", "—"));
        montants.add(creerCarte("Net à reverser", "—"));

        JPanel centre = new JPanel(new BorderLayout(0, 18));
        centre.setOpaque(false);
        centre.add(montants, BorderLayout.NORTH);
        centre.add(creerEtat("Sélectionnez une période pour consulter le relevé lorsque les données seront disponibles."), BorderLayout.CENTER);

        contenu.add(choixPeriode, BorderLayout.NORTH);
        contenu.add(centre, BorderLayout.CENTER);
        definirContenu(contenu);
    }
}
