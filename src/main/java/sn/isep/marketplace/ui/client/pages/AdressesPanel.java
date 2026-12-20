package sn.isep.marketplace.ui.client.pages;

import sn.isep.marketplace.modele.AdresseLivraison;
import sn.isep.marketplace.service.AdresseLivraisonService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.concurrent.ExecutionException;

public class AdressesPanel extends JPanel {
    private final AdresseLivraisonService service;
    private final DefaultTableModel modele = new DefaultTableModel(
            new String[]{"Ville", "Quartier", "Indications", "Par défaut"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable tableau = new JTable(modele);
    private final JLabel etat = new JLabel(" ");
    private List<AdresseLivraison> adresses = List.of();
    private boolean occupé;

    public AdressesPanel(AdresseLivraisonService service) {
        super(new BorderLayout(0, 14));
        this.service = service;
        setBackground(new Color(246, 248, 247));
        setBorder(BorderFactory.createEmptyBorder(30, 32, 30, 32));
        JLabel titre = new JLabel("Mes adresses");
        titre.setForeground(new Color(38, 49, 45)); titre.setFont(new Font("SansSerif", Font.BOLD, 25));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0)); actions.setOpaque(false);
        JButton ajouter = new JButton("Ajouter");
        JButton modifier = new JButton("Modifier");
        JButton supprimer = new JButton("Supprimer");
        JButton defaut = new JButton("Définir par défaut");
        JButton actualiser = new JButton("Actualiser");
        ajouter.addActionListener(e -> ouvrirFormulaire(null));
        modifier.addActionListener(e -> { AdresseLivraison a = selectionnee(); if (a != null) ouvrirFormulaire(a); });
        supprimer.addActionListener(e -> supprimer());
        defaut.addActionListener(e -> definirParDefaut());
        actualiser.addActionListener(e -> recharger());
        actions.add(ajouter); actions.add(modifier); actions.add(supprimer); actions.add(defaut); actions.add(actualiser);
        JPanel haut = new JPanel(new BorderLayout(0, 12)); haut.setOpaque(false);
        haut.add(titre, BorderLayout.NORTH); haut.add(actions, BorderLayout.SOUTH);
        tableau.setRowHeight(28); tableau.setFillsViewportHeight(true);
        tableau.getTableHeader().setReorderingAllowed(false);
        etat.setForeground(new Color(100, 113, 107));
        add(haut, BorderLayout.NORTH); add(new JScrollPane(tableau), BorderLayout.CENTER); add(etat, BorderLayout.SOUTH);
        recharger();
    }

    private void recharger() {
        lancer("Chargement de vos adresses…", service::listerParUtilisateur, resultat -> {
            adresses = resultat; modele.setRowCount(0);
            for (AdresseLivraison a : adresses) modele.addRow(new Object[]{a.getVille(), a.getQuartier(),
                    a.getIndications() == null ? "" : a.getIndications(), a.isParDefaut() ? "Oui" : "Non"});
            etat.setText(adresses.isEmpty() ? "Vous n'avez pas encore d'adresse de livraison." : adresses.size() + " adresse(s).");
        });
    }
    private AdresseLivraison selectionnee() {
        int ligne = tableau.getSelectedRow();
        if (ligne < 0) { erreur("Sélectionnez une adresse."); return null; }
        return adresses.get(tableau.convertRowIndexToModel(ligne));
    }
    private void ouvrirFormulaire(AdresseLivraison adresse) {
        new AdresseLivraisonDialog(SwingUtilities.getWindowAncestor(this), service, adresse, a -> recharger()).setVisible(true);
    }
    private void supprimer() {
        AdresseLivraison a = selectionnee(); if (a == null) return;
        if (JOptionPane.showConfirmDialog(this, "Supprimer cette adresse de livraison ?", "Confirmer la suppression",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) return;
        lancer("Suppression de l'adresse…", () -> { service.supprimer(a.getId()); return null; }, ignored -> recharger());
    }
    private void definirParDefaut() {
        AdresseLivraison a = selectionnee(); if (a == null || a.isParDefaut()) return;
        lancer("Mise à jour de l'adresse par défaut…", () -> {
            a.setParDefaut(true); service.modifier(a); return null;
        }, ignored -> recharger());
    }
    private <T> void lancer(String message, java.util.concurrent.Callable<T> operation,
                            java.util.function.Consumer<T> succes) {
        if (occupé) return;
        occupé = true; etat.setText(message);
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return operation.call(); }
            @Override protected void done() {
                occupé = false;
                try { succes.accept(get()); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); erreur("Opération interrompue."); }
                catch (ExecutionException e) { erreur(messageErreur(e.getCause())); }
            }
        }.execute();
    }
    private void erreur(String message) { etat.setText(message); }
    private static String messageErreur(Throwable e) {
        return e == null || e.getMessage() == null || e.getMessage().isBlank()
                ? "Une erreur est survenue." : e.getMessage();
    }
}
