package sn.isep.marketplace.ui.vendeur.pages;

import sn.isep.marketplace.modele.LigneReleve;
import sn.isep.marketplace.modele.ReleveVendeur;
import sn.isep.marketplace.ui.impression.DocumentImprimable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Document du relevé vendeur, basé sur les composants d'impression communs. */
public class DocumentReleve extends DocumentImprimable {
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMAT_DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final NumberFormat FORMAT_NOMBRE = NumberFormat.getIntegerInstance(Locale.FRANCE);
    private final String numero;

    public DocumentReleve(ReleveVendeur releve) {
        super("Relevé vendeur", numero(releve), releve.fin(), informations(releve),
                construireTableau(releve), construireTotaux(releve));
        numero = numero(releve);
    }

    @Override protected String titreImprimable() { return "Relevé vendeur " + numero; }

    private static String numero(ReleveVendeur releve) {
        return "REL-" + releve.debut().format(DateTimeFormatter.ofPattern("yyyyMMdd"))
                + "-" + releve.fin().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
    }

    private static String informations(ReleveVendeur releve) {
        return "<p class='meta'><b>Période :</b> " + releve.debut().format(FORMAT_DATE) + " au "
                + releve.fin().format(FORMAT_DATE) + "</p><p class='meta'><b>Boutique :</b> "
                + echapper(releve.nomBoutique()) + "</p>";
    }

    private static String construireTableau(ReleveVendeur releve) {
        StringBuilder html = new StringBuilder("<table><thead><tr><th>Date de paiement</th>"
                + "<th>N° commande</th><th>Produit</th><th>Quantité</th><th>Prix unitaire</th>"
                + "<th>Sous-total</th><th>Taux</th><th>Commission</th><th>Net vendeur</th>"
                + "</tr></thead><tbody>");
        for (LigneReleve ligne : releve.lignes()) {
            html.append("<tr><td>").append(ligne.datePaiement().format(FORMAT_DATE_HEURE))
                    .append("</td><td>").append(ligne.idCommande()).append("</td><td>")
                    .append(echapper(ligne.nomProduit())).append("</td><td class='num'>").append(ligne.quantite())
                    .append("</td><td class='num'>").append(formaterMontant(ligne.prixUnitaire()))
                    .append("</td><td class='num'>").append(formaterMontant(ligne.montantBrut()))
                    .append("</td><td class='num'>").append(formaterTaux(ligne.tauxCommission()))
                    .append("</td><td class='num'>").append(formaterMontant(ligne.montantCommission()))
                    .append("</td><td class='num'>").append(formaterMontant(ligne.montantNetVendeur()))
                    .append("</td></tr>");
        }
        if (releve.lignes().isEmpty()) html.append("<tr><td colspan='9'>Aucune vente sur cette période</td></tr>");
        return html.append("</tbody></table>").toString();
    }

    private static String construireTotaux(ReleveVendeur releve) {
        return "<table class='totaux'>" + ligneTotal("Chiffre d'affaires brut", releve.chiffreAffairesBrut())
                + ligneTotal("Commissions", releve.commissions())
                + ligneTotal("Net à reverser", releve.netAReverser()) + "</table>";
    }

    private static String ligneTotal(String titre, BigDecimal montant) {
        return "<tr><td class='total'>" + titre + "</td><td class='total' align='right'>"
                + formaterMontant(montant) + "</td></tr>";
    }

    private static String formaterMontant(BigDecimal montant) {
        return FORMAT_NOMBRE.format(montant.setScale(0, RoundingMode.HALF_UP)) + " FCFA";
    }

    private static String formaterTaux(BigDecimal taux) {
        return taux.multiply(new BigDecimal("100")).stripTrailingZeros().toPlainString() + " %";
    }
}
