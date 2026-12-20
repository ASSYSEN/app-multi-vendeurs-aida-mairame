package sn.isep.marketplace.service;

import org.junit.jupiter.api.Test;
import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.Categorie;
import sn.isep.marketplace.modele.LigneCommande;
import sn.isep.marketplace.modele.StatutBoutique;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CommandeCommissionTest {
    private static Boutique boutique(BigDecimal taux) {
        return new Boutique(1L, "Boutique", "", StatutBoutique.VALIDEE, "", taux, 10L);
    }

    private static Categorie categorie(BigDecimal taux) {
        return new Categorie(2L, "Catégorie", "", taux, null);
    }

    @Test void leTauxBoutiquePrimeSurCeluiDeLaCategorie() {
        assertEquals(new BigDecimal("0.1500"),
                CommandeService.determinerTauxCommission(boutique(new BigDecimal("0.1500")),
                        categorie(new BigDecimal("0.0800"))));
    }

    @Test void leTauxCategorieEstUtiliseQuandLeTauxBoutiqueEstAbsent() {
        assertEquals(new BigDecimal("0.0800"),
                CommandeService.determinerTauxCommission(boutique(null), categorie(new BigDecimal("0.0800"))));
    }

    @Test void dixPourCentSontUtilisesQuandLesDeuxTauxSontAbsents() {
        assertEquals(new BigDecimal("0.1000"),
                CommandeService.determinerTauxCommission(boutique(null), categorie(null)));
    }

    @Test void commissionEstArrondieADeuxDecimalesEnHalfUp() {
        LigneCommande ligne = new LigneCommande(1L, 1, new BigDecimal("100.05"), new BigDecimal("0.1000"));
        assertEquals(new BigDecimal("10.01"), ligne.getMontantCommission());
        assertEquals(new BigDecimal("90.04"), ligne.getMontantNetVendeur());
    }

    @Test void tauxParDefautCalculeDeuxMilleFrancsPourDeuxArticlesADixMille() {
        BigDecimal taux = CommandeService.determinerTauxCommission(boutique(null), categorie(null));
        LigneCommande ligne = new LigneCommande(1L, 2, new BigDecimal("10000.00"), taux);
        assertEquals(new BigDecimal("2000.00"), ligne.getMontantCommission());
    }
}
