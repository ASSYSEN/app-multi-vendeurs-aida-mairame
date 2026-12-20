package sn.isep.marketplace.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sn.isep.marketplace.modele.AdresseLivraison;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.exception.AccesInterditException;
import sn.isep.marketplace.service.exception.AdresseLivraisonInvalideException;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class AdresseLivraisonServiceTest {
    private AdresseLivraisonDaoFactice dao;
    private AdresseLivraisonService service;
    private final AtomicInteger commits = new AtomicInteger();

    private Connection connexion() {
        return (Connection) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{Connection.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("commit")) commits.incrementAndGet();
                    if (method.getName().equals("isClosed")) return false;
                    if (method.getName().equals("isValid")) return true;
                    if (method.getReturnType() == boolean.class) return false;
                    if (method.getReturnType() == int.class) return 0;
                    if (method.getReturnType() == long.class) return 0L;
                    return null;
                });
    }

    @BeforeEach void preparer() {
        dao = new AdresseLivraisonDaoFactice();
        commits.set(0);
        service = new AdresseLivraisonService(dao, this::connexion);
        UtilisateurSession.ouvrir(new Utilisateur(10L, "Client", "client@test.sn", "h", "s", "770000000", Role.CLIENT, null));
    }
    @AfterEach void fermerSession() { UtilisateurSession.fermer(); }

    private AdresseLivraison creer(String ville, boolean parDefaut) {
        return service.ajouter(new AdresseLivraison(ville, "Plateau", null, parDefaut, null));
    }

    @Test void premiereAdresseDevientParDefautEtChaqueEcritureEstValidee() {
        AdresseLivraison a = creer("Dakar", false);
        assertTrue(a.isParDefaut());
        assertEquals(1, commits.get());
    }

    @Test void choisirUneAdresseParDefautRetireCeStatutAuxAutres() {
        AdresseLivraison a = creer("Dakar", false);
        AdresseLivraison b = creer("Thiès", true);
        assertFalse(a.isParDefaut());
        assertTrue(b.isParDefaut());
    }

    @Test void supprimerAdresseParDefautEnChoisitUneAutre() {
        AdresseLivraison a = creer("Dakar", false);
        AdresseLivraison b = creer("Thiès", false);
        service.supprimer(a.getId());
        assertTrue(service.trouverParId(b.getId()).orElseThrow().isParDefaut());
    }

    @Test void adresseDUnAutreClientEstInaccessible() {
        AdresseLivraison a = creer("Dakar", false);
        UtilisateurSession.ouvrir(new Utilisateur(11L, "Autre", "autre@test.sn", "h", "s", "770000000", Role.CLIENT, null));
        assertThrows(AccesInterditException.class, () -> service.supprimer(a.getId()));
    }

    @Test void villeVideEstRefuseeAvecUnMessageFrancais() {
        AdresseLivraisonInvalideException e = assertThrows(AdresseLivraisonInvalideException.class,
                () -> service.ajouter(new AdresseLivraison(" ", "Plateau", null, false, null)));
        assertEquals("La ville est obligatoire.", e.getMessage());
    }

    @Test void vendeurPeutAjouterUneAdresse() {
        UtilisateurSession.ouvrir(new Utilisateur(12L, "Vendeur", "vendeur@test.sn", "h", "s",
                "770000000", Role.VENDEUR, null));
        AdresseLivraison adresse = creer("Dakar", false);
        assertEquals(12L, adresse.getIdUtilisateur());
    }

    @Test void administrateurNePeutPasAjouterUneAdresse() {
        UtilisateurSession.ouvrir(new Utilisateur(13L, "Admin", "admin@test.sn", "h", "s",
                "770000000", Role.ADMIN, null));
        assertThrows(AccesInterditException.class, () -> creer("Dakar", false));
    }
}
