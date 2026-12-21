package sn.isep.marketplace.ui.admin.pages;

import sn.isep.marketplace.modele.Categorie;
import sn.isep.marketplace.service.CategorieService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

/** Interface de consultation et de gestion des catégories du catalogue. */
public class CategoriesPanel extends AdminPagePanel {
    private final CategorieService service;
    private final List<Categorie> categories = new ArrayList<>();
    private final DefaultTableModel modele = new DefaultTableModel(
            new String[]{"Nom", "Description", "Commission", "Catégorie parente"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tableau = new JTable(modele);
    private final JLabel etat = new JLabel(" ");
    private final JButton ajouter = new JButton("Ajouter");
    private final JButton modifier = new JButton("Modifier");
    private final JButton supprimer = new JButton("Supprimer");
    private final JButton actualiser = new JButton("Actualiser");

    public CategoriesPanel(CategorieService service) {
        super("Catégories", "Consultez et gérez les catégories du catalogue.");
        this.service = service;

        tableau.setRowHeight(28);
        tableau.setFillsViewportHeight(true);
        tableau.setAutoCreateRowSorter(true);
        tableau.getTableHeader().setReorderingAllowed(false);
        tableau.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tableau.getSelectionModel().addListSelectionListener(e -> actualiserActions());

        JPanel barreActions = new JPanel(new BorderLayout(10, 0));
        barreActions.setOpaque(false);
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        boutons.setOpaque(false);
        boutons.add(ajouter);
        boutons.add(modifier);
        boutons.add(supprimer);
        boutons.add(actualiser);
        etat.setForeground(TEXTE_SECONDAIRE);
        etat.setFont(new Font("SansSerif", Font.PLAIN, 13));
        barreActions.add(boutons, BorderLayout.WEST);
        barreActions.add(etat, BorderLayout.CENTER);

        JPanel contenu = new JPanel(new BorderLayout(0, 12));
        contenu.setOpaque(false);
        contenu.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        contenu.add(barreActions, BorderLayout.NORTH);
        contenu.add(new JScrollPane(tableau), BorderLayout.CENTER);
        definirContenu(contenu);

        ajouter.addActionListener(e -> ouvrirFormulaire(null));
        modifier.addActionListener(e -> ouvrirFormulaire(categorieSelectionnee()));
        supprimer.addActionListener(e -> confirmerSuppression());
        actualiser.addActionListener(e -> chargerCategories());
        actualiserActions();
        chargerCategories();
    }

    private void chargerCategories() {
        definirBoutons(false);
        etat.setText("Chargement des catégories…");
        new SwingWorker<List<Categorie>, Void>() {
            @Override
            protected List<Categorie> doInBackground() {
                return service.listerToutes();
            }

            @Override
            protected void done() {
                try {
                    categories.clear();
                    categories.addAll(get());
                    remplirTableau();
                    etat.setText(categories.isEmpty()
                            ? "Aucune catégorie enregistrée."
                            : categories.size() + " catégorie(s).");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    etat.setText("Le chargement des catégories a été interrompu.");
                } catch (ExecutionException e) {
                    afficherErreur(e.getCause());
                }
                definirBoutons(true);
            }
        }.execute();
    }

    private void remplirTableau() {
        modele.setRowCount(0);
        for (Categorie categorie : categories) {
            modele.addRow(new Object[]{
                    categorie.getNom(),
                    categorie.getDescription(),
                    formaterTaux(categorie.getTauxCommission()),
                    nomParent(categorie.getParentId())
            });
        }
    }

    private void ouvrirFormulaire(Categorie existante) {
        JTextField nom = new JTextField(existante == null ? "" : existante.getNom(), 24);
        JTextField description = new JTextField(existante == null || existante.getDescription() == null
                ? "" : existante.getDescription(), 24);
        JTextField taux = new JTextField(existante == null || existante.getTauxCommission() == null
                ? "" : formaterPourcentage(existante.getTauxCommission()), 24);
        JComboBox<OptionParent> parent = new JComboBox<>();
        parent.addItem(new OptionParent(null, "Aucune (catégorie racine)"));
        for (Categorie categorie : categories) {
            if (existante == null || !categorie.getId().equals(existante.getId())) {
                parent.addItem(new OptionParent(categorie.getId(), categorie.getNom()));
            }
        }
        if (existante != null && existante.getParentId() != null) {
            for (int i = 0; i < parent.getItemCount(); i++) {
                if (existante.getParentId().equals(parent.getItemAt(i).id)) {
                    parent.setSelectedIndex(i);
                    break;
                }
            }
        }

        JPanel formulaire = new JPanel(new java.awt.GridLayout(0, 2, 8, 10));
        formulaire.add(new JLabel("Nom :"));
        formulaire.add(nom);
        formulaire.add(new JLabel("Description :"));
        formulaire.add(description);
        formulaire.add(new JLabel("Commission (%) — vide = taux par défaut (10 %) :"));
        formulaire.add(taux);
        formulaire.add(new JLabel("Catégorie parente :"));
        formulaire.add(parent);
        sn.isep.marketplace.ui.Theme.appliquer(formulaire);

        String titre = existante == null ? "Ajouter une catégorie" : "Modifier une catégorie";
        int choix = JOptionPane.showConfirmDialog(
                this, formulaire, titre, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choix != JOptionPane.OK_OPTION) {
            return;
        }

        BigDecimal commission;
        try {
            String valeurTaux = taux.getText().trim().replace(',', '.');
            if (valeurTaux.isEmpty()) {
                commission = null;
            } else {
                BigDecimal pourcentage = new BigDecimal(valeurTaux);
                if (pourcentage.compareTo(BigDecimal.ZERO) < 0
                        || pourcentage.compareTo(BigDecimal.valueOf(100)) > 0
                        || pourcentage.stripTrailingZeros().scale() > 2) {
                    throw new NumberFormatException("Pourcentage hors limites");
                }
                commission = pourcentage.divide(BigDecimal.valueOf(100), 4, RoundingMode.UNNECESSARY);
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                    "Saisissez un pourcentage entre 0 et 100 avec au plus 2 décimales, par exemple 30 pour 30 %.",
                    "Taux invalide", JOptionPane.ERROR_MESSAGE);
            return;
        } catch (ArithmeticException e) {
            JOptionPane.showMessageDialog(this,
                    "Le pourcentage doit avoir au plus 2 décimales.",
                    "Taux invalide", JOptionPane.ERROR_MESSAGE);
            return;
        }

        OptionParent option = (OptionParent) parent.getSelectedItem();
        Long parentId = option == null ? null : option.id;
        Categorie categorie = existante == null
                ? new Categorie(nom.getText(), description.getText(), commission, parentId)
                : new Categorie(existante.getId(), nom.getText(), description.getText(), commission, parentId);

        executerAction(existante == null ? "Catégorie ajoutée." : "Catégorie modifiée.", () -> {
            if (existante == null) {
                service.creer(categorie);
            } else {
                service.modifier(categorie);
            }
        });
    }

    private void confirmerSuppression() {
        Categorie categorie = categorieSelectionnee();
        if (categorie == null) {
            return;
        }
        int choix = JOptionPane.showConfirmDialog(
                this,
                "Supprimer la catégorie « " + categorie.getNom() + " » ?",
                "Confirmer la suppression",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (choix == JOptionPane.YES_OPTION) {
            executerAction("Catégorie supprimée.", () -> service.supprimer(categorie.getId()));
        }
    }

    private void executerAction(String messageSucces, Runnable action) {
        definirBoutons(false);
        etat.setText("Enregistrement en cours…");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                action.run();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    etat.setText(messageSucces);
                    chargerCategories();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    etat.setText("L’opération a été interrompue.");
                    definirBoutons(true);
                } catch (ExecutionException e) {
                    afficherErreur(e.getCause());
                    definirBoutons(true);
                }
            }
        }.execute();
    }

