package sn.isep.marketplace.ui.client.pages;

import sn.isep.marketplace.modele.Commande;
import sn.isep.marketplace.ui.impression.DocumentImprimable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/** Facture client construite depuis les informations déjà chargées de la commande. */
public class DocumentFacture extends DocumentImprimable {
    private static final NumberFormat FORMAT_NOMBRE = NumberFormat.getIntegerInstance(Locale.FRANCE);
    private final String numero;

    public DocumentFacture(Commande commande, String nomClient, List<Ligne> lignes) {
        super("Facture", "FAC-" + commande.getId(), LocalDate.now(), informations(commande, nomClient),
                construireTableau(lignes), construireTotaux(commande.getMontantTotal()));
        numero = "FAC-" + commande.getId();
    }

    @Override protected String titreImprimable() { return "Facture " + numero; }

    private static String informations(Commande commande, String nomClient) {
        String adresse = commande.getLivraisonDestinataire() + ", " + commande.getLivraisonQuartier()
                + ", " + commande.getLivraisonVille();
        if (commande.getLivraisonIndications() != null && !commande.getLivraisonIndications().isBlank()) {
            adresse += " — " + commande.getLivraisonIndications();
        }
        return "<p class='meta'><b>Client :</b> " + echapper(nomClient) + "</p>"
                + "<p class='meta'><b>Adresse de livraison :</b> " + echapper(adresse) + "</p>";
    }

    private static String construireTableau(List<Ligne> lignes) {
        StringBuilder html = new StringBuilder("<table><thead><tr><th>Boutique</th><th>Produit</th>"
                + "<th>Quantité</th><th>Prix unitaire</th><th>Sous-total</th></tr></thead><tbody>");
        for (Ligne ligne : lignes) {
            html.append("<tr><td>").append(echapper(ligne.boutique())).append("</td><td>")
                    .append(echapper(ligne.produit())).append("</td><td class='num'>").append(ligne.quantite())
                    .append("</td><td class='num'>").append(formaterMontant(ligne.prixUnitaire()))
                    .append("</td><td class='num'>").append(formaterMontant(ligne.sousTotal()))
                    .append("</td></tr>");
        }
        return html.append("</tbody></table>").toString();
    }

    private static String construireTotaux(BigDecimal total) {
        return "<table class='totaux'><tr><td class='total'>Total payé</td><td class='total' align='right'>"
                + formaterMontant(total) + "</td></tr></table>";
    }

    private static String formaterMontant(BigDecimal montant) {
        return FORMAT_NOMBRE.format(montant.setScale(0, RoundingMode.HALF_UP)) + " FCFA";
    }

    public record Ligne(String boutique, String produit, int quantite,
                        BigDecimal prixUnitaire, BigDecimal sousTotal) { }
}
