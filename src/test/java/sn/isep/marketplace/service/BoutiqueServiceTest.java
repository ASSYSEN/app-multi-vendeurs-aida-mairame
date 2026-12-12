package sn.isep.marketplace.service;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.BoutiqueInvalideException;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.StatutBoutique;
import sn.isep.marketplace.modele.Utilisateur;

class BoutiqueServiceTest {

    private BoutiqueService service;
    private Utilisateur admin;
    private Utilisateur vendeur;
    private Utilisateur client;

    @BeforeEach
    void preparer() {
        service = new BoutiqueService(new BoutiqueDaoFactice());
        admin = new Utilisateur(1L, "Admin", Role.ADMIN);
        vendeur = new Utilisateur(2L, "Vendeur", Role.VENDEUR);
        client = new Utilisateur(3L, "Client", Role.CLIENT);
    }

    private Boutique ouvrir(Utilisateur u) {
        return service.demanderOuverture(u, "Ma boutique", "Description", "Wave 77 000 00 00");
    }

    // EF-02
    @Test
    void demandeOuvertureCreeBoutiqueEnAttente() {
        Boutique b = ouvrir(client);
        assertNotNull(b.getId());
        assertEquals(StatutBoutique.EN_ATTENTE, b.getStatut());
    }

    // EF-02
    @Test
    void utilisateurAvecBoutiqueNePeutPasEnDemanderUneDeuxieme() {
        ouvrir(client);
        assertThrows(BoutiqueInvalideException.class, () -> ouvrir(client));
    }

    // EF-02
    @Test
    void nomVideEstRefuse() {
        assertThrows(BoutiqueInvalideException.class,
            () -> service.demanderOuverture(client, " ", "Desc", "Wave"));
    }

    // EF-03
    @Test
    void adminPeutValiderUneBoutique() {
        Boutique b = ouvrir(client);
        service.valider(admin, b.getId());
        assertEquals(StatutBoutique.VALIDEE, b.getStatut());
    }

    // EF-03
    @Test
    void clientOuVendeurNePeutPasValider() {
        Boutique b = ouvrir(client);
        assertThrows(AccesRefuseException.class, () -> service.valider(client, b.getId()));
        assertThrows(AccesRefuseException.class, () -> service.valider(vendeur, b.getId()));
    }

    // EF-03
    @Test
    void onNePeutPasValiderDeuxFois() {
        Boutique b = ouvrir(client);
        service.valider(admin, b.getId());
        assertThrows(BoutiqueInvalideException.class, () -> service.valider(admin, b.getId()));
    }

    // EF-03
    @Test
    void nonAdminNePeutPasSuspendre() {
        Boutique b = ouvrir(client);
        service.valider(admin, b.getId());
        assertThrows(AccesRefuseException.class, () -> service.suspendre(client, b.getId()));
    }

    // EF-03
    @Test
    void boutiqueSuspenduepuisReactiveeRepasseValidee() {
        Boutique b = ouvrir(client);
        service.valider(admin, b.getId());
        service.suspendre(admin, b.getId());
        assertEquals(StatutBoutique.SUSPENDUE, b.getStatut());
        service.reactiver(admin, b.getId());
        assertEquals(StatutBoutique.VALIDEE, b.getStatut());
    }
}