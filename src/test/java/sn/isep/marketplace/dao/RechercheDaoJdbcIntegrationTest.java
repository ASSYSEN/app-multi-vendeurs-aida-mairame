package sn.isep.marketplace.dao;

import org.junit.jupiter.api.Test;
import sn.isep.marketplace.modele.CritereRecherche;
import sn.isep.marketplace.modele.TriRecherche;
import sn.isep.marketplace.service.RechercheService;
import sn.isep.marketplace.util.ConnexionBd;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests en lecture seule des requêtes de recherche sur la base MySQL configurée. */
class RechercheDaoJdbcIntegrationTest {
    @Test void rechercheReelleFonctionneSansTexteAvecTexteCategorieAttributEtPrix() throws IOException {
        RechercheService service = new RechercheService(new RechercheDaoJdbc(),
                ConnexionBd.chargerProperties("config.properties"));

        verifier(service.rechercher(criteres(null, null, null, null, Map.of())));
        verifier(service.rechercher(criteres("ordinateur portable", null, null, null, Map.of())));
        verifier(service.rechercher(criteres(null, 1L, null, null, Map.of())));
        verifier(service.rechercher(criteres(null, null, null, null,
                Map.of("Couleur", List.of("rouge")))));
        verifier(service.rechercher(criteres(null, null, new BigDecimal("0"),
                new BigDecimal("1000000000000"), Map.of())));
    }

    private static CritereRecherche criteres(String texte, Long categorie, BigDecimal minimum,
                                             BigDecimal maximum, Map<String, List<String>> attributs) {
        return new CritereRecherche(texte, categorie, minimum, maximum, null, null, attributs,
                false, TriRecherche.PERTINENCE, 0, CritereRecherche.TAILLE_PAR_DEFAUT);
    }

    private static void verifier(sn.isep.marketplace.modele.ResultatRecherche resultat) {
        assertNotNull(resultat);
        assertNotNull(resultat.facettes());
        assertTrue(resultat.offres().size() <= CritereRecherche.TAILLE_PAR_DEFAUT);
    }
}
