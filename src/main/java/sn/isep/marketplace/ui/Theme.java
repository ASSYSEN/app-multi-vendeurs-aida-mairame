package sn.isep.marketplace.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.JTextArea;
import javax.swing.JComboBox;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Insets;
import java.awt.BorderLayout;
import java.awt.Container;

/** Charte visuelle standard Swing de l'application. */
public final class Theme {
    public static final Color FOND = new Color(246, 248, 247);
    public static final Color SURFACE = Color.WHITE;
    public static final Color TEXTE = new Color(38, 49, 45);
    public static final Color TEXTE_SECONDAIRE = new Color(100, 113, 107);
    public static final Color VERT = new Color(35, 132, 96);
    public static final Color VERT_FONCE = new Color(22, 91, 70);
    public static final Color VERT_CLAIR = new Color(229, 242, 235);
    public static final Color BORDURE_VERTE = new Color(181, 213, 196);
    public static final Color ROUGE = new Color(180, 50, 50);
    public static final Color BORDURE = new Color(226, 233, 229);
    public static final Color SELECTION = new Color(225, 239, 232);
    public static final Font POLICE_STANDARD = new Font("SansSerif", Font.PLAIN, 14);
    public static final Font POLICE_TITRE = new Font("SansSerif", Font.BOLD, 25);
    public static final Insets MARGE_CARTE = new Insets(18, 20, 18, 20);
    public static final int ESPACEMENT = 12;

    private Theme() { }

    static {
        UIManager.put("Button.font", POLICE_STANDARD.deriveFont(Font.BOLD, 13f));
        UIManager.put("Button.background", SURFACE);
        UIManager.put("Button.foreground", TEXTE);
        UIManager.put("OptionPane.buttonFont", POLICE_STANDARD.deriveFont(Font.BOLD, 13f));
        UIManager.put("OptionPane.buttonBackground", SURFACE);
        UIManager.put("OptionPane.buttonForeground", TEXTE);
        UIManager.put("OptionPane.messageFont", POLICE_STANDARD);
        UIManager.put("TextField.font", POLICE_STANDARD);
        UIManager.put("TextField.background", SURFACE);
    }

    /** Applique récursivement la charte aux composants Swing déjà construits. */
    public static void appliquer(java.awt.Component composant) {
        if (composant instanceof JTable tableau) {
            styliserTableau(tableau);
        } else if (composant instanceof JButton bouton) {
            String texte = bouton.getText() == null ? "" : bouton.getText().toLowerCase(java.util.Locale.ROOT);
            JButton style;
            if (texte.contains("supprimer") || texte.contains("désactiver") || texte.contains("retirer")) {
                style = boutonDanger(bouton.getText());
            } else if (texte.contains("ajouter") || texte.contains("nouvelle") || texte.contains("créer")
                    || texte.contains("enregistrer") || texte.contains("confirmer") || texte.contains("commander")
                    || texte.equals("payer") || texte.equals("activer") || texte.contains("imprimer")) {
                style = boutonPrincipal(bouton.getText());
            } else {
                style = boutonSecondaire(bouton.getText());
            }
            String texteSimple = java.text.Normalizer.normalize(texte, java.text.Normalizer.Form.NFD)
                    .replaceAll("\\p{M}+", "");
            if (texteSimple.contains("ajouter au panier") || texteSimple.contains("ouvrir une boutique")) {
                style = boutonPrincipal(bouton.getText());
            } else if (texteSimple.contains("deconnecter")) {
                style = boutonDanger(bouton.getText());
            }
            bouton.setFont(style.getFont());
            bouton.setForeground(style.getForeground());
            bouton.setBackground(style.getBackground());
            bouton.setOpaque(true);
            bouton.setFocusPainted(false);
            bouton.setBorder(style.getBorder());
        } else if (composant instanceof JTextField champ) {
            champ.setFont(POLICE_STANDARD);
            champ.setForeground(TEXTE);
            champ.setBackground(SURFACE);
            champ.setCaretColor(VERT_FONCE);
            champ.setBorder(champTexte().getBorder());
        } else if (composant instanceof JTextArea zone) {
            zone.setFont(POLICE_STANDARD);
            zone.setForeground(TEXTE);
            zone.setBackground(SURFACE);
            zone.setCaretColor(VERT_FONCE);
        } else if (composant instanceof JComboBox<?> liste) {
            liste.setFont(POLICE_STANDARD);
            liste.setForeground(TEXTE);
            liste.setBackground(SURFACE);
        }
        if (composant instanceof Container conteneur) {
            for (java.awt.Component enfant : conteneur.getComponents()) appliquer(enfant);
        }
    }

