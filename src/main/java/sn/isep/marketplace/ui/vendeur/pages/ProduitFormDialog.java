package sn.isep.marketplace.ui.vendeur.pages;

import sn.isep.marketplace.modele.AttributProduit;
import sn.isep.marketplace.modele.Categorie;
import sn.isep.marketplace.modele.Produit;
import sn.isep.marketplace.service.CategorieService;
import sn.isep.marketplace.service.ProduitService;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/** Boîte de dialogue de création d'une fiche produit avec catégories et attributs. */
final class ProduitFormDialog extends JDialog {
    private final ProduitService produitService;
    private final Consumer<Produit> apresCreation;
    private final JTextField nom = new JTextField(25);
    private final JTextField marque = new JTextField(25);
    private final JTextArea description = new JTextArea(3, 25);
    private final JComboBox<Categorie> categorie = new JComboBox<>();
    private final JLabel erreurNom = erreurLabel();
    private final JLabel erreurMarque = erreurLabel();
    private final JLabel erreurCategorie = erreurLabel();
    private final JLabel erreurAttributs = erreurLabel();
    private final JPanel lignesAttributs = new JPanel();
    private final List<LigneAttribut> attributs = new ArrayList<>();
    private final JButton enregistrer = new JButton("Créer le produit");
    private boolean modifie;
    private boolean chargementCategories;

