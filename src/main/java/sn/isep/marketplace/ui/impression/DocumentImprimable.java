package sn.isep.marketplace.ui.impression;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.awt.print.PrinterException;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Base commune des documents d'impression et de leur aperçu Swing. */
public abstract class DocumentImprimable extends JPanel {
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final JEditorPane contenu = new JEditorPane("text/html", "");

    protected DocumentImprimable(String titre, String numero, LocalDate date, String informationsHtml,
                                 String tableauHtml, String totauxHtml) {
        super(new BorderLayout());
        contenu.setEditable(false);
        contenu.setFont(new Font("SansSerif", Font.PLAIN, 12));
        contenu.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));
        contenu.setText(construireHtml(titre, numero, date, informationsHtml, tableauHtml, totauxHtml));
        contenu.setCaretPosition(0);
        add(new JScrollPane(contenu), BorderLayout.CENTER);
        setPreferredSize(new Dimension(980, 640));
    }

    public final void imprimer() throws PrinterException {
        contenu.print(new MessageFormat("LoumaBi — " + titreImprimable()),
                new MessageFormat("Page {0}"), true, null, null, true);
    }

    public final void ouvrirApercu(Component parent) {
        Window parentFenetre = SwingUtilities.getWindowAncestor(parent);
        JDialog apercu = new JDialog(parentFenetre, "Aperçu — " + titreImprimable(),
                java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        apercu.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        JPanel racine = new JPanel(new BorderLayout(0, 10));
        racine.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        racine.add(this, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton imprimer = new JButton("Imprimer");
        JButton fermer = new JButton("Fermer");
        imprimer.addActionListener(e -> {
            try {
                imprimer();
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(apercu, "Impossible d'imprimer le document : " + ex.getMessage(),
                        "Impression", JOptionPane.ERROR_MESSAGE);
            }
        });
        fermer.addActionListener(e -> apercu.dispose());
        actions.add(imprimer);
        actions.add(fermer);
        racine.add(actions, BorderLayout.SOUTH);
        apercu.setContentPane(racine);
        apercu.setSize(1050, 720);
        apercu.setLocationRelativeTo(parent);
        apercu.setVisible(true);
    }

    protected abstract String titreImprimable();

    protected static String echapper(String valeur) {
        if (valeur == null) return "";
        return valeur.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    private static String construireHtml(String titre, String numero, LocalDate date,
                                         String informationsHtml, String tableauHtml, String totauxHtml) {
        return "<html><head><style>"
                + "body { font-family: SansSerif; color: #26312d; }"
                + "h1 { color: #165b46; margin-bottom: 4px; }"
                + ".plateforme { color: #165b46; font-size: 18px; font-weight: bold; }"
                + ".meta { color: #64716b; margin: 0 0 6px 0; }"
                + "table { border-collapse: collapse; width: 100%; margin-top: 18px; }"
                + "th { background: #eaf1ed; color: #26312d; }"
                + "th, td { border: 1px solid #cbd6d0; padding: 6px; }"
                + "td.num { text-align: right; white-space: nowrap; }"
                + ".totaux { margin-top: 22px; width: 100%; }"
                + ".totaux td { border: none; padding: 5px; }"
                + ".total { color: #238460; font-weight: bold; }"
                + "</style></head><body><div class='plateforme'>LoumaBi</div><h1>"
                + echapper(titre) + "</h1><p class='meta'><b>N° :</b> " + echapper(numero)
                + " &nbsp; <b>Date :</b> " + date.format(FORMAT_DATE) + "</p>"
                + informationsHtml + tableauHtml + totauxHtml + "</body></html>";
    }
}
