package sn.isep.marketplace.ui.client.pages;

import sn.isep.marketplace.modele.AdresseLivraison;
import sn.isep.marketplace.service.AdresseLivraisonService;

import javax.swing.*;
import java.awt.*;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/** Formulaire partagé par la gestion des adresses et le passage de commande. */
final class AdresseLivraisonDialog extends JDialog {
    private final AdresseLivraisonService service;
    private final AdresseLivraison adresseExistante;
    private final Consumer<AdresseLivraison> apresEnregistrement;
    private final JTextField ville = new JTextField(24);
    private final JTextField quartier = new JTextField(24);
    private final JTextField indications = new JTextField(24);
    private final JLabel erreurVille = erreurLabel();
    private final JLabel erreurQuartier = erreurLabel();
    private final JLabel erreurIndications = erreurLabel();
    private final JCheckBox parDefaut = new JCheckBox("Définir comme adresse par défaut");
    private final JButton enregistrer = new JButton("Enregistrer");

    AdresseLivraisonDialog(Window parent, AdresseLivraisonService service,
                           AdresseLivraison adresse, Consumer<AdresseLivraison> apresEnregistrement) {
        super(parent, adresse == null ? "Ajouter une adresse" : "Modifier une adresse", ModalityType.APPLICATION_MODAL);
        this.service = service;
        this.adresseExistante = adresse;
        this.apresEnregistrement = apresEnregistrement;
        JPanel formulaire = new JPanel(new GridBagLayout());
        formulaire.setBorder(BorderFactory.createEmptyBorder(18, 20, 12, 20));
        ajouterChamp(formulaire, 0, "Ville :", ville, erreurVille);
        ajouterChamp(formulaire, 1, "Quartier :", quartier, erreurQuartier);
        ajouterChamp(formulaire, 2, "Indications (facultatif) :", indications, erreurIndications);
        parDefaut.setOpaque(false);
        GridBagConstraints c = contraintes(9, 0);
        c.gridwidth = 2;
        formulaire.add(parDefaut, c);
        if (adresse != null) {
            ville.setText(adresse.getVille());
            quartier.setText(adresse.getQuartier());
            indications.setText(adresse.getIndications() == null ? "" : adresse.getIndications());
            parDefaut.setSelected(adresse.isParDefaut());
        }

        JButton annuler = new JButton("Annuler");
        annuler.addActionListener(e -> dispose());
        enregistrer.addActionListener(e -> enregistrer());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(annuler);
        actions.add(enregistrer);
        add(formulaire, BorderLayout.CENTER);
        add(actions, BorderLayout.SOUTH);
        sn.isep.marketplace.ui.Theme.appliquer(getContentPane());
        pack();
        setResizable(false);
        setLocationRelativeTo(parent);
    }

    private void enregistrer() {
        effacerErreurs();
        AdresseLivraison saisie = new AdresseLivraison(
                adresseExistante == null ? null : adresseExistante.getId(),
                ville.getText(), quartier.getText(), indications.getText(), parDefaut.isSelected(),
                adresseExistante == null ? null : adresseExistante.getIdUtilisateur());
        enregistrer.setEnabled(false);
        new SwingWorker<AdresseLivraison, Void>() {
            @Override protected AdresseLivraison doInBackground() {
                if (adresseExistante == null) return service.ajouter(saisie);
                service.modifier(saisie);
                return saisie;
            }
            @Override protected void done() {
                enregistrer.setEnabled(true);
                try {
                    apresEnregistrement.accept(get());
                    dispose();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    JOptionPane.showMessageDialog(AdresseLivraisonDialog.this,
                            "L'enregistrement a été interrompu.", "Adresse", JOptionPane.ERROR_MESSAGE);
                } catch (ExecutionException e) {
                    afficherErreurService(e.getCause() instanceof RuntimeException runtime
                            ? runtime.getMessage() : "Impossible d'enregistrer l'adresse.");
                }
            }
        }.execute();
    }

    private void afficherErreurService(String message) {
        String texte = message == null ? "Impossible d'enregistrer l'adresse." : message;
        if (texte.startsWith("La ville") || texte.startsWith("Ville")) erreurVille.setText(texte);
        else if (texte.startsWith("Le quartier") || texte.startsWith("Quartier")) erreurQuartier.setText(texte);
        else if (texte.startsWith("Les indications") || texte.startsWith("Indications")) erreurIndications.setText(texte);
        else JOptionPane.showMessageDialog(this, texte, "Adresse", JOptionPane.ERROR_MESSAGE);
        pack();
    }

    private void effacerErreurs() {
        erreurVille.setText(" "); erreurQuartier.setText(" "); erreurIndications.setText(" ");
    }
    private static JLabel erreurLabel() {
        JLabel label = new JLabel(" "); label.setForeground(new Color(170, 40, 40));
        label.setFont(new Font("SansSerif", Font.PLAIN, 11)); return label;
    }
    private static void ajouterChamp(JPanel panel, int ligne, String titre, JComponent champ, JLabel erreur) {
        int ligneGrille = ligne * 3;
        GridBagConstraints c = contraintes(ligneGrille, 0); c.anchor = GridBagConstraints.WEST;
        panel.add(new JLabel(titre), c);
        c = contraintes(ligneGrille, 1); c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1;
        panel.add(champ, c);
        c = contraintes(ligneGrille + 1, 1); c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(erreur, c);
    }
    private static GridBagConstraints contraintes(int y, int x) {
        GridBagConstraints c = new GridBagConstraints(); c.gridx = x; c.gridy = y;
        c.insets = new Insets(4, 5, 2, 5); return c;
    }
}
