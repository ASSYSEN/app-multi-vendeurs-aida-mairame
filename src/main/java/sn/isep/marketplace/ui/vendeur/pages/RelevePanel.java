package sn.isep.marketplace.ui.vendeur.pages;

import sn.isep.marketplace.modele.LigneReleve;
import sn.isep.marketplace.modele.ReleveVendeur;
import sn.isep.marketplace.service.ReleveService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

public class RelevePanel extends VendeurPagePanel {
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter FORMAT_DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final NumberFormat FORMAT_NOMBRE = NumberFormat.getIntegerInstance(Locale.FRANCE);

    private final ReleveService releveService;
    private final JTextField dateDebut = new JTextField(10);
    private final JTextField dateFin = new JTextField(10);
    private final JLabel erreurDebut = creerEtat(" ");
    private final JLabel erreurFin = creerEtat(" ");
    private final JLabel etat = creerEtat("Choisissez une période puis générez le relevé.");
    private final JButton generer = new JButton("Générer le relevé");
    private final JButton imprimer = new JButton("Imprimer");
    private final DefaultTableModel modele = new DefaultTableModel(new String[]{
            "Date de paiement", "N° commande", "Produit", "Quantité", "Prix unitaire",
            "Sous-total", "Taux", "Commission", "Net vendeur"
    }, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
        @Override public Class<?> getColumnClass(int columnIndex) {
            return switch (columnIndex) {
                case 0 -> LocalDateTime.class;
                case 1, 3 -> Long.class;
                case 4, 5, 6, 7, 8 -> BigDecimal.class;
                default -> String.class;
            };
        }
    };
    private final JTable tableau = new JTable(modele);
    private final JLabel totalBrut = new JLabel("0 FCFA");
    private final JLabel totalCommission = new JLabel("0 FCFA");
    private final JLabel totalNet = new JLabel("0 FCFA");
    private ReleveVendeur releveAffiche;

    public RelevePanel(ReleveService releveService) {
        super("Relevé", "Consultez le chiffre d’affaires et les reversements sur une période.");
        this.releveService = releveService;

        LocalDate aujourdHui = LocalDate.now();
        dateDebut.setText(aujourdHui.withDayOfMonth(1).format(FORMAT_DATE));
        dateFin.setText(aujourdHui.format(FORMAT_DATE));

        JPanel contenu = new JPanel(new BorderLayout(0, 14));
        contenu.setOpaque(false);
        JPanel filtres = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filtres.setOpaque(false);
        filtres.add(new JLabel("Du"));
        filtres.add(dateDebut);
        filtres.add(erreurDebut);
        filtres.add(new JLabel("Au"));
        filtres.add(dateFin);
        filtres.add(erreurFin);
        filtres.add(generer);
        imprimer.setEnabled(false);
        imprimer.addActionListener(e -> ouvrirApercu());
        filtres.add(imprimer);
        generer.addActionListener(e -> genererReleve());

        configurerTableau();
        JPanel tableauPanel = new JPanel(new BorderLayout(0, 6));
        tableauPanel.setOpaque(false);
        tableauPanel.add(new JScrollPane(tableau), BorderLayout.CENTER);
        tableauPanel.add(etat, BorderLayout.SOUTH);

        JPanel totaux = new JPanel(new GridLayout(1, 3, 12, 0));
        totaux.setOpaque(false);
        totaux.add(creerCarte("Chiffre d'affaires brut", totalBrut));
        totaux.add(creerCarte("Commissions", totalCommission));
        totaux.add(creerCarte("Net à reverser", totalNet));

        JPanel centre = new JPanel(new BorderLayout(0, 12));
        centre.setOpaque(false);
        centre.add(tableauPanel, BorderLayout.CENTER);
        centre.add(totaux, BorderLayout.SOUTH);
        contenu.add(filtres, BorderLayout.NORTH);
        contenu.add(centre, BorderLayout.CENTER);
        definirContenu(contenu);
    }

