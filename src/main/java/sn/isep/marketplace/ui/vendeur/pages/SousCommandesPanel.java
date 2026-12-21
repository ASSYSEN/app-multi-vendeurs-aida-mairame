package sn.isep.marketplace.ui.vendeur.pages;

import sn.isep.marketplace.modele.EvenementSuivi;
import sn.isep.marketplace.modele.FiltreSousCommandes;
import sn.isep.marketplace.modele.StatutSousCommande;
import sn.isep.marketplace.modele.SousCommandeVendeur;
import sn.isep.marketplace.service.CommandeService;
import sn.isep.marketplace.service.ExpeditionService;
import sn.isep.marketplace.util.FormateurMontant;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ExecutionException;

public class SousCommandesPanel extends VendeurPagePanel {
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Color TEXTE_SECONDAIRE = new Color(100, 113, 107);
    private final CommandeService commandeService;
    private final ExpeditionService expeditionService;
    private final DefaultTableModel modele = new DefaultTableModel(
            new String[]{"N° sous-commande", "N° commande", "Date", "Client", "Articles", "Livraison", "Montant", "Statut"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final DefaultTableModel modeleHistorique = new DefaultTableModel(
            new String[]{"Date", "Statut", "Description"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable tableau = new JTable(modele);
    private final JTable tableauHistorique = new JTable(modeleHistorique);
    private final JButton actualiser = new JButton("Actualiser");
    private final JButton preparer = new JButton("Démarrer la préparation");
    private final JButton expedier = new JButton("Expédier");
    private final JButton avancer = new JButton("Avancer le suivi (simulation)");
    private final JComboBox<FiltreSousCommandes> filtre = new JComboBox<>(FiltreSousCommandes.values());
    private final JLabel etat = new JLabel(" ");
    private final JLabel etatHistorique = new JLabel("Sélectionnez une sous-commande pour consulter son suivi.");
    private int generationChargement;
    private int generationHistorique;

    public SousCommandesPanel(CommandeService commandeService, ExpeditionService expeditionService) {
        super("Sous-commandes", "Préparez les commandes destinées à votre boutique et suivez leur expédition.");
        this.commandeService = commandeService;
        this.expeditionService = expeditionService;

        JPanel contenu = new JPanel(new BorderLayout(0, 10));
        contenu.setOpaque(false);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actualiser.addActionListener(e -> recharger());
        filtre.setSelectedItem(FiltreSousCommandes.A_TRAITER);
        filtre.addActionListener(e -> recharger());
        preparer.addActionListener(e -> demarrerPreparation());
        expedier.addActionListener(e -> ouvrirFormulaireExpedition());
        avancer.addActionListener(e -> avancerSuivi());
        preparer.setEnabled(false);
        expedier.setEnabled(false);
        avancer.setEnabled(false);
        actions.add(new JLabel("Afficher :"));
        actions.add(filtre);
        actions.add(actualiser);
        actions.add(preparer);
        actions.add(expedier);
        actions.add(avancer);

        tableau.setRowHeight(27);
        tableau.setFillsViewportHeight(true);
        tableau.setAutoCreateRowSorter(true);
        tableau.getTableHeader().setReorderingAllowed(false);
        tableau.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) selectionChangee();
        });
        tableauHistorique.setRowHeight(25);
        tableauHistorique.setFillsViewportHeight(true);
        tableauHistorique.getTableHeader().setReorderingAllowed(false);
        JPanel historique = new JPanel(new BorderLayout(0, 5));
        historique.setOpaque(false);
        historique.setBorder(BorderFactory.createTitledBorder("Historique du suivi"));
        etatHistorique.setForeground(TEXTE_SECONDAIRE);
        historique.add(new JScrollPane(tableauHistorique), BorderLayout.CENTER);
        historique.add(etatHistorique, BorderLayout.SOUTH);
        JSplitPane separation = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(tableau), historique);
        separation.setResizeWeight(0.58);
        separation.setBorder(null);

        etat.setForeground(TEXTE_SECONDAIRE);
        contenu.add(actions, BorderLayout.NORTH);
        contenu.add(separation, BorderLayout.CENTER);
        contenu.add(etat, BorderLayout.SOUTH);
        definirContenu(contenu);
    }