    private void afficherErreur(Throwable erreur) {
        String message = erreur == null || erreur.getMessage() == null
                ? "Une erreur est survenue pendant l’opération."
                : erreur.getMessage();
        etat.setText(message);
        JOptionPane.showMessageDialog(this, message, "Gestion des catégories", JOptionPane.ERROR_MESSAGE);
    }

    private Categorie categorieSelectionnee() {
        int ligneVue = tableau.getSelectedRow();
        if (ligneVue < 0) {
            return null;
        }
        int ligneModele = tableau.convertRowIndexToModel(ligneVue);
        // Les lignes du tableau sont ajoutées dans le même ordre que la liste chargée.
        // On convertit d'abord l'index visible en index du modèle pour gérer le tri du tableau.
        return ligneModele >= 0 && ligneModele < categories.size()
                ? categories.get(ligneModele)
                : null;
    }

    private String nomParent(Long parentId) {
        if (parentId == null) {
            return "—";
        }
        return categories.stream()
                .filter(categorie -> categorie.getId().equals(parentId))
                .map(Categorie::getNom)
                .findFirst()
                .orElse("(introuvable)");
    }

    private void actualiserActions() {
        boolean selection = tableau.getSelectedRow() >= 0;
        modifier.setEnabled(selection);
        supprimer.setEnabled(selection);
    }

    private void definirBoutons(boolean actif) {
        ajouter.setEnabled(actif);
        modifier.setEnabled(actif && tableau.getSelectedRow() >= 0);
        supprimer.setEnabled(actif && tableau.getSelectedRow() >= 0);
        actualiser.setEnabled(actif);
    }

    private static String formaterTaux(BigDecimal taux) {
        return taux == null
                ? "Taux par défaut (10 %)"
                : formaterPourcentage(taux) + " %";
    }

    private static String formaterPourcentage(BigDecimal taux) {
        return taux.movePointRight(2).stripTrailingZeros().toPlainString().replace('.', ',');
    }

    private static final class OptionParent {
        private final Long id;
        private final String nom;

        private OptionParent(Long id, String nom) {
            this.id = id;
            this.nom = nom;
        }

        @Override
        public String toString() {
            return nom;
        }
    }
}
