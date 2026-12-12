package sn.isep.marketplace.ui.client.pages;

import sn.isep.marketplace.modele.Utilisateur;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/** Affiche les informations du compte et les emplacements des actions à venir. */
public class MonComptePanel extends JPanel {
    public MonComptePanel(Utilisateur utilisateur) {
        super(new BorderLayout(0, 20));
        setBackground(new Color(246, 248, 247));
        setBorder(BorderFactory.createEmptyBorder(30, 32, 30, 32));

        JLabel titre = new JLabel("Mon compte");
        titre.setForeground(new Color(38, 49, 45));
        titre.setFont(new Font("SansSerif", Font.BOLD, 25));

        JPanel formulaire = new JPanel(new GridBagLayout());
        formulaire.setBackground(Color.WHITE);
        formulaire.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        ajouterChamp(formulaire, 0, "Nom", utilisateur.getNom());
        ajouterChamp(formulaire, 1, "E-mail", utilisateur.getEmail());
        ajouterChamp(formulaire, 2, "Téléphone", utilisateur.getTelephone());

        JButton modifierInformations = new JButton("Modifier mes informations");
        modifierInformations.setEnabled(false);
        modifierInformations.setToolTipText("La modification du profil sera bientôt disponible.");
        JButton modifierMotDePasse = new JButton("Modifier mon mot de passe");
        modifierMotDePasse.addActionListener(e -> JOptionPane.showMessageDialog(
                this,
                "La modification du mot de passe sera bientôt disponible.",
                "Mon compte",
                JOptionPane.INFORMATION_MESSAGE));

        GridBagConstraints actions = new GridBagConstraints();
        actions.gridx = 1;
        actions.gridy = 3;
        actions.anchor = GridBagConstraints.LINE_START;
        actions.insets = new Insets(22, 8, 4, 8);
        formulaire.add(modifierInformations, actions);
        actions.gridy = 4;
        actions.insets = new Insets(8, 8, 4, 8);
        formulaire.add(modifierMotDePasse, actions);

        add(titre, BorderLayout.NORTH);
        add(formulaire, BorderLayout.CENTER);
    }

    private static void ajouterChamp(JPanel formulaire, int ligne, String nom, String valeur) {
        GridBagConstraints etiquette = new GridBagConstraints();
        etiquette.gridx = 0;
        etiquette.gridy = ligne;
        etiquette.anchor = GridBagConstraints.LINE_END;
        etiquette.insets = new Insets(8, 8, 8, 12);
        formulaire.add(new JLabel(nom + " :"), etiquette);

        JTextField champ = new JTextField(valeur == null ? "" : valeur, 28);
        champ.setEditable(false);
        champ.setBackground(new Color(248, 250, 249));
        GridBagConstraints valeurChamp = new GridBagConstraints();
        valeurChamp.gridx = 1;
        valeurChamp.gridy = ligne;
        valeurChamp.anchor = GridBagConstraints.LINE_START;
        valeurChamp.fill = GridBagConstraints.HORIZONTAL;
        valeurChamp.weightx = 1;
        valeurChamp.insets = new Insets(8, 8, 8, 8);
        formulaire.add(champ, valeurChamp);
    }
}
