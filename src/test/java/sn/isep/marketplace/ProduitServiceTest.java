package sn.isep.marketplace.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import sn.isep.marketplace.modele.AttributProduit;
import sn.isep.marketplace.modele.Produit;
import sn.isep.marketplace.service.exception.ProduitInvalideException;

class ProduitServiceTest {

    private ProduitService service;

    @BeforeEach
    void preparer() {
        service = new ProduitService(new ProduitDaoFactice());
    }

    // EF-06
    @Test
    void ficheCompleteEstCreeEtRecoitUnId() {
        Produit p = service.creerFiche("Robe", "Robe en coton", "Wax",
            1L, List.of(new AttributProduit("couleur", "rouge")));
        assertNotNull(p.getId());
        assertEquals("Robe", p.getNom());
    }

    // EF-06
    @Test
    void nomVideEstRefuse() {
        assertThrows(ProduitInvalideException.class,
            () -> service.creerFiche(" ", "desc", "Wax", 1L, null));
    }

    // EF-06
    @Test
    void marqueVideEstRefusee() {
        assertThrows(ProduitInvalideException.class,
            () -> service.creerFiche("Robe", "desc", "", 1L, null));
    }

    // EF-06
    @Test
    void categorieAbsenteEstRefusee() {
        assertThrows(ProduitInvalideException.class,
            () -> service.creerFiche("Robe", "desc", "Wax", null, null));
    }

    // EF-06
    @Test
    void ficheSansDescriptionNiAttributsEstAcceptee() {
        Produit p = service.creerFiche("Robe", null, "Wax", 1L, null);
        assertNotNull(p.getId());
        assertTrue(p.getAttributs().isEmpty());
    }

    // EF-06
    @Test
    void attributAuNomVideEstRefuse() {
        List<AttributProduit> attributs = List.of(new AttributProduit(" ", "rouge"));
        assertThrows(ProduitInvalideException.class,
            () -> service.creerFiche("Robe", "desc", "Wax", 1L, attributs));
    }

    // EF-06
    @Test
    void ficheAvecDeuxAttributsLesConserve() {
        List<AttributProduit> attributs = List.of(
            new AttributProduit("couleur", "rouge"),
            new AttributProduit("taille", "M"));
        Produit p = service.creerFiche("Robe", "desc", "Wax", 1L, attributs);
        assertEquals(2, p.getAttributs().size());
    }
}