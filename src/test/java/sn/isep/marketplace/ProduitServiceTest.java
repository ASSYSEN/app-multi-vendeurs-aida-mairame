package sn.isep.marketplace.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sn.isep.marketplace.dao.BoutiqueLectureDao;
import sn.isep.marketplace.dao.CategorieDao;
import sn.isep.marketplace.modele.AttributProduit;
import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.Categorie;
import sn.isep.marketplace.modele.Produit;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.StatutBoutique;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.exception.AccesDonneesException;
import sn.isep.marketplace.service.exception.AccesInterditException;
import sn.isep.marketplace.service.exception.BoutiqueInvalideException;
import sn.isep.marketplace.service.exception.ProduitInvalideException;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ProduitServiceTest {
    private ProduitDaoFactice produitDao;
    private ProduitService service;
    private Boutique boutique;
    private final AtomicInteger commits = new AtomicInteger();
    private final AtomicInteger rollbacks = new AtomicInteger();

    @BeforeEach
    void preparer() {
        commits.set(0);
        rollbacks.set(0);
        produitDao = new ProduitDaoFactice();
        boutique = new Boutique(3L, "Boutique", "Desc", StatutBoutique.VALIDEE,
                "Wave", null, 7L);
        CategorieDao categorieDao = (CategorieDao) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class[]{CategorieDao.class}, (proxy, method, args) -> {
                    if (method.getName().equals("trouverParId")) {
                        return Optional.of(new Categorie(1L, "Mode", null, null, null));
                    }
                    throw new UnsupportedOperationException(method.getName());
                });
        BoutiqueLectureDao boutiqueDao = (BoutiqueLectureDao) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class[]{BoutiqueLectureDao.class}, (proxy, method, args) -> {
                    if (method.getName().equals("trouverParProprietaire")) return Optional.of(boutique);
                    throw new UnsupportedOperationException(method.getName());
                });
        service = new ProduitService(produitDao, categorieDao, boutiqueDao, this::connexion);
        UtilisateurSession.ouvrir(new Utilisateur(7L, "Vendeur", "vendeur@test.sn", "hash", "sel",
                "770000000", Role.VENDEUR, null));
    }

    @AfterEach void fermerSession() { UtilisateurSession.fermer(); }

    private Connection connexion() {
        return (Connection) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{Connection.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("commit")) commits.incrementAndGet();
                    if (method.getName().equals("rollback")) rollbacks.incrementAndGet();
                    if (method.getReturnType() == boolean.class) return false;
                    if (method.getReturnType() == int.class) return 0;
                    if (method.getReturnType() == long.class) return 0L;
                    return null;
                });
    }

    private Produit creer(String nom, List<AttributProduit> attributs) {
        return service.creerFiche(nom, "Description", "Wax", 1L, attributs);
    }

    @Test void ficheCompleteEstCreeEtRecoitUnId() {
        Produit p = creer("Robe", List.of(new AttributProduit("couleur", "rouge")));
        assertNotNull(p.getId());
        assertEquals("Robe", p.getNom());
    }

    @Test void nomVideEstRefuse() {
        assertThrows(ProduitInvalideException.class,
                () -> service.creerFiche(" ", "desc", "Wax", 1L, null));
    }

    @Test void marqueVideEstRefusee() {
        assertThrows(ProduitInvalideException.class,
                () -> service.creerFiche("Robe", "desc", "", 1L, null));
    }

    @Test void categorieAbsenteEstRefusee() {
        assertThrows(ProduitInvalideException.class,
                () -> service.creerFiche("Robe", "desc", "Wax", null, null));
    }

    @Test void ficheSansDescriptionNiAttributsEstAcceptee() {
        Produit p = service.creerFiche("Robe", null, "Wax", 1L, null);
        assertNotNull(p.getId());
        assertTrue(p.getAttributs().isEmpty());
    }

    @Test void attributAuNomVideEstRefuse() {
        assertThrows(ProduitInvalideException.class, () -> creer("Robe",
                List.of(new AttributProduit(" ", "rouge"))));
    }

    @Test void ficheAvecDeuxAttributsLesConserve() {
        Produit p = creer("Robe", List.of(new AttributProduit("couleur", "rouge"),
                new AttributProduit("taille", "M")));
        assertEquals(2, p.getAttributs().size());
    }

    @Test void attributDeValeurVideEstRefuse() {
        assertThrows(ProduitInvalideException.class,
                () -> creer("Robe", List.of(new AttributProduit("couleur", " "))));
    }

    @Test void deuxAttributsDeMemeNomSontRefuses() {
        assertThrows(ProduitInvalideException.class, () -> creer("Robe", List.of(
                new AttributProduit("couleur", "rouge"), new AttributProduit(" Couleur ", "bleu"))));
    }

    @Test void boutiqueNonValideeInterditLaCreation() {
        boutique = new Boutique(3L, "Boutique", "Desc", StatutBoutique.EN_ATTENTE,
                "Wave", null, 7L);
        assertThrows(BoutiqueInvalideException.class, () -> creer("Robe", null));
        assertEquals(1, rollbacks.get());
    }

    @Test void utilisateurNonVendeurNePeutPasCreerUnProduit() {
        UtilisateurSession.ouvrir(new Utilisateur(8L, "Client", "client@test.sn", "hash", "sel",
                "770000000", Role.CLIENT, null));
        assertThrows(AccesInterditException.class, () -> creer("Robe", null));
        assertEquals(0, commits.get());
    }

    @Test void echecInsertionAttributDeclencheRollback() {
        produitDao.echouerInsertionAttribut(true);
        assertThrows(AccesDonneesException.class, () -> creer("Robe",
                List.of(new AttributProduit("couleur", "rouge"))));
        assertEquals(0, commits.get());
        assertEquals(1, rollbacks.get());
    }

    @Test void rechercherParNomEstPartielleEtInsensibleALaCasse() {
        creer("Robe traditionnelle", null);
        creer("Chemise", null);
        assertEquals(List.of("Robe traditionnelle"), service.rechercherParNom("ROBE").stream()
                .map(Produit::getNom).toList());
    }
}