    ProduitFormDialog(Window parent, CategorieService categorieService, ProduitService produitService,
                      Consumer<Produit> apresCreation) {
        super(parent, "Créer un nouveau produit", ModalityType.APPLICATION_MODAL);
        this.produitService = produitService;
        this.apresCreation = apresCreation;
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        categorie.setRenderer((liste, valeur, index, selection, focus) -> {
            JLabel label = new JLabel(valeur == null ? "" : valeur.getNom());
            if (selection) {
                label.setOpaque(true); label.setBackground(liste.getSelectionBackground());
                label.setForeground(liste.getSelectionForeground());
            }
            return label;
        });
        construireInterface();
        surveillerModifications(nom);
        surveillerModifications(marque);
        surveillerModifications(description);
        categorie.addActionListener(e -> { if (!chargementCategories) modifie = true; });
        chargerCategories(categorieService);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { abandonner(); }
        });
        pack(); setMinimumSize(new Dimension(520, 470)); setLocationRelativeTo(parent);
    }

    private void construireInterface() {
        JPanel formulaire = new JPanel(new GridBagLayout());
        formulaire.setBorder(BorderFactory.createEmptyBorder(18, 20, 10, 20));
        ajouterChamp(formulaire, 0, "Nom :", nom, erreurNom);
        ajouterChamp(formulaire, 1, "Marque :", marque, erreurMarque);
        ajouterChamp(formulaire, 2, "Description :", new JScrollPane(description), null);
        ajouterChamp(formulaire, 3, "Catégorie :", categorie, erreurCategorie);

        lignesAttributs.setLayout(new BoxLayout(lignesAttributs, BoxLayout.Y_AXIS));
        lignesAttributs.setOpaque(false);
        JButton ajouterAttribut = new JButton("Ajouter un attribut");
        ajouterAttribut.addActionListener(e -> ajouterLigne());
        JPanel attributsPanel = new JPanel(new BorderLayout(0, 5));
        attributsPanel.setOpaque(false);
        attributsPanel.add(lignesAttributs, BorderLayout.CENTER);
        attributsPanel.add(ajouterAttribut, BorderLayout.SOUTH);
        GridBagConstraints c = contraintes(12, 0); c.anchor = GridBagConstraints.NORTHWEST;
        formulaire.add(new JLabel("Attributs :"), c);
        c = contraintes(12, 1); c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1;
        formulaire.add(attributsPanel, c);
        c = contraintes(13, 1); c.fill = GridBagConstraints.HORIZONTAL;
        formulaire.add(erreurAttributs, c);

        JButton annuler = new JButton("Annuler"); annuler.addActionListener(e -> abandonner());
        enregistrer.setEnabled(false);
        enregistrer.addActionListener(e -> enregistrer());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(annuler); actions.add(enregistrer);
        add(new JScrollPane(formulaire), BorderLayout.CENTER);
        add(actions, BorderLayout.SOUTH);
        sn.isep.marketplace.ui.Theme.appliquer(getContentPane());
    }

    private void chargerCategories(CategorieService service) {
        chargementCategories = true;
        categorie.setEnabled(false);
        new SwingWorker<List<Categorie>, Void>() {
            @Override protected List<Categorie> doInBackground() { return service.listerToutes(); }
            @Override protected void done() {
                try {
                    for (Categorie c : get()) categorie.addItem(c);
                    chargementCategories = false;
                    categorie.setEnabled(categorie.getItemCount() > 0);
                    enregistrer.setEnabled(categorie.getItemCount() > 0);
                    if (categorie.getItemCount() == 0) erreurCategorie.setText("Aucune catégorie disponible.");
                } catch (InterruptedException e) {
                    chargementCategories = false;
                    Thread.currentThread().interrupt(); erreurCategorie.setText("Chargement interrompu.");
                } catch (ExecutionException e) {
                    chargementCategories = false;
                    erreurCategorie.setText(messageErreur(e.getCause(), "Impossible de charger les catégories."));
                }
            }
        }.execute();
    }

    private void ajouterLigne() {
        LigneAttribut ligne = new LigneAttribut();
        attributs.add(ligne);
        lignesAttributs.add(ligne.panel);
        modifie = true; pack();
    }

    private void retirerLigne(LigneAttribut ligne) {
        attributs.remove(ligne); lignesAttributs.remove(ligne.panel);
        modifie = true; lignesAttributs.revalidate(); lignesAttributs.repaint(); pack();
    }

    private void enregistrer() {
        effacerErreurs();
        List<AttributProduit> valeurs = new ArrayList<>();
        for (LigneAttribut ligne : attributs) {
            valeurs.add(new AttributProduit(ligne.nom.getText(), ligne.valeur.getText()));
        }
        Categorie selection = (Categorie) categorie.getSelectedItem();
        if (selection == null) { erreurCategorie.setText("Sélectionnez une catégorie."); return; }
        enregistrer.setEnabled(false);
        new SwingWorker<Produit, Void>() {
            @Override protected Produit doInBackground() {
                return produitService.creerFiche(nom.getText(), description.getText(), marque.getText(),
                        selection.getId(), valeurs);
            }
            @Override protected void done() {
                enregistrer.setEnabled(true);
                try { Produit produit = get(); dispose(); apresCreation.accept(produit); }
                catch (InterruptedException e) {
                    Thread.currentThread().interrupt(); afficherErreur("Création interrompue.");
                } catch (ExecutionException e) { afficherErreurService(e.getCause()); }
            }
        }.execute();
    }

    private void afficherErreurService(Throwable erreur) {
        String message = messageErreur(erreur, "Impossible de créer le produit.");
        if (message.startsWith("Le nom du produit")) erreurNom.setText(message);
        else if (message.startsWith("La marque")) erreurMarque.setText(message);
        else if (message.startsWith("La catégorie") || message.startsWith("Aucune catégorie")) erreurCategorie.setText(message);
        else if (message.startsWith("Le nom d'un attribut")) {
            LigneAttribut ligne = attributs.stream().filter(a -> a.nom.getText().isBlank()).findFirst().orElse(null);
            if (ligne == null) erreurAttributs.setText(message); else ligne.erreurNom.setText(message);
        } else if (message.startsWith("La valeur d'un attribut")) {
            LigneAttribut ligne = attributs.stream().filter(a -> a.valeur.getText().isBlank()).findFirst().orElse(null);
            if (ligne == null) erreurAttributs.setText(message); else ligne.erreurValeur.setText(message);
        } else if (message.startsWith("Deux attributs") || message.startsWith("Un attribut")) erreurAttributs.setText(message);
        else afficherErreur(message);
        pack();
    }

    private void abandonner() {
        if (modifie && JOptionPane.showConfirmDialog(this, "Abandonner la création du produit ?",
                "Confirmer", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) return;
        dispose();
    }

    private void effacerErreurs() {
        erreurNom.setText(" "); erreurMarque.setText(" "); erreurCategorie.setText(" "); erreurAttributs.setText(" ");
        for (LigneAttribut ligne : attributs) { ligne.erreurNom.setText(" "); ligne.erreurValeur.setText(" "); }
    }

    private void surveillerModifications(JTextField champ) {
        champ.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { modifie = true; }
            public void removeUpdate(DocumentEvent e) { modifie = true; }
            public void changedUpdate(DocumentEvent e) { modifie = true; }
        });
    }
    private void surveillerModifications(JTextArea champ) {
        champ.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { modifie = true; }
            public void removeUpdate(DocumentEvent e) { modifie = true; }
            public void changedUpdate(DocumentEvent e) { modifie = true; }
        });
    }

    private void afficherErreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Produit", JOptionPane.ERROR_MESSAGE);
    }
    private static String messageErreur(Throwable erreur, String repli) {
        return erreur == null || erreur.getMessage() == null || erreur.getMessage().isBlank() ? repli : erreur.getMessage();
    }
    private static JLabel erreurLabel() { JLabel l = new JLabel(" "); l.setForeground(new Color(170, 40, 40)); return l; }
    private static void ajouterChamp(JPanel panel, int ligne, String titre, JComponent champ, JLabel erreur) {
        GridBagConstraints c = contraintes(ligne * 3, 0); c.anchor = GridBagConstraints.WEST;
        panel.add(new JLabel(titre), c);
        c = contraintes(ligne * 3, 1); c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1;
        panel.add(champ, c);
        if (erreur != null) { c = contraintes(ligne * 3 + 1, 1); panel.add(erreur, c); }
    }
    private static GridBagConstraints contraintes(int y, int x) {
        GridBagConstraints c = new GridBagConstraints(); c.gridx = x; c.gridy = y;
        c.insets = new Insets(3, 5, 2, 5); return c;
    }

    private final class LigneAttribut {
        private final JTextField nom = new JTextField(10);
        private final JTextField valeur = new JTextField(10);
        private final JLabel erreurNom = erreurLabel();
        private final JLabel erreurValeur = erreurLabel();
        private final JPanel panel = new JPanel(new GridBagLayout());
        private LigneAttribut() {
            panel.setOpaque(false);
            GridBagConstraints c = contraintes(0, 0); panel.add(new JLabel("Nom"), c);
            c = contraintes(0, 1); c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1; panel.add(nom, c);
            c = contraintes(0, 2); panel.add(new JLabel("Valeur"), c);
            c = contraintes(0, 3); c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1; panel.add(valeur, c);
            JButton retirer = new JButton("Retirer"); retirer.addActionListener(e -> retirerLigne(this));
            c = contraintes(0, 4); panel.add(retirer, c);
            c = contraintes(1, 1); panel.add(erreurNom, c);
            c = contraintes(1, 3); panel.add(erreurValeur, c);
            surveillerModifications(nom); surveillerModifications(valeur);
        }
    }
}
