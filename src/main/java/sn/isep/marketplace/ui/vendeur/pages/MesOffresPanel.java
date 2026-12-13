package sn.isep.marketplace.ui.vendeur.pages;

import sn.isep.marketplace.modele.EtatOffre;
import sn.isep.marketplace.modele.Offre;
import sn.isep.marketplace.service.OffreService;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MesOffresPanel extends VendeurPagePanel {
    private final OffreService offreService;
    private final DefaultTableModel modele = new DefaultTableModel(
            new String[]{"ID", "ID produit", "Prix", "État", "Stock disponible", "Seuil d'alerte", "Statut"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tableau = new JTable(modele);
    private final JLabel etat = creerEtat("Chargement des offres…");
    private final Map<Long, Offre> offresParId = new HashMap<>();

    public MesOffresPanel(OffreService offreService) {
        super("Mes offres", "Publiez et gérez les offres de votre boutique.");
        this.offreService = offreService;

        JPanel contenu = new JPanel(new BorderLayout(0, 12));
        contenu.setOpaque(false);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);

        JButton ajouter = new JButton("Publier une offre");
        JButton modifier = new JButton("Modifier le prix");
        JButton activer = new JButton("Activer");
        JButton desactiver = new JButton("Désactiver");
        JButton actualiser = new JButton("Actualiser");
        ajouter.addActionListener(e -> afficherFormulaireCreation());
        modifier.addActionListener(e -> modifierOffreSelectionnee());
        activer.addActionListener(e -> changerActivation(true));
        desactiver.addActionListener(e -> changerActivation(false));
        actualiser.addActionListener(e -> rechargerOffres());
        actions.add(ajouter);
        actions.add(modifier);
        actions.add(activer);
        actions.add(desactiver);
        actions.add(actualiser);

        tableau.setRowHeight(28);
        tableau.setFillsViewportHeight(true);
        tableau.setAutoCreateRowSorter(true);
        tableau.getTableHeader().setReorderingAllowed(false);
        tableau.removeColumn(tableau.getColumnModel().getColumn(0));

        contenu.add(actions, BorderLayout.NORTH);
        contenu.add(new JScrollPane(tableau), BorderLayout.CENTER);
        contenu.add(etat, BorderLayout.SOUTH);
        definirContenu(contenu);
        rechargerOffres();
    }

    private void afficherFormulaireCreation() {
        JTextField idProduit = new JTextField();
        JTextField prix = new JTextField();
        JTextField stock = new JTextField();
        JTextField seuil = new JTextField("0");
        JComboBox<EtatOffre> etatOffre = new JComboBox<>(EtatOffre.values());

        JPanel formulaire = new JPanel(new GridLayout(0, 2, 8, 8));
        formulaire.add(new JLabel("ID du produit (PhpMyAdmin) :"));
        formulaire.add(idProduit);
        formulaire.add(new JLabel("Prix (ex. 12500.00) :"));
        formulaire.add(prix);
        formulaire.add(new JLabel("Stock physique :"));
        formulaire.add(stock);
        formulaire.add(new JLabel("Seuil d'alerte :"));
        formulaire.add(seuil);
        formulaire.add(new JLabel("État :"));
        formulaire.add(etatOffre);

        int choix = JOptionPane.showConfirmDialog(this, formulaire, "Publier une offre",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choix != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            Long produitId = Long.parseLong(idProduit.getText().trim());
            BigDecimal prixSaisi = new BigDecimal(prix.getText().trim().replace(',', '.'));
            int stockSaisi = Integer.parseInt(stock.getText().trim());
            int seuilSaisi = Integer.parseInt(seuil.getText().trim());
            EtatOffre etatSaisi = (EtatOffre) etatOffre.getSelectedItem();

            // Le service retrouve et vérifie la boutique du vendeur connecté.
            Offre nouvelleOffre = new Offre(prixSaisi, stockSaisi, seuilSaisi,
                    etatSaisi, produitId, null);
            offreService.creer(nouvelleOffre);
            etat.setText("Offre créée.");
            rechargerOffres();
        } catch (NumberFormatException e) {
            afficherErreur("Saisissez un ID, un prix, un stock et un seuil au format valide.");
        } catch (RuntimeException e) {
            afficherErreur(messageErreur(e));
        }
    }

    private void modifierOffreSelectionnee() {
        Offre offre = offreSelectionnee();
        if (offre == null) {
            afficherErreur("Sélectionnez d'abord une offre.");
            return;
        }

        String valeur = JOptionPane.showInputDialog(this, "Nouveau prix :", offre.getPrix());
        if (valeur == null) {
            return;
        }
        try {
            BigDecimal nouveauPrix = new BigDecimal(valeur.trim().replace(',', '.'));
            Offre modification = new Offre(offre.getId(), nouveauPrix,
                    offre.getStockPhysique(), offre.getStockReserve(), offre.getSeuilAlerte(),
                    offre.getEtat(), offre.isActif(), offre.getVersion(), offre.getDateCreation(),
                    offre.getProduitId(), offre.getBoutiqueId());
            offreService.modifier(modification);
            etat.setText("Prix modifié.");
            rechargerOffres();
        } catch (NumberFormatException e) {
            afficherErreur("Saisissez un prix valide.");
        } catch (RuntimeException e) {
            afficherErreur(messageErreur(e));
        }
    }

    private void changerActivation(boolean activer) {
        Offre offre = offreSelectionnee();
        if (offre == null) {
            afficherErreur("Sélectionnez d'abord une offre.");
            return;
        }
        try {
            if (activer) {
                offreService.activer(offre.getId());
            } else {
                offreService.desactiver(offre.getId());
            }
            etat.setText(activer ? "Offre activée." : "Offre désactivée.");
            rechargerOffres();
        } catch (RuntimeException e) {
            afficherErreur(messageErreur(e));
        }
    }

    private Offre offreSelectionnee() {
        int ligneVue = tableau.getSelectedRow();
        if (ligneVue < 0) {
            return null;
        }
        int ligneModele = tableau.convertRowIndexToModel(ligneVue);
        Long id = (Long) modele.getValueAt(ligneModele, 0);
        return offresParId.get(id);
    }

    private void rechargerOffres() {
        try {
            List<Offre> offres = offreService.listerMesOffres();
            modele.setRowCount(0);
            offresParId.clear();
            for (Offre offre : offres) {
                offresParId.put(offre.getId(), offre);
                modele.addRow(new Object[]{offre.getId(), offre.getProduitId(), offre.getPrix(),
                        offre.getEtat(), offre.stockDisponible(), offre.getSeuilAlerte(),
                        offre.isActif() ? "Actif" : "Inactif"});
            }
            etat.setText(offres.isEmpty() ? "Aucune offre pour le moment." : offres.size() + " offre(s).");
        } catch (RuntimeException e) {
            modele.setRowCount(0);
            offresParId.clear();
            etat.setText(messageErreur(e));
        }
    }

    private void afficherErreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Gestion des offres", JOptionPane.ERROR_MESSAGE);
    }

    private static String messageErreur(RuntimeException e) {
        return e.getMessage() == null || e.getMessage().isBlank()
                ? "Une erreur est survenue pendant la gestion de l'offre."
                : e.getMessage();
    }
}