    public static void styliserTableau(JTable tableau) {
        tableau.setFont(POLICE_STANDARD);
        tableau.setForeground(TEXTE);
        tableau.setBackground(SURFACE);
        tableau.setSelectionBackground(SELECTION);
        tableau.setSelectionForeground(TEXTE);
        tableau.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableau.setRowHeight(32);
        tableau.setFillsViewportHeight(true);
        tableau.setShowVerticalLines(false);
        tableau.setShowHorizontalLines(true);
        tableau.setGridColor(new Color(235, 239, 237));
        tableau.setIntercellSpacing(new java.awt.Dimension(8, 1));
        tableau.setAutoCreateRowSorter(true);
        tableau.setRowMargin(4);
        TableCellRenderer rendu = tableau.getDefaultRenderer(Object.class);
        if (!(rendu instanceof RenduCelluleTheme)) {
            tableau.setDefaultRenderer(Object.class, new RenduCelluleTheme(rendu));
        }

        JTableHeader entete = tableau.getTableHeader();
        entete.setReorderingAllowed(false);
        entete.setFont(POLICE_STANDARD.deriveFont(Font.BOLD));
        entete.setForeground(TEXTE_SECONDAIRE);
        entete.setBackground(new Color(241, 245, 243));
        entete.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDURE));
        entete.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean selected, boolean focused, int row, int column) {
                super.getTableCellRendererComponent(table, value, selected, focused, row, column);
                String nom = value == null ? "" : value.toString().toLowerCase(java.util.Locale.ROOT);
                setHorizontalAlignment(estNumerique(nom) ? SwingConstants.RIGHT : SwingConstants.LEFT);
                return this;
            }
        });
    }

    private static boolean estNumerique(String nomColonne) {
        return nomColonne.contains("prix") || nomColonne.contains("montant") || nomColonne.contains("stock")
                || nomColonne.contains("seuil") || nomColonne.contains("quantit") || nomColonne.contains("commission")
                || nomColonne.contains("total") || nomColonne.equals("id") || nomColonne.startsWith("n°");
    }

    private static final class RenduCelluleTheme implements TableCellRenderer {
        private final TableCellRenderer delegue;

        private RenduCelluleTheme(TableCellRenderer delegue) { this.delegue = delegue; }

        @Override public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            Component composant = delegue.getTableCellRendererComponent(
                    table, value, selected, focused, row, column);
            if (composant instanceof javax.swing.JComponent swing) {
                swing.setToolTipText(value == null ? null : value.toString());
            }
            if (composant instanceof DefaultTableCellRenderer cellule) {
                int colonneModele = table.convertColumnIndexToModel(column);
                String nomColonne = table.getModel().getColumnName(colonneModele)
                        .toLowerCase(java.util.Locale.ROOT);
                boolean numerique = value instanceof Number || estNumerique(nomColonne);
                cellule.setHorizontalAlignment(numerique ? SwingConstants.RIGHT : SwingConstants.LEFT);
            }
            return composant;
        }
    }

    public static JButton boutonPrincipal(String texte) {
        return styliserBouton(texte, VERT_FONCE, Color.WHITE, BORDURE);
    }

    public static JButton boutonSecondaire(String texte) {
        return styliserBouton(texte, VERT_CLAIR, VERT_FONCE, BORDURE_VERTE);
    }

    public static JButton boutonDanger(String texte) {
        return styliserBouton(texte, ROUGE, Color.WHITE, ROUGE);
    }

    public static JTextField champTexte() {
        JTextField champ = new JTextField(20);
        champ.setFont(POLICE_STANDARD);
        champ.setForeground(TEXTE);
        champ.setBackground(SURFACE);
        champ.setCaretColor(VERT_FONCE);
        champ.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDURE), BorderFactory.createEmptyBorder(7, 9, 7, 9)));
        return champ;
    }

    public static JLabel titre(String texte) {
        JLabel titre = new JLabel(texte);
        titre.setFont(POLICE_TITRE);
        titre.setForeground(TEXTE);
        return titre;
    }

    public static JPanel carte() {
        JPanel carte = new JPanel(new BorderLayout(0, ESPACEMENT));
        carte.setBackground(SURFACE);
        carte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDURE),
                BorderFactory.createEmptyBorder(MARGE_CARTE.top, MARGE_CARTE.left,
                        MARGE_CARTE.bottom, MARGE_CARTE.right)));
        return carte;
    }

    /** Couleur stable du bandeau d'une carte, choisie selon la catégorie ou le nom. */
    public static Color couleurBandeau(Long categorieId, String nomProduit) {
        Color[] palette = {
                new Color(37, 91, 126), new Color(72, 78, 133), new Color(38, 105, 98),
                new Color(125, 76, 104), new Color(93, 94, 59), new Color(58, 91, 113)
        };
        int cle = categorieId == null ? (nomProduit == null ? 0 : nomProduit.toLowerCase(java.util.Locale.ROOT).hashCode())
                : categorieId.hashCode();
        return palette[Math.floorMod(cle, palette.length)];
    }

    private static JButton styliserBouton(String texte, Color fond, Color texteCouleur, Color bordure) {
        JButton bouton = new JButton(texte);
        bouton.setFont(POLICE_STANDARD.deriveFont(Font.BOLD, 13f));
        bouton.setForeground(texteCouleur);
        bouton.setBackground(fond);
        bouton.setOpaque(true);
        bouton.setFocusPainted(false);
        bouton.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(bordure),
                BorderFactory.createEmptyBorder(9, 16, 9, 16)));
        bouton.setRolloverEnabled(true);
        return bouton;
    }
}
