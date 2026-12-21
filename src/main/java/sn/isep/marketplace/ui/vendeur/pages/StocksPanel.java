package sn.isep.marketplace.ui.vendeur.pages;

import sn.isep.marketplace.modele.MouvementStock;
import sn.isep.marketplace.modele.Offre;
import sn.isep.marketplace.modele.Produit;
import sn.isep.marketplace.service.OffreService;
import sn.isep.marketplace.service.ProduitService;

import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

public class StocksPanel extends VendeurPagePanel {
    private static final int TAILLE_PAGE_HISTORIQUE = 10;
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final OffreService offreService;
    private final ProduitService produitService;
    private final DefaultTableModel modeleOffres = new DefaultTableModel(
            new String[]{"ID", "Produit", "État", "Stock physique", "Stock réservé", "Stock disponible", "Seuil d'alerte"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable tableauOffres = new JTable(modeleOffres);
    private final DefaultTableModel modeleMouvements = new DefaultTableModel(
            new String[]{"Date", "Type", "Quantité", "Motif"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable tableauMouvements = new JTable(modeleMouvements);
    private final JLabel etat = creerEtat("Chargement des stocks…");
    private final JLabel etatHistorique = creerEtat("Sélectionnez une offre pour voir son historique.");
    private final JLabel pageHistorique = creerEtat("Page 1");
    private final JButton precedent = new JButton("Précédent");
    private final JButton suivant = new JButton("Suivant");
    private final JButton ajuster = new JButton("Ajuster le stock");
    private final Map<Long, Offre> offresParId = new HashMap<>();
    private List<MouvementStock> mouvements = List.of();
    private Long offreHistoriqueId;
    private int page = 0;

    public StocksPanel(OffreService offreService, ProduitService produitService) {
        super("Stocks", "Ajustez les quantités et consultez les mouvements de stock.");
        this.offreService = offreService;
        this.produitService = produitService;

        JPanel contenu = new JPanel(new BorderLayout(0, 12));
        contenu.setOpaque(false);
        JPanel barreActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        barreActions.setOpaque(false);
        ajuster.setEnabled(false);
        ajuster.addActionListener(e -> ouvrirDialogueAjustement());
        JButton actualiser = new JButton("Actualiser");
        actualiser.addActionListener(e -> chargerOffres());
        barreActions.add(actualiser);
        barreActions.add(ajuster);

        configurerTableauOffres();
        tableauMouvements.setRowHeight(26);
        tableauMouvements.setFillsViewportHeight(true);
        tableauMouvements.getTableHeader().setReorderingAllowed(false);
        tableauOffres.getSelectionModel().addListSelectionListener(this::selectionOffreChangee);

        JPanel niveaux = new JPanel(new BorderLayout(0, 8));
        niveaux.setOpaque(false);
        niveaux.add(new JScrollPane(tableauOffres), BorderLayout.CENTER);
        niveaux.add(etat, BorderLayout.SOUTH);

        JPanel historique = new JPanel(new BorderLayout(0, 8));
        historique.setOpaque(false);
        JPanel pagination = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pagination.setOpaque(false);
        precedent.setEnabled(false);
        suivant.setEnabled(false);
        precedent.addActionListener(e -> afficherPageHistorique(page - 1));
        suivant.addActionListener(e -> afficherPageHistorique(page + 1));
        pagination.add(etatHistorique);
        pagination.add(precedent);
        pagination.add(pageHistorique);
        pagination.add(suivant);
        historique.add(new JScrollPane(tableauMouvements), BorderLayout.CENTER);
        historique.add(pagination, BorderLayout.SOUTH);

        JTabbedPane onglets = new JTabbedPane();
        onglets.addTab("Niveaux de stock", niveaux);
        onglets.addTab("Historique", historique);
        contenu.add(barreActions, BorderLayout.NORTH);
        contenu.add(onglets, BorderLayout.CENTER);
        definirContenu(contenu);
        chargerOffres();
    }

    private void configurerTableauOffres() {
        tableauOffres.setRowHeight(28);
        tableauOffres.setFillsViewportHeight(true);
        tableauOffres.setAutoCreateRowSorter(true);
        tableauOffres.getTableHeader().setReorderingAllowed(false);
        tableauOffres.removeColumn(tableauOffres.getColumnModel().getColumn(0));
        tableauOffres.setDefaultRenderer(Object.class, new javax.swing.table.DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                    boolean focus, int row, int column) {
                Component component = super.getTableCellRendererComponent(table, value, selected, focus, row, column);
                if (!selected) {
                    int modelRow = table.convertRowIndexToModel(row);
                    long seuil = ((Number) modeleOffres.getValueAt(modelRow, 6)).longValue();
                    long disponible = ((Number) modeleOffres.getValueAt(modelRow, 5)).longValue();
                    component.setBackground(seuil > 0 && disponible < seuil ? new Color(255, 225, 225) : Color.WHITE);
                    component.setForeground(TEXTE);
                }
                return component;
            }
        });
    }

    private void chargerOffres() {
        etat.setText("Chargement des stocks…");
        ajuster.setEnabled(false);
        new SwingWorker<DonneesStocks, Void>() {
            @Override protected DonneesStocks doInBackground() {
                return new DonneesStocks(offreService.listerMesOffres(), produitService.listerTous());
            }
            @Override protected void done() {
                try {
                    DonneesStocks donnees = get();
                    Map<Long, Produit> produits = new HashMap<>();
                    for (Produit produit : donnees.produits()) produits.put(produit.getId(), produit);
                    modeleOffres.setRowCount(0);
                    offresParId.clear();
                    for (Offre offre : donnees.offres()) {
                        offresParId.put(offre.getId(), offre);
                        Produit produit = produits.get(offre.getProduitId());
                        String nom = produit == null ? "Produit #" + offre.getProduitId() : produit.getNom();
                        modeleOffres.addRow(new Object[]{offre.getId(), nom, offre.getEtat(),
                                offre.getStockPhysique(), offre.getStockReserve(), offre.stockDisponible(),
                                offre.getSeuilAlerte()});
                    }
                    etat.setText(donnees.offres().isEmpty() ? "Aucune offre à afficher."
                            : donnees.offres().size() + " offre(s). Les lignes rouges sont sous le seuil d'alerte.");
                    if (!donnees.offres().isEmpty()) tableauOffres.setRowSelectionInterval(0, 0);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt(); etat.setText("Chargement interrompu.");
                } catch (ExecutionException e) {
                    etat.setText(messageErreur(e.getCause()));
                }
            }
        }.execute();
    }

    private void selectionOffreChangee(ListSelectionEvent evenement) {
        if (evenement.getValueIsAdjusting()) return;
        Offre offre = offreSelectionnee();
        ajuster.setEnabled(offre != null);
        if (offre == null) {
            offreHistoriqueId = null;
            mouvements = List.of();
            afficherPageHistorique(0);
            etatHistorique.setText("Sélectionnez une offre pour voir son historique.");
            return;
        }
        chargerHistorique(offre.getId());
    }

    private void chargerHistorique(Long idOffre) {
        offreHistoriqueId = idOffre;
        etatHistorique.setText("Chargement de l'historique…");
        modeleMouvements.setRowCount(0);
        precedent.setEnabled(false); suivant.setEnabled(false);
        new SwingWorker<List<MouvementStock>, Void>() {
            @Override protected List<MouvementStock> doInBackground() { return offreService.listerMouvements(idOffre); }
            @Override protected void done() {
                if (!idOffre.equals(offreHistoriqueId)) return;
                try {
                    mouvements = get();
                    afficherPageHistorique(0);
                    etatHistorique.setText(mouvements.isEmpty() ? "Aucun mouvement pour cette offre."
                            : mouvements.size() + " mouvement(s) chargés.");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt(); etatHistorique.setText("Chargement interrompu.");
                } catch (ExecutionException e) { etatHistorique.setText(messageErreur(e.getCause())); }
            }
        }.execute();
    }

    private void afficherPageHistorique(int nouvellePage) {
        int nombrePages = Math.max(1, (mouvements.size() + TAILLE_PAGE_HISTORIQUE - 1) / TAILLE_PAGE_HISTORIQUE);
        page = Math.max(0, Math.min(nouvellePage, nombrePages - 1));
        modeleMouvements.setRowCount(0);
        int debut = page * TAILLE_PAGE_HISTORIQUE;
        int fin = Math.min(debut + TAILLE_PAGE_HISTORIQUE, mouvements.size());
        for (int i = debut; i < fin; i++) {
            MouvementStock mouvement = mouvements.get(i);
            String date = mouvement.getDateMouvement() == null ? "—" : mouvement.getDateMouvement().format(FORMAT_DATE);
            modeleMouvements.addRow(new Object[]{date, mouvement.getType(), mouvement.getQuantite(), mouvement.getCommentaire()});
        }
        pageHistorique.setText("Page " + (page + 1) + " / " + nombrePages);
        precedent.setEnabled(page > 0);
        suivant.setEnabled(page + 1 < nombrePages);
    }

    private void ouvrirDialogueAjustement() {
        Offre offre = offreSelectionnee();
        if (offre == null) return;
        JDialog dialogue = new JDialog(SwingUtilities.getWindowAncestor(this), "Ajuster le stock", Dialog.ModalityType.APPLICATION_MODAL);
        JTextField stock = new JTextField(String.valueOf(offre.getStockPhysique()), 18);
        JTextField motif = new JTextField(24);
        JLabel erreurStock = erreurLabel();
        JLabel erreurMotif = erreurLabel();
        JPanel formulaire = new JPanel(new GridBagLayout());
        formulaire.setBorder(BorderFactory.createEmptyBorder(16, 18, 8, 18));
        ajouterChamp(formulaire, 0, "Nouveau stock physique :", stock, erreurStock);
        ajouterChamp(formulaire, 1, "Motif :", motif, erreurMotif);

        JButton annuler = new JButton("Annuler");
        JButton enregistrer = new JButton("Enregistrer");
        annuler.addActionListener(e -> dialogue.dispose());
        enregistrer.addActionListener(e -> {
            erreurStock.setText(" "); erreurMotif.setText(" ");
            int nouveauStock;
            try { nouveauStock = Integer.parseInt(stock.getText().trim()); }
            catch (NumberFormatException ex) { erreurStock.setText("Saisissez un nombre entier valide."); return; }
            if (nouveauStock < offre.getStockPhysique()
                    && JOptionPane.showConfirmDialog(dialogue,
                    "Le stock va diminuer. Confirmer cet ajustement ?", "Confirmer la baisse",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) return;
            String motifSaisi = motif.getText();
            enregistrer.setEnabled(false);
            new SwingWorker<Void, Void>() {
                @Override protected Void doInBackground() {
                    offreService.ajusterStock(offre.getId(), nouveauStock, motifSaisi);
                    return null;
                }
                @Override protected void done() {
                    enregistrer.setEnabled(true);
                    try {
                        get(); dialogue.dispose(); chargerOffres();
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt(); erreurStock.setText("Opération interrompue.");
                    } catch (ExecutionException ex) {
                        afficherErreurService(ex.getCause(), erreurStock, erreurMotif);
                        dialogue.pack();
                    }
                }
            }.execute();
        });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(annuler); actions.add(enregistrer);
        dialogue.add(formulaire, BorderLayout.CENTER); dialogue.add(actions, BorderLayout.SOUTH);
        sn.isep.marketplace.ui.Theme.appliquer(dialogue.getContentPane());
        dialogue.pack(); dialogue.setLocationRelativeTo(this);
        dialogue.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        dialogue.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { annuler.doClick(); }
        });
        dialogue.setVisible(true);
    }

    private Offre offreSelectionnee() {
        int ligneVue = tableauOffres.getSelectedRow();
        if (ligneVue < 0) return null;
        int ligneModele = tableauOffres.convertRowIndexToModel(ligneVue);
        return offresParId.get((Long) modeleOffres.getValueAt(ligneModele, 0));
    }

    private static void afficherErreurService(Throwable erreur, JLabel erreurStock, JLabel erreurMotif) {
        String message = messageErreur(erreur);
        String normalise = message.toLowerCase(java.util.Locale.ROOT);
        if (normalise.contains("motif")) erreurMotif.setText(message);
        else if (normalise.contains("stock") || normalise.contains("identique")) erreurStock.setText(message);
        else erreurStock.setText(message);
    }

    private static JLabel erreurLabel() {
        JLabel label = new JLabel(" ");
        label.setForeground(new Color(170, 40, 40));
        return label;
    }

    private static void ajouterChamp(JPanel panel, int ligne, String titre, JComponent champ, JLabel erreur) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.gridy = ligne * 2; c.insets = new Insets(4, 5, 2, 8); c.anchor = GridBagConstraints.WEST;
        panel.add(new JLabel(titre), c);
        c = new GridBagConstraints();
        c.gridx = 1; c.gridy = ligne * 2; c.insets = new Insets(4, 5, 2, 5); c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1;
        panel.add(champ, c);
        c = new GridBagConstraints();
        c.gridx = 1; c.gridy = ligne * 2 + 1; c.insets = new Insets(0, 5, 2, 5); c.anchor = GridBagConstraints.WEST;
        panel.add(erreur, c);
    }

    private static String messageErreur(Throwable erreur) {
        return erreur == null || erreur.getMessage() == null || erreur.getMessage().isBlank()
                ? "Une erreur est survenue pendant la gestion du stock." : erreur.getMessage();
    }

    private record DonneesStocks(List<Offre> offres, List<Produit> produits) { }
}