    private void configurerTableau() {
        tableau.setRowHeight(28);
        tableau.setFillsViewportHeight(true);
        tableau.setAutoCreateRowSorter(true);
        tableau.getTableHeader().setReorderingAllowed(false);
        DefaultTableCellRenderer rendu = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                    boolean focus, int row, int column) {
                Object affiche = value;
                if (value instanceof LocalDateTime date) affiche = date.format(FORMAT_DATE_HEURE);
                else if (value instanceof BigDecimal montant) affiche = formaterMontant(montant);
                return super.getTableCellRendererComponent(table, affiche, selected, focus, row, column);
            }
        };
        for (int colonne : new int[]{0, 4, 5, 7, 8}) tableau.getColumnModel().getColumn(colonne).setCellRenderer(rendu);
        tableau.getColumnModel().getColumn(6).setCellRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                    boolean focus, int row, int column) {
                String affiche = value instanceof BigDecimal taux ? taux.stripTrailingZeros().toPlainString() + " %" : "";
                return super.getTableCellRendererComponent(table, affiche, selected, focus, row, column);
            }
        });
        TableRowSorter<DefaultTableModel> trieur = new TableRowSorter<>(modele);
        tableau.setRowSorter(trieur);
        trieur.setComparator(6, (a, b) -> ((BigDecimal) a).compareTo((BigDecimal) b));
    }

    private void genererReleve() {
        erreurDebut.setText(" ");
        erreurFin.setText(" ");
        LocalDate debut;
        LocalDate fin;
        try {
            debut = LocalDate.parse(dateDebut.getText().trim(), FORMAT_DATE);
        } catch (DateTimeParseException e) {
            erreurDebut.setText("Date invalide (jj/mm/aaaa).");
            return;
        }
        try {
            fin = LocalDate.parse(dateFin.getText().trim(), FORMAT_DATE);
        } catch (DateTimeParseException e) {
            erreurFin.setText("Date invalide (jj/mm/aaaa).");
            return;
        }
        generer.setEnabled(false);
        etat.setText("Génération du relevé…");
        new SwingWorker<ReleveVendeur, Void>() {
            @Override protected ReleveVendeur doInBackground() { return releveService.genererReleve(debut, fin); }
            @Override protected void done() {
                generer.setEnabled(true);
                try {
                    afficherReleve(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    etat.setText("Génération interrompue.");
                } catch (ExecutionException e) {
                    afficherErreurService(e.getCause());
                }
            }
        }.execute();
    }

    private void afficherReleve(ReleveVendeur releve) {
        releveAffiche = releve;
        imprimer.setEnabled(true);
        modele.setRowCount(0);
        for (LigneReleve ligne : releve.lignes()) {
            modele.addRow(new Object[]{ligne.datePaiement(), ligne.idCommande(), ligne.nomProduit(),
                    ligne.quantite(), ligne.prixUnitaire(), ligne.montantBrut(),
                    ligne.tauxCommission().multiply(new BigDecimal("100")), ligne.montantCommission(),
                    ligne.montantNetVendeur()});
        }
        totalBrut.setText(formaterMontant(releve.chiffreAffairesBrut()));
        totalCommission.setText(formaterMontant(releve.commissions()));
        totalNet.setText(formaterMontant(releve.netAReverser()));
        etat.setText(releve.lignes().isEmpty() ? "Aucune vente sur cette période"
                : releve.lignes().size() + " ligne(s) de vente.");
    }

    private void ouvrirApercu() {
        if (releveAffiche == null) return;
        new DocumentReleve(releveAffiche).ouvrirApercu(this);
    }

    private void afficherErreurService(Throwable erreur) {
        String message = erreur == null || erreur.getMessage() == null
                ? "Impossible de générer le relevé." : erreur.getMessage();
        String minuscule = message.toLowerCase(Locale.ROOT);
        if (minuscule.contains("antérieure ou égale")) {
            erreurDebut.setText(message);
            erreurFin.setText(message);
        } else if (minuscule.contains("date de début") || minuscule.contains("dates de début")) {
            erreurDebut.setText(message);
        } else if (minuscule.contains("date de fin")) {
            erreurFin.setText(message);
        } else {
            etat.setText(message);
        }
    }

    private static String formaterMontant(BigDecimal montant) {
        return FORMAT_NOMBRE.format(montant.setScale(0, java.math.RoundingMode.HALF_UP)) + " FCFA";
    }

    private static JPanel creerCarte(String titre, JLabel valeur) {
        JPanel carte = new JPanel(new BorderLayout(0, 12));
        carte.setBackground(Color.WHITE);
        carte.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(226, 233, 229)),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        JLabel labelTitre = new JLabel(titre);
        labelTitre.setForeground(TEXTE_SECONDAIRE);
        valeur.setForeground(new Color(35, 132, 96));
        valeur.setFont(valeur.getFont().deriveFont(java.awt.Font.BOLD, 22f));
        carte.add(labelTitre, BorderLayout.NORTH);
        carte.add(valeur, BorderLayout.CENTER);
        return carte;
    }
}
