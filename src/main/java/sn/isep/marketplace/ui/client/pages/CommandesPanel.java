package sn.isep.marketplace.ui.client.pages;

import sn.isep.marketplace.modele.Commande;
import sn.isep.marketplace.modele.MethodePaiement;
import sn.isep.marketplace.modele.Paiement;
import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.LigneCommande;
import sn.isep.marketplace.modele.Offre;
import sn.isep.marketplace.modele.Produit;
import sn.isep.marketplace.modele.EvenementSuivi;
import sn.isep.marketplace.modele.SousCommande;
import sn.isep.marketplace.modele.StatutCommande;
import sn.isep.marketplace.modele.StatutPaiement;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.BoutiqueServiceTemporaire;
import sn.isep.marketplace.service.CommandeService;
import sn.isep.marketplace.service.ExpeditionService;
import sn.isep.marketplace.service.PaiementService;
import sn.isep.marketplace.service.OffreService;
import sn.isep.marketplace.service.ProduitService;
import sn.isep.marketplace.util.FormateurMontant;
import sn.isep.marketplace.service.UtilisateurSession;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTabbedPane;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ExecutionException;

public class CommandesPanel extends JPanel {
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final CommandeService commandeService;
    private final PaiementService paiementService;
    private final BoutiqueServiceTemporaire boutiqueService;
    private final ExpeditionService expeditionService;
    private final OffreService offreService;
    private final ProduitService produitService;
    private final DefaultTableModel modele = new DefaultTableModel(
            new String[]{"ID", "Date", "Échéance", "Statut", "Montant"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable tableau = new JTable(modele);
    private final JButton payer = new JButton("Payer");
    private final JButton suivre = new JButton("Suivi du colis");
    private final JButton imprimerFacture = new JButton("Imprimer la facture");
    private final JButton actualiser = new JButton("Actualiser");
    private final JLabel etat = new JLabel(" ");

    public CommandesPanel(CommandeService commandeService, PaiementService paiementService,
                          BoutiqueServiceTemporaire boutiqueService, ExpeditionService expeditionService,
                          OffreService offreService, ProduitService produitService) {
        super(new BorderLayout(0, 12));
        this.commandeService = commandeService;
        this.paiementService = paiementService;
        this.boutiqueService = boutiqueService;
        this.expeditionService = expeditionService;
        this.offreService = offreService;
        this.produitService = produitService;
        setBackground(new Color(246, 248, 247));
        setBorder(BorderFactory.createEmptyBorder(30, 32, 30, 32));

        JLabel titre = new JLabel("Mes commandes");
        titre.setForeground(new Color(38, 49, 45));
        titre.setFont(new Font("SansSerif", Font.BOLD, 25));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actualiser.addActionListener(e -> recharger());
        payer.setForeground(Color.WHITE);
        payer.setBackground(new Color(35, 132, 96));
        payer.setEnabled(false);
        payer.addActionListener(e -> confirmerPaiement());
        suivre.setEnabled(false);
        suivre.addActionListener(e -> afficherSuivi());
        imprimerFacture.setEnabled(false);
        imprimerFacture.addActionListener(e -> chargerFacture());
        actions.add(actualiser);
        actions.add(suivre);
        actions.add(imprimerFacture);
        actions.add(payer);
        JPanel entete = new JPanel(new BorderLayout());
        entete.setOpaque(false);
        entete.add(titre, BorderLayout.WEST);
        entete.add(actions, BorderLayout.EAST);

        tableau.setRowHeight(28);
        tableau.setFillsViewportHeight(true);
        tableau.setAutoCreateRowSorter(true);
        tableau.getTableHeader().setReorderingAllowed(false);
        tableau.removeColumn(tableau.getColumnModel().getColumn(0));
        tableau.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                actualiserEtatPaiement();
                suivre.setEnabled(commandeSelectionnee() != null);
                actualiserEtatFacture();
            }
        });
        etat.setForeground(new Color(100, 113, 107));
        add(entete, BorderLayout.NORTH);
        add(new JScrollPane(tableau), BorderLayout.CENTER);
        add(etat, BorderLayout.SOUTH);
        new Timer(1000, e -> actualiserEtatPaiement()).start();
        recharger();
    }

    private void recharger() {
        actualiser.setEnabled(false);
        payer.setEnabled(false);
        suivre.setEnabled(false);
        imprimerFacture.setEnabled(false);
        etat.setText("Chargement des commandes…");
        new SwingWorker<List<Commande>, Void>() {
            @Override protected List<Commande> doInBackground() { return commandeService.listerMesCommandes(0, 50); }
            @Override protected void done() {
                actualiser.setEnabled(true);
                try {
                    List<Commande> commandes = get();
                    modele.setRowCount(0);
                    for (Commande commande : commandes) {
                        modele.addRow(new Object[]{commande, formaterDate(commande.getDateCreation()),
                                formaterDate(commande.getDateExpiration()), commande.getStatut(),
                                FormateurMontant.formater(commande.getMontantTotal())});
                    }
                    etat.setText(commandes.isEmpty() ? "Vous n'avez pas encore passé de commande."
                            : commandes.size() + " commande(s).");
                    actualiserEtatPaiement();
                    actualiserEtatFacture();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    afficherErreur("Le chargement des commandes a été interrompu.");
                } catch (ExecutionException e) { afficherErreur(messageErreur(e)); }
            }
        }.execute();
    }

    private void actualiserEtatPaiement() {
        Commande commande = commandeSelectionnee();
        payer.setEnabled(commande != null && paiementService != null
                && commande.getStatut() == StatutCommande.EN_ATTENTE
                && commande.getDateExpiration().isAfter(LocalDateTime.now()));
    }

    private void actualiserEtatFacture() {
        Commande commande = commandeSelectionnee();
        imprimerFacture.setEnabled(commande != null && estPayeeOuApres(commande));
    }

    private static boolean estPayeeOuApres(Commande commande) {
        return commande.getStatut() == StatutCommande.PAYEE || commande.getStatut() == StatutCommande.LIVREE;
    }

    private void chargerFacture() {
        Commande selection = commandeSelectionnee();
        if (selection == null || !estPayeeOuApres(selection)) return;
        imprimerFacture.setEnabled(false);
        etat.setText("Préparation de la facture…");
        Utilisateur client = UtilisateurSession.getUtilisateurConnecte().orElse(null);
        String nomClient = client == null ? "Client" : client.getNom();
        new SwingWorker<DocumentFacture, Void>() {
            @Override protected DocumentFacture doInBackground() {
                Commande commande = commandeService.trouverMaCommande(selection.getId());
                java.util.ArrayList<DocumentFacture.Ligne> lignes = new java.util.ArrayList<>();
                for (SousCommande sousCommande : commande.getSousCommandes()) {
                    Boutique boutique = boutiqueService.trouverParId(sousCommande.getIdBoutique()).orElse(null);
                    String nomBoutique = boutique == null ? "Boutique " + sousCommande.getIdBoutique() : boutique.getNom();
                    for (LigneCommande ligne : sousCommande.getLignes()) {
                        Offre offre = offreService.trouverParId(ligne.getIdOffre()).orElse(null);
                        Produit produit = offre == null ? null : produitService.trouverParId(offre.getProduitId()).orElse(null);
                        String nomProduit = produit == null ? "Produit " + (offre == null ? ligne.getIdOffre() : offre.getProduitId())
                                : produit.getNom();
                        lignes.add(new DocumentFacture.Ligne(nomBoutique, nomProduit, ligne.getQuantite(),
                                ligne.getPrixUnitaire(), ligne.calculerSousTotal()));
                    }
                }
                return new DocumentFacture(commande, nomClient, lignes);
            }

            @Override protected void done() {
                actualiserEtatFacture();
                try {
                    get().ouvrirApercu(CommandesPanel.this);
                    etat.setText(" ");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    afficherErreur("La préparation de la facture a été interrompue.");
                } catch (ExecutionException e) {
                    afficherErreur(messageErreur(e));
                }
            }
        }.execute();
    }

    private Commande commandeSelectionnee() {
        int ligne = tableau.getSelectedRow();
        if (ligne < 0) return null;
        int ligneModele = tableau.convertRowIndexToModel(ligne);
        return (Commande) modele.getValueAt(ligneModele, 0);
    }

    private void confirmerPaiement() {
        Commande commande = commandeSelectionnee();
        if (commande == null) return;
        JComboBox<MethodePaiement> methode = new JComboBox<>(MethodePaiement.values());
        JPanel contenu = new JPanel(new BorderLayout(0, 10));
        contenu.add(new JLabel("Confirmer le paiement de " + FormateurMontant.formater(commande.getMontantTotal()) + " ?"), BorderLayout.NORTH);
        contenu.add(methode, BorderLayout.CENTER);
        int choix = JOptionPane.showConfirmDialog(this, contenu, "Confirmer le paiement",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choix != JOptionPane.OK_OPTION) return;
        payer.setEnabled(false);
        actualiser.setEnabled(false);
        etat.setText("Paiement en cours…");
        new SwingWorker<Paiement, Void>() {
            @Override protected Paiement doInBackground() {
                return paiementService.payer(commande.getId(), (MethodePaiement) methode.getSelectedItem());
            }
            @Override protected void done() {
                actualiser.setEnabled(true);
                try {
                    Paiement resultat = get();
                    if (resultat.getStatut() == StatutPaiement.ACCEPTE) {
                        JOptionPane.showMessageDialog(CommandesPanel.this,
                                "Commande payée. Référence : " + resultat.getReferenceTransaction(),
                                "Paiement confirmé", JOptionPane.INFORMATION_MESSAGE);
                        recharger();
                    } else {
                        afficherErreur("Le paiement a été refusé. Vous pouvez réessayer.");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    afficherErreur("Le paiement a été interrompu.");
                } catch (ExecutionException e) { afficherErreur(messageErreur(e)); }
                actualiserEtatPaiement();
            }
        }.execute();
    }

    private void afficherSuivi() {
        Commande selection = commandeSelectionnee();
        if (selection == null) return;
        suivre.setEnabled(false);
        etat.setText("Chargement du suivi des colis…");
        new SwingWorker<List<SuiviSousCommande>, Void>() {
            @Override protected List<SuiviSousCommande> doInBackground() {
                Commande commande = commandeService.trouverMaCommande(selection.getId());
                java.util.ArrayList<SuiviSousCommande> suivis = new java.util.ArrayList<>();
                for (SousCommande sousCommande : commande.getSousCommandes()) {
                    Boutique boutique = boutiqueService.trouverParId(sousCommande.getIdBoutique()).orElse(null);
                    List<EvenementSuivi> evenements = expeditionService.listerHistoriqueClient(sousCommande.getId());
                    suivis.add(new SuiviSousCommande(sousCommande,
                            boutique == null ? "Boutique " + sousCommande.getIdBoutique() : boutique.getNom(),
                            evenements));
                }
                return suivis;
            }

            @Override protected void done() {
                suivre.setEnabled(commandeSelectionnee() != null);
                try {
                    afficherHistorique(selection.getId(), get());
                    etat.setText(" ");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    afficherErreur("Le chargement du suivi a été interrompu.");
                } catch (ExecutionException e) {
                    afficherErreur(messageErreur(e));
                }
            }
        }.execute();
    }

    private void afficherHistorique(Long idCommande, List<SuiviSousCommande> suivis) {
        if (suivis.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Cette commande ne contient aucune sous-commande.",
                    "Suivi du colis", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        JTabbedPane onglets = new JTabbedPane();
        for (SuiviSousCommande suivi : suivis) {
            JPanel contenu = new JPanel(new BorderLayout(0, 8));
            contenu.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
            contenu.add(new JLabel("Statut : " + suivi.sousCommande().getStatut()), BorderLayout.NORTH);
            if (suivi.evenements().isEmpty()) {
                contenu.add(new JLabel("Aucun événement de suivi pour le moment."), BorderLayout.CENTER);
            } else {
                DefaultTableModel modeleSuivi = new DefaultTableModel(
                        new String[]{"Date", "Statut", "Description"}, 0) {
                    @Override public boolean isCellEditable(int row, int column) { return false; }
                };
                for (EvenementSuivi evenement : suivi.evenements()) {
                    modeleSuivi.addRow(new Object[]{formaterDate(evenement.getDateHeure()),
                            evenement.getStatut(), evenement.getDescription()});
                }
                JTable tableauSuivi = new JTable(modeleSuivi);
                tableauSuivi.setRowHeight(26);
                tableauSuivi.getTableHeader().setReorderingAllowed(false);
                contenu.add(new JScrollPane(tableauSuivi), BorderLayout.CENTER);
            }
            onglets.addTab(suivi.nomBoutique(), contenu);
        }
        onglets.setPreferredSize(new java.awt.Dimension(720, Math.min(420, 150 + suivis.stream()
                .mapToInt(s -> s.evenements().size()).max().orElse(0) * 32)));
        sn.isep.marketplace.ui.Theme.appliquer(onglets);
        JOptionPane.showMessageDialog(this, onglets, "Suivi du colis — commande "
                + idCommande, JOptionPane.PLAIN_MESSAGE);
    }

    private record SuiviSousCommande(SousCommande sousCommande, String nomBoutique,
                                     List<EvenementSuivi> evenements) { }

    private static String formaterDate(LocalDateTime date) {
        return date == null ? "—" : date.format(FORMAT_DATE);
    }

    private static String messageErreur(ExecutionException e) {
        Throwable cause = e.getCause();
        return cause != null && cause.getMessage() != null && !cause.getMessage().isBlank()
                ? cause.getMessage() : "Une erreur est survenue. Réessayez.";
    }

    private void afficherErreur(String message) {
        etat.setText(message);
        JOptionPane.showMessageDialog(this, message, "Mes commandes", JOptionPane.ERROR_MESSAGE);
    }
}