    public void recharger() {
        FiltreSousCommandes filtreSelectionne = (FiltreSousCommandes) filtre.getSelectedItem();
        int generation = ++generationChargement;
        actualiser.setEnabled(false);
        activerActionsSelonSelection(null);
        etat.setText("Chargement des sous-commandes…");
        new SwingWorker<List<SousCommandeVendeur>, Void>() {
            @Override protected List<SousCommandeVendeur> doInBackground() {
                return commandeService.listerMesSousCommandes(0, 50, filtreSelectionne);
            }

            @Override protected void done() {
                if (generation != generationChargement) return;
                actualiser.setEnabled(true);
                try {
                    List<SousCommandeVendeur> sousCommandes = get();
                    modele.setRowCount(0);
                    for (SousCommandeVendeur sousCommande : sousCommandes) {
                        String destination = sousCommande.destinataire() + " — "
                                + sousCommande.ville() + ", " + sousCommande.quartier();
                        modele.addRow(new Object[]{sousCommande.id(), sousCommande.idCommande(),
                                sousCommande.dateCreation().format(FORMAT_DATE), sousCommande.nomClient(),
                                sousCommande.articles(), destination,
                                FormateurMontant.formater(sousCommande.montant()),
                                sousCommande.statut()});
                    }
                    etat.setText(sousCommandes.isEmpty()
                            ? "Aucune sous-commande pour votre boutique."
                            : sousCommandes.size() + " sous-commande(s).");
                    viderHistorique("Sélectionnez une sous-commande pour consulter son suivi.");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    afficherErreur("Le chargement des sous-commandes a été interrompu.");
                } catch (ExecutionException e) { afficherErreur(messageErreur(e)); }
            }
        }.execute();
    }

    private void selectionChangee() {
        int ligne = tableau.getSelectedRow();
        if (ligne < 0) {
            activerActionsSelonSelection(null);
            viderHistorique("Sélectionnez une sous-commande pour consulter son suivi.");
            return;
        }
        int index = tableau.convertRowIndexToModel(ligne);
        Long id = (Long) modele.getValueAt(index, 0);
        StatutSousCommande statut = (StatutSousCommande) modele.getValueAt(index, 7);
        activerActionsSelonSelection(statut);
        rechargerHistorique(id);
    }

    private void activerActionsSelonSelection(StatutSousCommande statut) {
        preparer.setEnabled(statut == StatutSousCommande.PAYEE);
        expedier.setEnabled(statut == StatutSousCommande.EN_PREPARATION);
        avancer.setEnabled(statut == StatutSousCommande.EXPEDIEE);
    }

    private Long idSousCommandeSelectionnee() {
        int ligne = tableau.getSelectedRow();
        if (ligne < 0) return null;
        return (Long) modele.getValueAt(tableau.convertRowIndexToModel(ligne), 0);
    }

    private void demarrerPreparation() {
        Long id = idSousCommandeSelectionnee();
        if (id == null) return;
        lancerAction("Démarrage de la préparation…", () -> {
            expeditionService.demarrerPreparation(id);
            return null;
        }, "La préparation de la sous-commande a démarré.");
    }

    private void avancerSuivi() {
        Long id = idSousCommandeSelectionnee();
        if (id == null) return;
        lancerAction("Avancement du suivi…", () -> expeditionService.avancerSuivi(id),
                "Le suivi de la sous-commande a avancé d'une étape.");
    }

    private void lancerAction(String messageAttente, TacheAction tache, String messageSucces) {
        actualiser.setEnabled(false);
        activerActionsSelonSelection(null);
        etat.setText(messageAttente);
        new SwingWorker<Object, Void>() {
            @Override protected Object doInBackground() throws Exception { return tache.executer(); }
            @Override protected void done() {
                actualiser.setEnabled(true);
                try {
                    get();
                    etat.setText(messageSucces);
                    recharger();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    afficherErreur("L'action a été interrompue.");
                } catch (ExecutionException e) { afficherErreur(messageErreur(e)); }
            }
        }.execute();
    }

