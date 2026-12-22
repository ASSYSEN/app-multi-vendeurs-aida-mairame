package sn.isep.marketplace.service;

import org.junit.jupiter.api.Test;
import sn.isep.marketplace.dao.RechercheDao;
import sn.isep.marketplace.modele.CritereRecherche;
import sn.isep.marketplace.modele.FacettesRecherche;
import sn.isep.marketplace.modele.ResultatRecherche;
import sn.isep.marketplace.modele.TriRecherche;
import sn.isep.marketplace.service.exception.RechercheInvalideException;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RechercheServiceTest {
    @Test void retireLesOperateursFullTextEtNormaliseLesMots() {
        CritereRecherche normalises = RechercheService.validerEtNormaliser(
                criteres(" +hp -pavilion <15> (rouge) ~*\"@ ", 0, 0));

        assertEquals("hp pavilion 15 rouge", normalises.texte());
    }

    @Test void appliqueLaTailleParDefautEtPlafonneLaTailleMaximum() {
        FakeDao dao = new FakeDao();
        RechercheService service = new RechercheService(dao, RechercheServiceTest::connexion);

        service.rechercher(criteres("", 0, 0));
        assertEquals(CritereRecherche.TAILLE_PAR_DEFAUT, dao.dernierCritere.taille());

        service.rechercher(criteres("", 3, 500));
        assertEquals(3, dao.dernierCritere.page());
        assertEquals(50, dao.dernierCritere.taille());
    }

    @Test void refuseUneFourchetteDePrixInverseeEtUnePageNegative() {
        CritereRecherche fourchette = new CritereRecherche(null, null, new BigDecimal("20"),
                new BigDecimal("10"), null, null, Map.of(), false, TriRecherche.PERTINENCE, 0, 12);
        assertThrows(RechercheInvalideException.class, () -> RechercheService.validerEtNormaliser(fourchette));
        assertThrows(RechercheInvalideException.class,
                () -> RechercheService.validerEtNormaliser(criteres(null, -1, 12)));
    }

    @Test void nettoieLesSymbolesFullTextEtNormaliseLesFiltresAttributs() {
        Map<String, List<String>> attributs = new java.util.LinkedHashMap<>();
        attributs.put(" Couleur ", java.util.Arrays.asList(" Rouge ", "Bleu", "Rouge", null, " "));
        CritereRecherche resultat = RechercheService.validerEtNormaliser(new CritereRecherche(
                "+hp -pavilion <15> (rouge) ~*\"@", null, null, null, null, " HP ", attributs,
                false, TriRecherche.PERTINENCE, 0, 12));
        assertEquals("hp pavilion 15 rouge", resultat.texte());
        assertEquals("HP", resultat.marque());
        assertEquals(List.of("Rouge", "Bleu"), resultat.attributs().get("Couleur"));
    }

    @Test void tailleNegativeEtPrixNegatifSontRefusesMaisZeroUtiliseLeDefaut() {
        assertThrows(RechercheInvalideException.class, () -> RechercheService.validerEtNormaliser(
                new CritereRecherche(null, null, new BigDecimal("-1"), null, null, null,
                        Map.of(), false, TriRecherche.PERTINENCE, 0, 12)));
        assertThrows(RechercheInvalideException.class, () -> RechercheService.validerEtNormaliser(
                new CritereRecherche(null, null, null, null, null, null,
                        Map.of(), false, TriRecherche.PERTINENCE, 0, -1)));
        assertEquals(CritereRecherche.TAILLE_PAR_DEFAUT,
                RechercheService.validerEtNormaliser(criteres(null, 0, 0)).taille());
    }

    private static CritereRecherche criteres(String texte, int page, int taille) {
        return new CritereRecherche(texte, null, null, null, null, null, Map.of(), false,
                TriRecherche.PERTINENCE, page, taille);
    }

    private static Connection connexion() {
        return (Connection) Proxy.newProxyInstance(RechercheServiceTest.class.getClassLoader(),
                new Class[]{Connection.class}, (proxy, method, args) -> {
                    if (method.getReturnType() == boolean.class) return false;
                    if (method.getReturnType() == int.class) return 0;
                    if (method.getReturnType() == long.class) return 0L;
                    return null;
                });
    }

    private static final class FakeDao implements RechercheDao {
        private CritereRecherche dernierCritere;

        @Override public ResultatRecherche rechercher(Connection cx, CritereRecherche criteres) {
            dernierCritere = criteres;
            return new ResultatRecherche(List.of(), 0, criteres.page(), criteres.taille(),
                    new FacettesRecherche(List.of(), List.of(), List.of(), List.of(), Map.of()));
        }
    }
}
