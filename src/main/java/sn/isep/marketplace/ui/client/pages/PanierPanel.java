package sn.isep.marketplace.ui.client.pages;

import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.Commande;
import sn.isep.marketplace.modele.LignePanier;
import sn.isep.marketplace.modele.Offre;
import sn.isep.marketplace.modele.Panier;
import sn.isep.marketplace.modele.Produit;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.modele.AdresseLivraison;
import sn.isep.marketplace.service.AdresseLivraisonService;
import sn.isep.marketplace.service.BoutiqueServiceTemporaire;
import sn.isep.marketplace.service.CommandeService;
import sn.isep.marketplace.service.OffreService;
import sn.isep.marketplace.service.PanierService;
import sn.isep.marketplace.service.ProduitService;
import sn.isep.marketplace.service.UtilisateurSession;
import sn.isep.marketplace.util.FormateurMontant;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JComboBox;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

public class PanierPanel extends JPanel {
    private final PanierService panierService;
    private final CommandeService commandeService;
    private final OffreService offreService;
    private final ProduitService produitService;
    private final BoutiqueServiceTemporaire boutiqueService;
    private final AdresseLivraisonService adresseLivraisonService;
    private final DefaultTableModel modele = new DefaultTableModel(
            new String[]{"ID offre", "Produit", "Boutique", "Prix unitaire", "Quantité", "Sous-total"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tableau = new JTable(modele);
    private final JLabel etat = new JLabel(" ");
    private final JLabel total = new JLabel("Total : 0 FCFA");
    private final Map<Long, Offre> offresParId = new HashMap<>();

    public PanierPanel(PanierService panierService, CommandeService commandeService,
                       OffreService offreService, ProduitService produitService,
                       BoutiqueServiceTemporaire boutiqueService,
                       AdresseLivraisonService adresseLivraisonService) {
        super(new BorderLayout(0, 14));
        this.panierService = panierService;
        this.commandeService = commandeService;
        this.offreService = offreService;
        this.produitService = produitService;
        this.boutiqueService = boutiqueService;
        this.adresseLivraisonService = adresseLivraisonService;
        setBackground(new Color(246, 248, 247));
        setBorder(BorderFactory.createEmptyBorder(30, 32, 30, 32));

        JLabel titre = new JLabel("Mon panier");
        titre.setForeground(new Color(38, 49, 45));
        titre.setFont(new Font("SansSerif", Font.BOLD, 25));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        JButton modifier = new JButton("Modifier la quantité");
        JButton retirer = new JButton("Retirer");
        JButton vider = new JButton("Vider le panier");
        JButton commander = new JButton("Commander");
        JButton actualiser = new JButton("Actualiser");
        modifier.addActionListener(e -> modifierQuantite());
        retirer.addActionListener(e -> retirerOffre());
        vider.addActionListener(e -> viderPanier());
        commander.addActionListener(e -> afficherFormulaireCommande());
        actualiser.addActionListener(e -> recharger());
        actions.add(modifier);
        actions.add(retirer);
        actions.add(vider);
        actions.add(commander);
        actions.add(actualiser);

        tableau.setRowHeight(28);
        tableau.setFillsViewportHeight(true);
        tableau.setAutoCreateRowSorter(true);
        tableau.getTableHeader().setReorderingAllowed(false);
        tableau.removeColumn(tableau.getColumnModel().getColumn(0));
        DefaultTableCellRenderer montantRenderer = new DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object valeur) {
                if (valeur instanceof BigDecimal montant) {
                    setText(FormateurMontant.formater(montant));
                } else {
                    super.setValue(valeur);
                }
            }
        };
        tableau.getColumnModel().getColumn(2).setCellRenderer(montantRenderer);
        tableau.getColumnModel().getColumn(4).setCellRenderer(montantRenderer);

        JPanel entete = new JPanel(new BorderLayout(0, 10));
        entete.setOpaque(false);
        entete.add(titre, BorderLayout.NORTH);
        entete.add(actions, BorderLayout.SOUTH);
        JPanel pied = new JPanel(new BorderLayout());
        pied.setOpaque(false);
        etat.setForeground(new Color(100, 113, 107));
        total.setFont(new Font("SansSerif", Font.BOLD, 17));
        total.setForeground(new Color(35, 132, 96));
        pied.add(etat, BorderLayout.WEST);
        pied.add(total, BorderLayout.EAST);

        add(entete, BorderLayout.NORTH);
        add(new JScrollPane(tableau), BorderLayout.CENTER);
        add(pied, BorderLayout.SOUTH);
        recharger();
    }