    private void ouvrirFormulaireExpedition() {
        Long id = idSousCommandeSelectionnee();
        if (id == null) return;
        JComboBox<String> choixTransporteur = new JComboBox<>(
                new String[]{"Teranga Express", "DHL", "Poste Sénégal", "Autre"});
        JTextField transporteurAutre = new JTextField(24);
        transporteurAutre.setVisible(false);
        JTextField numeroSuivi = new JTextField(24);
        JLabel erreurTransporteur = creerLabelErreur();
        JLabel erreurNumero = creerLabelErreur();
        JLabel erreurGenerale = creerLabelErreur();
        JPanel champTransporteur = new JPanel(new BorderLayout(0, 4));
        champTransporteur.setOpaque(false);
        champTransporteur.add(choixTransporteur, BorderLayout.NORTH);
        champTransporteur.add(transporteurAutre, BorderLayout.CENTER);
        champTransporteur.add(erreurTransporteur, BorderLayout.SOUTH);
        JButton generer = new JButton("Générer");
        JPanel champNumero = new JPanel(new BorderLayout(6, 2));
        champNumero.setOpaque(false);
        JPanel ligneNumero = new JPanel(new BorderLayout(6, 0));
        ligneNumero.setOpaque(false);
        ligneNumero.add(numeroSuivi, BorderLayout.CENTER);
        ligneNumero.add(generer, BorderLayout.EAST);
        champNumero.add(ligneNumero, BorderLayout.CENTER);
        champNumero.add(erreurNumero, BorderLayout.SOUTH);
        JPanel formulaire = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0; c.gridy = 0; formulaire.add(new JLabel("Transporteur :"), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1;
        formulaire.add(champTransporteur, c);
        c.gridx = 0; c.gridy = 1; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formulaire.add(new JLabel("Numéro de suivi :"), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1;
        formulaire.add(champNumero, c);
        c.gridx = 1; c.gridy = 2; formulaire.add(erreurGenerale, c);

        Window fenetre = SwingUtilities.getWindowAncestor(this);
        JDialog dialogue = new JDialog(fenetre, "Expédier la sous-commande", JDialog.ModalityType.APPLICATION_MODAL);
        JButton confirmer = new JButton("Confirmer l'expédition");
        confirmer.setEnabled(false);
        JButton annuler = new JButton("Annuler");
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        boutons.add(annuler);
        boutons.add(confirmer);
        choixTransporteur.addActionListener(e -> {
            transporteurAutre.setVisible("Autre".equals(choixTransporteur.getSelectedItem()));
            dialogue.pack();
        });
        generer.addActionListener(e -> genererNumeroSuivi(id, numeroSuivi, generer, confirmer, erreurGenerale));
        genererNumeroSuivi(id, numeroSuivi, generer, confirmer, erreurGenerale);
        annuler.addActionListener(e -> dialogue.dispose());
        confirmer.addActionListener(e -> {
            String nomTransporteur = "Autre".equals(choixTransporteur.getSelectedItem())
                    ? transporteurAutre.getText() : (String) choixTransporteur.getSelectedItem();
            int choix = JOptionPane.showConfirmDialog(dialogue,
                    "Confirmer l'expédition avec " + nomTransporteur.trim()
                            + " et le numéro " + numeroSuivi.getText().trim() + " ?",
                    "Confirmer l'expédition", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (choix != JOptionPane.YES_OPTION) return;
            erreurTransporteur.setText(" "); erreurNumero.setText(" "); erreurGenerale.setText(" ");
            confirmer.setEnabled(false);
            new SwingWorker<Void, Void>() {
                @Override protected Void doInBackground() {
                    expeditionService.expedier(id, nomTransporteur, numeroSuivi.getText());
                    return null;
                }
                @Override protected void done() {
                    confirmer.setEnabled(true);
                    try {
                        get();
                        dialogue.dispose();
                        JOptionPane.showMessageDialog(SousCommandesPanel.this,
                                "La sous-commande a été confiée au transporteur. Le suivi est démarré.",
                                "Expédition enregistrée", JOptionPane.INFORMATION_MESSAGE);
                        recharger();
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        erreurGenerale.setText("L'expédition a été interrompue.");
                    } catch (ExecutionException ex) {
                        afficherErreurDansFormulaire(messageErreur(ex), erreurTransporteur,
                                erreurNumero, erreurGenerale);
                    }
                }
            }.execute();
        });
        JPanel contenu = new JPanel(new BorderLayout(0, 10));
        contenu.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        contenu.add(formulaire, BorderLayout.CENTER);
        contenu.add(boutons, BorderLayout.SOUTH);
        dialogue.setContentPane(contenu);
        sn.isep.marketplace.ui.Theme.appliquer(contenu);
        dialogue.pack();
        dialogue.setLocationRelativeTo(this);
        dialogue.setVisible(true);
    }

    private void genererNumeroSuivi(Long idSousCommande, JTextField champNumero,
                                    JButton boutonGenerer, JButton confirmer, JLabel message) {
        boutonGenerer.setEnabled(false);
        confirmer.setEnabled(false);
        champNumero.setEnabled(false);
        message.setText("Génération du numéro de suivi…");
        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() {
                return expeditionService.genererNumeroSuivi(idSousCommande);
            }
            @Override protected void done() {
                champNumero.setEnabled(true);
                boutonGenerer.setEnabled(true);
                try {
                    champNumero.setText(get());
                    message.setText(" ");
                    confirmer.setEnabled(true);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    message.setText("La génération du numéro a été interrompue.");
                    confirmer.setEnabled(false);
                } catch (ExecutionException e) {
                    message.setText(messageErreur(e));
                    confirmer.setEnabled(false);
                }
            }
        }.execute();
    }

    private void rechargerHistorique(Long idSousCommande) {
        int generation = ++generationHistorique;
        viderHistorique("Chargement de l'historique du suivi…");
        new SwingWorker<List<EvenementSuivi>, Void>() {
            @Override protected List<EvenementSuivi> doInBackground() {
                return expeditionService.listerHistoriqueVendeur(idSousCommande);
            }
            @Override protected void done() {
                if (generation != generationHistorique || !idSousCommande.equals(idSousCommandeSelectionnee())) return;
                try {
                    List<EvenementSuivi> evenements = get();
                    modeleHistorique.setRowCount(0);
                    for (EvenementSuivi evenement : evenements) {
                        modeleHistorique.addRow(new Object[]{evenement.getDateHeure().format(FORMAT_DATE),
                                evenement.getStatut(), evenement.getDescription()});
                    }
                    etatHistorique.setText(evenements.isEmpty()
                            ? "Aucun événement de suivi pour le moment."
                            : evenements.size() + " événement(s).");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    etatHistorique.setText("Le chargement du suivi a été interrompu.");
                } catch (ExecutionException e) { etatHistorique.setText(messageErreur(e)); }
            }
        }.execute();
    }

    private static JLabel creerLabelErreur() {
        JLabel label = new JLabel(" ");
        label.setForeground(new Color(176, 45, 45));
        return label;
    }

    private static void afficherErreurDansFormulaire(String message, JLabel transporteur,
                                                      JLabel numero, JLabel generale) {
        String minuscule = message.toLowerCase(java.util.Locale.ROOT);
        if (minuscule.contains("transporteur")) transporteur.setText(message);
        else if (minuscule.contains("suivi")) numero.setText(message);
        else generale.setText(message);
    }

    private void viderHistorique(String message) {
        modeleHistorique.setRowCount(0);
        etatHistorique.setText(message);
    }

    private void afficherErreur(String message) {
        etat.setText(message);
    }

    private static String messageErreur(ExecutionException e) {
        Throwable cause = e.getCause();
        return cause != null && cause.getMessage() != null && !cause.getMessage().isBlank()
                ? cause.getMessage() : "Une erreur est survenue. Réessayez.";
    }

    @FunctionalInterface
    private interface TacheAction { Object executer() throws Exception; }
}
