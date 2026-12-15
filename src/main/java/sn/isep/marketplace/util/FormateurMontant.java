package sn.isep.marketplace.util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/** Format commun des montants affichés dans l'application. */
public final class FormateurMontant {
    private FormateurMontant() {
    }

    public static String formater(BigDecimal montant) {
        if (montant == null) {
            return "—";
        }
        NumberFormat format = NumberFormat.getNumberInstance(Locale.FRANCE);
        format.setGroupingUsed(true);
        format.setMinimumFractionDigits(0);
        format.setMaximumFractionDigits(2);
        return format.format(montant) + " FCFA";
    }
}
