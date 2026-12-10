package sn.isep.marketplace.ui.client.pages;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Font;
import java.util.List;

/** Catalogue avec un panneau distinct pour chacun des états de chargement. */
public class CataloguePanel extends JPanel {
    private static final String CHARGEMENT = "chargement";
    private static final String VIDE = "vide";
    private static final String ERREUR = "erreur";
    private static final String PRODUITS = "produits";

    private final CardLayout etatsLayout = new CardLayout();
    private final JPanel etats = new JPanel(etatsLayout);
    private final DefaultListModel<String> produits = new DefaultListModel<>();
    private final JLabel messageErreur = creerMessage("Une erreur est survenue.");

    public CataloguePanel() {
        super(new BorderLayout(0, 18));
        setBackground(new Color(246, 248, 247));
        setBorder(BorderFactory.createEmptyBorder(30, 32, 30, 32));

        JLabel titre = new JLabel("Catalogue");
        titre.setForeground(new Color(38, 49, 45));
        titre.setFont(new Font("SansSerif", Font.BOLD, 25));

        etats.setBackground(Color.WHITE);
        etats.add(creerPanneauEtat("Chargement du catalogue…"), CHARGEMENT);
        etats.add(creerPanneauEtat("Aucun produit n’est disponible pour le moment."), VIDE);
        etats.add(creerPanneauErreur(), ERREUR);
        JList<String> listeProduits = new JList<>(produits);
        listeProduits.setFont(new Font("SansSerif", Font.PLAIN, 15));
        etats.add(new JScrollPane(listeProduits), PRODUITS);

        add(titre, BorderLayout.NORTH);
        add(etats, BorderLayout.CENTER);
        afficherAucunProduit();
    }

    public void afficherChargement() {
        etatsLayout.show(etats, CHARGEMENT);
    }

    public void afficherAucunProduit() {
        etatsLayout.show(etats, VIDE);
    }

    public void afficherErreur(String message) {
        messageErreur.setText(message == null || message.isBlank()
                ? "Impossible de récupérer le catalogue."
                : message);
        etatsLayout.show(etats, ERREUR);
    }

    public void afficherProduits(List<String> nomsProduits) {
        produits.clear();
        if (nomsProduits == null || nomsProduits.isEmpty()) {
            afficherAucunProduit();
            return;
        }
        nomsProduits.forEach(produits::addElement);
        etatsLayout.show(etats, PRODUITS);
    }

    private JPanel creerPanneauEtat(String texte) {
        JPanel panneau = new JPanel(new BorderLayout());
        panneau.setBackground(Color.WHITE);
        panneau.add(creerMessage(texte), BorderLayout.CENTER);
        return panneau;
    }

    private JPanel creerPanneauErreur() {
        JPanel panneau = new JPanel(new BorderLayout());
        panneau.setBackground(Color.WHITE);
        panneau.add(messageErreur, BorderLayout.CENTER);
        return panneau;
    }

    private static JLabel creerMessage(String texte) {
        JLabel label = new JLabel(texte, JLabel.CENTER);
        label.setForeground(new Color(100, 113, 107));
        label.setFont(new Font("SansSerif", Font.PLAIN, 16));
        return label;
    }
}
