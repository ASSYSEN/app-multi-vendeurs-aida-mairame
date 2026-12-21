package sn.isep.marketplace.ui.impression;

import sn.isep.marketplace.ui.Theme;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.util.List;

/** Aperçu multi-page avec barre de navigation toujours visible. */
public final class ApercuImpressionDialog extends JDialog {
    private final List<BufferedImage> pages;
    private final JLabel indicateur = new JLabel();
    private final PageVue pageVue = new PageVue();
    private final JButton precedente = new JButton("Page précédente");
    private final JButton suivante = new JButton("Page suivante");
    private int pageCourante;

    public ApercuImpressionDialog(Component parent, String titre, List<BufferedImage> pages, Runnable impression) {
        super(SwingUtilities.getWindowAncestor(parent), "Aperçu — " + titre,
                java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        this.pages = List.copyOf(pages);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel racine = new JPanel(new BorderLayout(0, 8));
        JScrollPane zonePage = new JScrollPane(pageVue);
        zonePage.getViewport().setBackground(new Color(225, 229, 226));
        zonePage.getVerticalScrollBar().setUnitIncrement(20);
        racine.add(zonePage, BorderLayout.CENTER);

        JPanel barre = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));
        precedente.addActionListener(e -> afficherPage(pageCourante - 1));
        suivante.addActionListener(e -> afficherPage(pageCourante + 1));
        JButton imprimer = new JButton("Imprimer");
        JButton fermer = new JButton("Fermer");
        imprimer.addActionListener(e -> impression.run());
        fermer.addActionListener(e -> dispose());
        barre.add(precedente);
        barre.add(suivante);
        barre.add(indicateur);
        barre.add(imprimer);
        barre.add(fermer);
        racine.add(barre, BorderLayout.SOUTH);
        setContentPane(racine);
        Theme.appliquer(racine);
        afficherPage(0);
        ajusterTailleEtCentrer();
    }

    private void afficherPage(int index) {
        if (pages.isEmpty()) return;
        pageCourante = Math.max(0, Math.min(index, pages.size() - 1));
        pageVue.setImage(pages.get(pageCourante));
        indicateur.setText("Page " + (pageCourante + 1) + " / " + pages.size());
        precedente.setEnabled(pageCourante > 0);
        suivante.setEnabled(pageCourante + 1 < pages.size());
    }

    private void ajusterTailleEtCentrer() {
        Rectangle utile = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int largeur = Math.min(utile.width, Math.max(480, (int) (utile.width * 0.9)));
        int hauteur = Math.min(utile.height, Math.max(320, (int) (utile.height * 0.9)));
        setSize(largeur, hauteur);
        setLocation(utile.x + (utile.width - largeur) / 2, utile.y + (utile.height - hauteur) / 2);
    }

    private static final class PageVue extends JPanel implements Scrollable {
        private BufferedImage image;

        private PageVue() {
            setBackground(new Color(225, 229, 226));
        }

        private void setImage(BufferedImage image) {
            this.image = image;
            revalidate();
            repaint();
        }

        @Override public Dimension getPreferredSize() {
            if (image == null) return new Dimension(600, 700);
            int width = getParent() == null ? image.getWidth() : Math.max(1, getParent().getWidth() - 32);
            double scale = Math.min(1.0, (double) width / image.getWidth());
            return new Dimension(width, (int) Math.ceil(image.getHeight() * scale) + 24);
        }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (image == null) return;
            int marge = 12;
            int largeur = Math.max(1, getWidth() - marge * 2);
            double scale = Math.min(1.0, (double) largeur / image.getWidth());
            int w = (int) Math.round(image.getWidth() * scale);
            int h = (int) Math.round(image.getHeight() * scale);
            int x = (getWidth() - w) / 2;
            int y = marge;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(Color.WHITE);
            g2.fillRect(x, y, w, h);
            g2.drawImage(image.getScaledInstance(w, h, Image.SCALE_SMOOTH), x, y, null);
            g2.setColor(new Color(190, 198, 193));
            g2.drawRect(x, y, w - 1, h - 1);
            g2.dispose();
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) { return 24; }
        @Override public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(24, visibleRect.height - 24);
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }
}
