package sn.isep.marketplace.ui.vendeur.pages;

import sn.isep.marketplace.modele.AttributProduit;
import sn.isep.marketplace.modele.EtatOffre;
import sn.isep.marketplace.modele.Offre;
import sn.isep.marketplace.modele.Produit;
import sn.isep.marketplace.service.CategorieService;
import sn.isep.marketplace.service.OffreService;
import sn.isep.marketplace.service.ProduitService;
import sn.isep.marketplace.ui.Theme;
import sn.isep.marketplace.util.FormateurMontant;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

public class MesOffresPanel extends VendeurPagePanel {
    private final OffreService offreService;
    private final ProduitService produitService;
    private final CategorieService categorieService;
    private final DefaultTableModel modele = new DefaultTableModel(
            new String[]{"ID", "Produit", "Prix", "État", "Stock disponible", "Seuil d'alerte", "Statut"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable tableau = new JTable(modele);
    private final JLabel etat = creerEtat("Chargement des offres…");
    private final JLabel compteur = creerEtat("0 offre(s).");
    private final JButton activer = Theme.boutonSecondaire("Activer");
    private final JButton desactiver = Theme.boutonDanger("Désactiver");
    private final Map<Long, Offre> offresParId = new HashMap<>();
    private final Map<Long, Produit> produitsParId = new HashMap<>();
    private boolean operationEnCours;

    public MesOffresPanel(OffreService offreService, ProduitService produitService,
                          CategorieService categorieService) {
        super("Mes offres", "Publiez et gérez les offres de votre boutique.");
        this.offreService = offreService;
        this.produitService = produitService;
        this.categorieService = categorieService;
        JPanel contenu = new JPanel(new BorderLayout(0, Theme.ESPACEMENT)); contenu.setOpaque(false);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0)); actions.setOpaque(false);
        JButton ajouter = Theme.boutonPrincipal("Nouvelle offre");
        JButton modifier = Theme.boutonSecondaire("Modifier le prix");
        activer.setEnabled(false);
        desactiver.setEnabled(false);
        JButton actualiser = Theme.boutonSecondaire("Actualiser");
        ajouter.addActionListener(e -> ouvrirRechercheProduit());
        modifier.addActionListener(e -> modifierOffreSelectionnee());
        activer.addActionListener(e -> changerActivation(true));
        desactiver.addActionListener(e -> changerActivation(false));
        actualiser.addActionListener(e -> rechargerOffres());
        tableau.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) actualiserBoutonsActivation(activer, desactiver);
        });
        actions.add(ajouter); actions.add(modifier); actions.add(activer); actions.add(desactiver); actions.add(actualiser);
        Theme.styliserTableau(tableau);
        tableau.removeColumn(tableau.getColumnModel().getColumn(0));
        tableau.getColumnModel().getColumn(0).setPreferredWidth(260);
        tableau.getColumnModel().getColumn(0).setMinWidth(190);
        tableau.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer() {
            @Override protected void setValue(Object valeur) {
                setHorizontalAlignment(SwingConstants.RIGHT);
                setToolTipText(valeur == null ? null : valeur.toString());
                if (valeur instanceof BigDecimal montant) setText(FormateurMontant.formater(montant));
                else super.setValue(valeur);
            }
        });
        tableau.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean selected, boolean focused, int row, int column) {
                super.getTableCellRendererComponent(table, value, selected, focused, row, column);
                boolean actif = "Actif".equals(value);
                setForeground(selected ? table.getSelectionForeground()
                        : actif ? new Color(35, 132, 96) : new Color(120, 128, 124));
                setFont(getFont().deriveFont(Font.BOLD));
                setToolTipText(value == null ? null : value.toString());
                return this;
            }
        });
        JPanel carteOffres = Theme.carte();
        JScrollPane defilement = new JScrollPane(tableau);
        defilement.setBorder(BorderFactory.createEmptyBorder());
        defilement.getViewport().setBackground(Color.WHITE);
        carteOffres.add(defilement, BorderLayout.CENTER);
        JPanel piedCarte = new JPanel(new BorderLayout());
        piedCarte.setOpaque(false);
        piedCarte.add(etat, BorderLayout.WEST);
        piedCarte.add(compteur, BorderLayout.EAST);
        carteOffres.add(piedCarte, BorderLayout.SOUTH);
        contenu.add(actions, BorderLayout.NORTH);
        contenu.add(carteOffres, BorderLayout.CENTER);
        definirContenu(contenu);
        rechargerOffres();
    }

    private void ouvrirRechercheProduit() {
        JDialog dialogue = new JDialog(SwingUtilities.getWindowAncestor(this), "Choisir un produit", Dialog.ModalityType.APPLICATION_MODAL);
        JTextField recherche = new JTextField(25);
        DefaultListModel<Produit> resultats = new DefaultListModel<>();
        JList<Produit> liste = new JList<>(resultats);
        liste.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        liste.setCellRenderer((list, produit, index, selected, focus) -> {
            JPanel ligne = new JPanel(new BorderLayout(0, 3));
            JLabel nom = new JLabel(produit.getNom() + (produit.getMarque() == null ? "" : " — " + produit.getMarque()));
            JLabel attributs = new JLabel(formatAttributs(produit));
            attributs.setForeground(new Color(100, 113, 107)); attributs.setFont(attributs.getFont().deriveFont(12f));
            ligne.add(nom, BorderLayout.NORTH); ligne.add(attributs, BorderLayout.SOUTH);
            if (selected) { ligne.setOpaque(true); ligne.setBackground(list.getSelectionBackground());
                nom.setForeground(list.getSelectionForeground()); attributs.setForeground(list.getSelectionForeground()); }
            return ligne;
        });
        JLabel etatRecherche = new JLabel("Recherchez un produit existant par son nom.");
        JButton chercher = new JButton("Rechercher");
        JButton nouveau = new JButton("Créer un nouveau produit");
        JButton choisir = new JButton("Sélectionner le produit");
        JButton annuler = new JButton("Annuler");
        chercher.addActionListener(e -> rechercher(recherche.getText(), resultats, etatRecherche, chercher));
        recherche.addActionListener(e -> chercher.doClick());
        choisir.addActionListener(e -> {
            Produit produit = liste.getSelectedValue();
            if (produit == null) { etatRecherche.setText("Sélectionnez un produit dans la liste."); return; }
            dialogue.dispose(); ouvrirFormulaireOffre(produit);
        });
        nouveau.addActionListener(e -> new ProduitFormDialog(dialogue, categorieService, produitService, produit -> {
            dialogue.dispose(); ouvrirFormulaireOffre(produit);
        }).setVisible(true));
        annuler.addActionListener(e -> dialogue.dispose());
        JPanel barreRecherche = new JPanel(new BorderLayout(6, 0)); barreRecherche.add(recherche, BorderLayout.CENTER);
        barreRecherche.add(chercher, BorderLayout.EAST);
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT)); boutons.add(annuler); boutons.add(nouveau); boutons.add(choisir);
        JPanel contenu = new JPanel(new BorderLayout(0, 8)); contenu.setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 16));
        contenu.add(barreRecherche, BorderLayout.NORTH); contenu.add(new JScrollPane(liste), BorderLayout.CENTER);
        JPanel pied = new JPanel(new BorderLayout()); pied.add(etatRecherche, BorderLayout.NORTH); pied.add(boutons, BorderLayout.SOUTH);
        contenu.add(pied, BorderLayout.SOUTH); dialogue.setContentPane(contenu);
        Theme.appliquer(contenu);
        dialogue.setSize(640, 430); dialogue.setLocationRelativeTo(this); dialogue.setVisible(true);
    }

    private void rechercher(String texte, DefaultListModel<Produit> resultats, JLabel statut, JButton bouton) {
        bouton.setEnabled(false); statut.setText("Recherche en cours…");
        new SwingWorker<List<Produit>, Void>() {
            @Override protected List<Produit> doInBackground() { return produitService.rechercherParNom(texte); }
            @Override protected void done() {
                bouton.setEnabled(true); resultats.clear();
                try {
                    List<Produit> produits = get();
                    produits.forEach(resultats::addElement);
                    statut.setText(produits.isEmpty() ? "Aucun produit trouvé. Vous pouvez en créer un." : produits.size() + " résultat(s).");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt(); statut.setText("Recherche interrompue.");
                } catch (ExecutionException e) { statut.setText(messageErreur(e.getCause())); }
            }
        }.execute();
    }

    private void ouvrirFormulaireOffre(Produit produit) {
        JDialog dialogue = new JDialog(SwingUtilities.getWindowAncestor(this), "Publier une offre", Dialog.ModalityType.APPLICATION_MODAL);
        JTextField prix = new JTextField(); JTextField stock = new JTextField(); JTextField seuil = new JTextField("0");
        JComboBox<EtatOffre> etatOffre = new JComboBox<>(EtatOffre.values());
        JLabel erreurPrix = erreurLabel(); JLabel erreurStock = erreurLabel(); JLabel erreurSeuil = erreurLabel();
        boolean[] modifie = {false};
        surveiller(prix, modifie); surveiller(stock, modifie); surveiller(seuil, modifie);
        etatOffre.addActionListener(e -> modifie[0] = true);
        JPanel formulaire = new JPanel(new GridBagLayout()); formulaire.setBorder(BorderFactory.createEmptyBorder(16, 18, 8, 18));
        JLabel identite = new JLabel(produit.getNom() + " — " + valeurOuVide(produit.getMarque()));
        ajouterChamp(formulaire, 0, "Produit :", identite, null);
        ajouterChamp(formulaire, 1, "Prix en FCFA :", prix, erreurPrix);
        ajouterChamp(formulaire, 2, "Stock :", stock, erreurStock);
        ajouterChamp(formulaire, 3, "Seuil d'alerte :", seuil, erreurSeuil);
        ajouterChamp(formulaire, 4, "État :", etatOffre, null);
        JButton annuler = new JButton("Annuler"); JButton publier = new JButton("Publier l'offre");
        annuler.addActionListener(e -> {
            if (!modifie[0] || confirmerAbandon(dialogue)) dialogue.dispose();
        });
        publier.addActionListener(e -> {
            erreurPrix.setText(" "); erreurStock.setText(" "); erreurSeuil.setText(" ");
            BigDecimal valeurPrix; int valeurStock; int valeurSeuil;
            try { valeurPrix = new BigDecimal(prix.getText().trim().replace(',', '.')); }
            catch (NumberFormatException ex) { erreurPrix.setText("Saisissez un prix valide."); return; }
            try { valeurStock = Integer.parseInt(stock.getText().trim()); }
            catch (NumberFormatException ex) { erreurStock.setText("Saisissez un stock entier."); return; }
            try { valeurSeuil = Integer.parseInt(seuil.getText().trim()); }
            catch (NumberFormatException ex) { erreurSeuil.setText("Saisissez un seuil entier."); return; }
            publier.setEnabled(false);
            new SwingWorker<Offre, Void>() {
                @Override protected Offre doInBackground() {
                    return offreService.creer(new Offre(valeurPrix, valeurStock, valeurSeuil,
                            (EtatOffre) etatOffre.getSelectedItem(), produit.getId(), null));
                }
                @Override protected void done() {
                    publier.setEnabled(true);
                    try { get(); dialogue.dispose(); rechargerOffres(); }
                    catch (InterruptedException ex) { Thread.currentThread().interrupt(); afficherErreur("Publication interrompue."); }
                    catch (ExecutionException ex) {
                        String message = messageErreur(ex.getCause());
                        if (message.toLowerCase(java.util.Locale.ROOT).contains("prix")) erreurPrix.setText(message);
                        else if (message.toLowerCase(java.util.Locale.ROOT).contains("stock")) erreurStock.setText(message);
                        else if (message.toLowerCase(java.util.Locale.ROOT).contains("seuil")) erreurSeuil.setText(message);
                        else afficherErreur(message);
                        dialogue.pack();
                    }
                }
            }.execute();
        });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT)); actions.add(annuler); actions.add(publier);
        dialogue.add(formulaire, BorderLayout.CENTER); dialogue.add(actions, BorderLayout.SOUTH);
        Theme.appliquer(dialogue.getContentPane());
        dialogue.pack(); dialogue.setLocationRelativeTo(this);
        dialogue.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        dialogue.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { annuler.doClick(); }
        });
        dialogue.setVisible(true);
    }

    private void modifierOffreSelectionnee() {
        Offre offre = offreSelectionnee();
        if (offre == null) { afficherErreur("Sélectionnez d'abord une offre."); return; }
        JDialog dialogue = new JDialog(SwingUtilities.getWindowAncestor(this), "Modifier le prix", Dialog.ModalityType.APPLICATION_MODAL);
        JTextField prix = new JTextField(offre.getPrix().toPlainString(), 18); JLabel erreur = erreurLabel();
        JPanel formulaire = new JPanel(new GridBagLayout()); formulaire.setBorder(BorderFactory.createEmptyBorder(14, 16, 8, 16));
        ajouterChamp(formulaire, 0, "Nouveau prix en FCFA :", prix, erreur);
        JButton annuler = new JButton("Annuler"); JButton enregistrer = new JButton("Enregistrer");
        boolean[] modifie = {false}; surveiller(prix, modifie);
        annuler.addActionListener(e -> { if (!modifie[0] || confirmerAbandon(dialogue)) dialogue.dispose(); });
        enregistrer.addActionListener(e -> {
            erreur.setText(" ");
            BigDecimal valeur; try { valeur = new BigDecimal(prix.getText().trim().replace(',', '.')); }
            catch (NumberFormatException ex) { erreur.setText("Saisissez un prix valide."); return; }
            Offre modification = new Offre(offre.getId(), valeur, offre.getStockPhysique(), offre.getStockReserve(),
                    offre.getSeuilAlerte(), offre.getEtat(), offre.isActif(), offre.getVersion(),
                    offre.getDateCreation(), offre.getProduitId(), offre.getBoutiqueId());
            enregistrer.setEnabled(false);
            executerAsync(() -> { offreService.modifier(modification); return null; },
                    ignored -> { dialogue.dispose(); rechargerOffres(); }, erreur::setText, enregistrer);
        });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT)); actions.add(annuler); actions.add(enregistrer);
        dialogue.add(formulaire, BorderLayout.CENTER); dialogue.add(actions, BorderLayout.SOUTH);
        Theme.appliquer(dialogue.getContentPane());
        dialogue.pack(); dialogue.setLocationRelativeTo(this);
        dialogue.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        dialogue.addWindowListener(new WindowAdapter() { @Override public void windowClosing(WindowEvent e) { annuler.doClick(); } });
        dialogue.setVisible(true);
    }

    private void changerActivation(boolean activer) {
        Offre offre = offreSelectionnee();
        if (offre == null) { afficherErreur("Sélectionnez d'abord une offre."); return; }
        executerAsync(() -> {
            if (activer) offreService.activer(offre.getId()); else offreService.desactiver(offre.getId());
            return null;
        }, ignored -> { etat.setText(activer ? "Offre activée." : "Offre désactivée."); rechargerOffres(); },
                this::afficherErreur, null);
    }

    private void rechargerOffres() {
        if (operationEnCours) return;
        operationEnCours = true; etat.setText("Chargement des offres…");
        new SwingWorker<List<Offre>, Void>() {
            @Override protected List<Offre> doInBackground() {
                List<Offre> offres = offreService.listerMesOffres();
                List<Produit> produits = produitService.listerTous();
                synchronized (produitsParId) {
                    produitsParId.clear();
                    for (Produit produit : produits) produitsParId.put(produit.getId(), produit);
                }
                return offres;
            }
            @Override protected void done() {
                operationEnCours = false;
                try {
                    List<Offre> offres = get(); modele.setRowCount(0); offresParId.clear();
                    for (Offre offre : offres) {
                        offresParId.put(offre.getId(), offre);
                        Produit produit;
                        synchronized (produitsParId) { produit = produitsParId.get(offre.getProduitId()); }
                        String nomProduit = produit == null ? "Produit #" + offre.getProduitId()
                                : produit.getNom() + (produit.getMarque() == null || produit.getMarque().isBlank()
                                ? "" : " - " + produit.getMarque());
                        modele.addRow(new Object[]{offre.getId(), nomProduit, offre.getPrix(), offre.getEtat(),
                                offre.stockDisponible(), offre.getSeuilAlerte(), offre.isActif() ? "Actif" : "Inactif"});
                    }
                    etat.setText(offres.isEmpty() ? "Aucune offre pour le moment." : " ");
                    compteur.setText(offres.size() + (offres.size() == 1 ? " offre." : " offres."));
                    actualiserBoutonsActivation(activer, desactiver);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt(); etat.setText("Chargement interrompu.");
                } catch (ExecutionException e) { etat.setText(messageErreur(e.getCause())); }
            }
        }.execute();
    }

    private <T> void executerAsync(java.util.concurrent.Callable<T> operation,
                                   java.util.function.Consumer<T> succes,
                                   java.util.function.Consumer<String> erreur, JButton bouton) {
        if (bouton != null) bouton.setEnabled(false);
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return operation.call(); }
            @Override protected void done() {
                if (bouton != null) bouton.setEnabled(true);
                try { succes.accept(get()); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); erreur.accept("Opération interrompue."); }
                catch (ExecutionException e) { erreur.accept(messageErreur(e.getCause())); }
            }
        }.execute();
    }

    private Offre offreSelectionnee() {
        int ligneVue = tableau.getSelectedRow(); if (ligneVue < 0) return null;
        int ligneModele = tableau.convertRowIndexToModel(ligneVue);
        return offresParId.get((Long) modele.getValueAt(ligneModele, 0));
    }

    private void actualiserBoutonsActivation(JButton activer, JButton desactiver) {
        Offre selection = offreSelectionnee();
        activer.setEnabled(selection != null && !selection.isActif());
        desactiver.setEnabled(selection != null && selection.isActif());
    }
    private void afficherErreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Gestion des offres", JOptionPane.ERROR_MESSAGE);
    }
    private static boolean confirmerAbandon(Component parent) {
        return JOptionPane.showConfirmDialog(parent, "Abandonner les modifications en cours ?", "Confirmer",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }
    private static JLabel erreurLabel() { JLabel l = new JLabel(" "); l.setForeground(new Color(170, 40, 40)); return l; }
    private static String messageErreur(Throwable e) {
        return e == null || e.getMessage() == null || e.getMessage().isBlank()
                ? "Une erreur est survenue pendant la gestion de l'offre." : e.getMessage();
    }
    private static String valeurOuVide(String valeur) { return valeur == null || valeur.isBlank() ? "" : valeur; }
    private static String formatAttributs(Produit produit) {
        return produit.getAttributs().stream().map(AttributProduit::toString).collect(java.util.stream.Collectors.joining(" · "));
    }
    private static void ajouterChamp(JPanel panel, int ligne, String titre, JComponent champ, JLabel erreur) {
        GridBagConstraints c = new GridBagConstraints(); c.gridx = 0; c.gridy = ligne * 2; c.insets = new Insets(4, 5, 2, 8); c.anchor = GridBagConstraints.WEST;
        panel.add(new JLabel(titre), c);
        c = new GridBagConstraints(); c.gridx = 1; c.gridy = ligne * 2; c.insets = new Insets(4, 5, 2, 5); c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1;
        panel.add(champ, c);
        if (erreur != null) { c = new GridBagConstraints(); c.gridx = 1; c.gridy = ligne * 2 + 1; c.insets = new Insets(0, 5, 2, 5); c.anchor = GridBagConstraints.WEST; panel.add(erreur, c); }
    }
    private static void surveiller(JTextField champ, boolean[] modifie) {
        champ.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { modifie[0] = true; }
            public void removeUpdate(DocumentEvent e) { modifie[0] = true; }
            public void changedUpdate(DocumentEvent e) { modifie[0] = true; }
        });
    }
}