    private void recharger() {
        modele.setRowCount(0);
        offresParId.clear();
        BigDecimal montantTotal = BigDecimal.ZERO;
        try {
            Panier panier = panierService.obtenirPanier();
            List<Produit> produits = produitService.listerTous();
            Map<Long, Produit> produitsParId = new HashMap<>();
            for (Produit produit : produits) {
                produitsParId.put(produit.getId(), produit);
            }
            Map<Long, String> boutiquesParId = new HashMap<>();

            for (LignePanier ligne : panier.getLignes()) {
                Offre offre = offreService.trouverParId(ligne.getIdOffre())
                        .orElseThrow(() -> new IllegalStateException("Une offre du panier est introuvable."));
                offresParId.put(offre.getId(), offre);
                Produit produit = produitsParId.get(offre.getProduitId());
                String nomProduit = produit == null ? "Produit " + offre.getProduitId() : produit.getNom();
                String nomBoutique = boutiquesParId.get(offre.getBoutiqueId());
                if (nomBoutique == null) {
                    Boutique boutique = boutiqueService.trouverParId(offre.getBoutiqueId()).orElse(null);
                    nomBoutique = boutique == null ? "Boutique" : boutique.getNom();
                    boutiquesParId.put(offre.getBoutiqueId(), nomBoutique);
                }
                BigDecimal sousTotal = offre.getPrix().multiply(BigDecimal.valueOf(ligne.getQuantite()));
                montantTotal = montantTotal.add(sousTotal);
                modele.addRow(new Object[]{offre.getId(), nomProduit, nomBoutique,
                        offre.getPrix(), ligne.getQuantite(), sousTotal});
            }
            total.setText("Total : " + FormateurMontant.formater(montantTotal));
            etat.setText(panier.estVide() ? "Votre panier est vide." : panier.getLignes().size() + " article(s) dans le panier.");
        } catch (RuntimeException e) {
            total.setText("Total : 0 FCFA");
            etat.setText(messageErreur(e));
        }
    }

    private void modifierQuantite() {
        Offre offre = offreSelectionnee();
        if (offre == null) {
            afficherErreur("Sélectionnez une ligne du panier.");
            return;
        }
        String saisie = JOptionPane.showInputDialog(this, "Nouvelle quantité :", "1");
        if (saisie == null) {
            return;
        }
        try {
            panierService.modifierQuantite(offre.getId(), Integer.parseInt(saisie.trim()));
            recharger();
        } catch (NumberFormatException e) {
            afficherErreur("Saisissez une quantité entière positive.");
        } catch (RuntimeException e) {
            afficherErreur(messageErreur(e));
        }
    }

    private void retirerOffre() {
        Offre offre = offreSelectionnee();
        if (offre == null) {
            afficherErreur("Sélectionnez une ligne du panier.");
            return;
        }
        try {
            panierService.retirerOffre(offre.getId());
            recharger();
        } catch (RuntimeException e) {
            afficherErreur(messageErreur(e));
        }
    }

    private void viderPanier() {
        try {
            panierService.vider();
            recharger();
        } catch (RuntimeException e) {
            afficherErreur(messageErreur(e));
        }
    }

    private void afficherFormulaireCommande() {
        etat.setText("Chargement des adresses de livraison…");
        new SwingWorker<CommandePreparation, Void>() {
            @Override protected CommandePreparation doInBackground() {
                return new CommandePreparation(panierService.obtenirPanier(),
                        adresseLivraisonService.listerParUtilisateur());
            }
            @Override protected void done() {
                try {
                    CommandePreparation preparation = get();
                    if (preparation.panier().estVide()) afficherErreur("Ajoutez d'abord des offres à votre panier.");
                    else afficherDialogueCommande(preparation.adresses());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt(); afficherErreur("Chargement interrompu.");
                } catch (ExecutionException e) { afficherErreur(messageErreur(e.getCause() instanceof RuntimeException r
                        ? r : new RuntimeException(e.getCause()))); }
            }
        }.execute();
    }

