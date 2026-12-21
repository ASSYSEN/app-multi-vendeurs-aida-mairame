package sn.isep.marketplace.ui.impression;

import javax.swing.BorderFactory;
import javax.swing.JEditorPane;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.image.BufferedImage;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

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
        contenu.print(enteteImpression(), piedDePage(), true, null, null, true);
    }

    public final void ouvrirApercu(Component parent) {
        ApercuImpressionDialog apercu = new ApercuImpressionDialog(parent, titreImprimable(), rendrePages(), () -> {
            try {
                imprimer();
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(parent, "Impossible d'imprimer le document : " + ex.getMessage(),
                        "Impression", JOptionPane.ERROR_MESSAGE);
            }
        });
        apercu.setVisible(true);
    }

    private List<BufferedImage> rendrePages() {
        PageFormat format = formatA4();
        Printable printable = contenu.getPrintable(enteteImpression(), piedDePage());
        ArrayList<BufferedImage> pages = new ArrayList<>();
        final double echelle = 1.5;
        for (int numeroPage = 0; numeroPage < 500; numeroPage++) {
            int largeur = (int) Math.ceil(format.getWidth() * echelle);
            int hauteur = (int) Math.ceil(format.getHeight() * echelle);
            BufferedImage image = new BufferedImage(largeur, hauteur, BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = image.createGraphics();
            graphics.setColor(java.awt.Color.WHITE);
            graphics.fillRect(0, 0, largeur, hauteur);
            graphics.scale(echelle, echelle);
            try {
                if (printable.print(graphics, format, numeroPage) == Printable.NO_SUCH_PAGE) break;
                pages.add(image);
            } catch (PrinterException e) {
                throw new IllegalStateException("Impossible de préparer l'aperçu d'impression.", e);
            } finally {
                graphics.dispose();
            }
        }
        return pages;
    }

    private MessageFormat enteteImpression() {
        return new MessageFormat("LoumaBi — " + titreImprimable());
    }

    private static MessageFormat piedDePage() {
        return new MessageFormat("Page {0}");
    }

    private static PageFormat formatA4() {
        Paper papier = new Paper();
        papier.setSize(595, 842);
        papier.setImageableArea(36, 36, 523, 770);
        PageFormat format = new PageFormat();
        format.setPaper(papier);
        return format;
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