    private void afficherDialogueCommande(List<AdresseLivraison> adresses) {
        Utilisateur client = UtilisateurSession.getUtilisateurConnecte().orElse(null);
        JTextField destinataire = new JTextField(client == null ? "" : client.getNom());
        JComboBox<AdresseLivraison> choixAdresse = new JComboBox<>(adresses.toArray(AdresseLivraison[]::new));
        choixAdresse.setRenderer((liste, adresse, index, selection, focus) -> {
            JLabel label = new JLabel(adresse == null ? "" : adresse.getVille() + " — " + adresse.getQuartier()
                    + (adresse.isParDefaut() ? " (par défaut)" : ""));
            if (selection) { label.setOpaque(true); label.setBackground(liste.getSelectionBackground());
                label.setForeground(liste.getSelectionForeground()); }
            return label;
        });
        adresses.stream().filter(AdresseLivraison::isParDefaut).findFirst().ifPresent(choixAdresse::setSelectedItem);
        JLabel messageAdresse = new JLabel(adresses.isEmpty()
                ? "Vous n'avez aucune adresse. Ajoutez-en une pour continuer." : " ");
        JButton nouvelleAdresse = new JButton("Nouvelle adresse");
        nouvelleAdresse.addActionListener(e -> new AdresseLivraisonDialog(
                SwingUtilities.getWindowAncestor(this), adresseLivraisonService, null, adresse -> {
                    ((javax.swing.DefaultComboBoxModel<AdresseLivraison>) choixAdresse.getModel()).addElement(adresse);
                    choixAdresse.setSelectedItem(adresse);
                    messageAdresse.setText(" ");
                }).setVisible(true));
        JPanel selectionAdresse = new JPanel(new BorderLayout(6, 0));
        selectionAdresse.add(choixAdresse, BorderLayout.CENTER);
        selectionAdresse.add(nouvelleAdresse, BorderLayout.EAST);
        JPanel formulaire = new JPanel(new GridLayout(0, 1, 6, 6));
        formulaire.add(new JLabel("Nom du destinataire :")); formulaire.add(destinataire);
        formulaire.add(new JLabel("Adresse de livraison :")); formulaire.add(selectionAdresse);
        formulaire.add(messageAdresse);
        sn.isep.marketplace.ui.Theme.appliquer(formulaire);
        while (true) {
            int choix = JOptionPane.showConfirmDialog(this, formulaire, "Adresse de livraison",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choix != JOptionPane.OK_OPTION) return;
            AdresseLivraison adresse = (AdresseLivraison) choixAdresse.getSelectedItem();
            if (adresse == null) { messageAdresse.setText("Ajoutez puis sélectionnez une adresse pour continuer."); continue; }
            commander(destinataire.getText(), adresse);
            return;
        }
    }

    private void commander(String destinataire, AdresseLivraison adresse) {
        etat.setText("Enregistrement de la commande…");
        new SwingWorker<Commande, Void>() {
            @Override protected Commande doInBackground() {
                return commandeService.commanderDepuisPanier(destinataire, adresse.getVille(),
                        adresse.getQuartier(), adresse.getIndications());
            }
            @Override protected void done() {
                try {
                    Commande commande = get();
                    JOptionPane.showMessageDialog(PanierPanel.this,
                            "Commande n° " + commande.getId() + " créée. Elle expire le "
                                    + commande.getDateExpiration().toString().replace('T', ' ') + ".\nTotal : "
                                    + FormateurMontant.formater(commande.getMontantTotal()),
                            "Commande créée", JOptionPane.INFORMATION_MESSAGE);
                    recharger();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt(); afficherErreur("Création de la commande interrompue.");
                } catch (ExecutionException e) { afficherErreur(messageErreur(e.getCause() instanceof RuntimeException r
                        ? r : new RuntimeException(e.getCause()))); }
            }
        }.execute();
    }

    private record CommandePreparation(Panier panier, List<AdresseLivraison> adresses) { }
    private Offre offreSelectionnee() {
        int ligneVue = tableau.getSelectedRow();
        if (ligneVue < 0) {
            return null;
        }
        int ligneModele = tableau.convertRowIndexToModel(ligneVue);
        Long idOffre = (Long) modele.getValueAt(ligneModele, 0);
        return offresParId.get(idOffre);
    }

    private void afficherErreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Panier", JOptionPane.ERROR_MESSAGE);
    }

    private static String messageErreur(RuntimeException e) {
        return e.getMessage() == null || e.getMessage().isBlank()
                ? "Une erreur est survenue pendant le traitement du panier."
                : e.getMessage();
    }
}
