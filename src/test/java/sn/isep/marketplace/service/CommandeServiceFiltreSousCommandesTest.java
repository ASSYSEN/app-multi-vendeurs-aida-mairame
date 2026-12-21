package sn.isep.marketplace.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sn.isep.marketplace.dao.BoutiqueLectureDao;
import sn.isep.marketplace.dao.CommandeDao;
import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.FiltreSousCommandes;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.StatutBoutique;
import sn.isep.marketplace.modele.StatutCommande;
import sn.isep.marketplace.modele.StatutSousCommande;
import sn.isep.marketplace.modele.SousCommandeVendeur;
import sn.isep.marketplace.modele.Utilisateur;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class CommandeServiceFiltreSousCommandesTest {
    private static final Long ID_VENDEUR = 31L;
    private static final Long ID_BOUTIQUE = 41L;
    private static final Long AUTRE_BOUTIQUE = 42L;
    private final List<LigneTest> lignes = List.of(
            new LigneTest(ID_BOUTIQUE, resume(1L, StatutSousCommande.PAYEE)),
            new LigneTest(ID_BOUTIQUE, resume(2L, StatutSousCommande.EN_PREPARATION)),
            new LigneTest(ID_BOUTIQUE, resume(3L, StatutSousCommande.EXPEDIEE)),
            new LigneTest(ID_BOUTIQUE, resume(4L, StatutSousCommande.LIVREE)),
            new LigneTest(ID_BOUTIQUE, resume(5L, StatutSousCommande.ANNULEE)),
            new LigneTest(ID_BOUTIQUE, resume(6L, StatutSousCommande.EN_ATTENTE)),
            new LigneTest(AUTRE_BOUTIQUE, resume(7L, StatutSousCommande.PAYEE)));
    private Long derniereBoutiqueDemandee;
    private CommandeService service;

    @BeforeEach void preparer() {
        CommandeDao commandeDao = new CommandeDao() {
            public sn.isep.marketplace.modele.Commande enregistrer(Connection cx,
                    sn.isep.marketplace.modele.Commande commande) { throw new UnsupportedOperationException(); }
            public Optional<sn.isep.marketplace.modele.Commande> trouverParId(Connection cx, Long id) { return Optional.empty(); }
            public Optional<sn.isep.marketplace.modele.Commande> verrouillerParId(Connection cx, Long id) { return Optional.empty(); }
            public List<sn.isep.marketplace.modele.Commande> listerParUtilisateur(Connection cx, Long id, int page, int taille) { return List.of(); }
            public List<SousCommandeVendeur> listerSousCommandesParBoutique(Connection cx, Long idBoutique,
                    FiltreSousCommandes filtre, int page, int taille) {
                derniereBoutiqueDemandee = idBoutique;
                return lignes.stream()
                        .filter(ligne -> ligne.idBoutique().equals(idBoutique))
                        .map(LigneTest::sousCommande)
                        .filter(sousCommande -> filtre.getStatuts().contains(sousCommande.statut()))
                        .filter(sousCommande -> sousCommande.statut() != StatutSousCommande.EN_ATTENTE)
                        .toList();
            }
            public void mettreAJourStatuts(Connection cx, sn.isep.marketplace.modele.Commande commande) { }
            public List<Long> listerIdsExpires(Connection cx, LocalDateTime maintenant, int limite) { return List.of(); }
        };
        BoutiqueLectureDao boutiqueDao = new BoutiqueLectureDao() {
            public Boutique enregistrer(Connection cx, Boutique boutique) { throw new UnsupportedOperationException(); }
            public void mettreAJour(Connection cx, Boutique boutique) { }
            public Optional<Boutique> trouverParId(Connection cx, Long id) { return Optional.empty(); }
            public Optional<Boutique> trouverParProprietaire(Connection cx, Long idUtilisateur) {
                return idUtilisateur.equals(ID_VENDEUR)
                        ? Optional.of(new Boutique(ID_BOUTIQUE, "Ma boutique", "", StatutBoutique.VALIDEE,
                        "", null, ID_VENDEUR)) : Optional.empty();
            }
            public List<Boutique> listerParStatut(Connection cx, StatutBoutique statut, int page, int taille) { return List.of(); }
        };
        service = new CommandeService(null, commandeDao, null, null, null, boutiqueDao, this::connexion);
        UtilisateurSession.ouvrir(new Utilisateur(ID_VENDEUR, "Vendeur", "v@test.sn", "hash", "sel",
                "770000000", Role.VENDEUR, null));
    }

    @AfterEach void fermerSession() { UtilisateurSession.fermer(); }

    @Test void filtreATraiterRetournePayeesEtEnPreparation() {
        assertEquals(List.of(StatutSousCommande.PAYEE, StatutSousCommande.EN_PREPARATION),
                statuts(FiltreSousCommandes.A_TRAITER));
    }

    @Test void filtreExpedieesRetourneSeulementExpediees() {
        assertEquals(List.of(StatutSousCommande.EXPEDIEE), statuts(FiltreSousCommandes.EXPEDIEES));
    }

    @Test void filtreTermineesRetourneSeulementLivrees() {
        assertEquals(List.of(StatutSousCommande.LIVREE), statuts(FiltreSousCommandes.TERMINEES));
    }

    @Test void filtreAnnuleesRetourneSeulementAnnulees() {
        assertEquals(List.of(StatutSousCommande.ANNULEE), statuts(FiltreSousCommandes.ANNULEES));
    }

    @Test void toutesNeRetourneJamaisLesCommandesEnAttente() {
        List<StatutSousCommande> statuts = statuts(FiltreSousCommandes.TOUTES);
        assertEquals(List.of(StatutSousCommande.PAYEE, StatutSousCommande.EN_PREPARATION,
                StatutSousCommande.EXPEDIEE, StatutSousCommande.LIVREE, StatutSousCommande.ANNULEE), statuts);
        assertFalse(statuts.contains(StatutSousCommande.EN_ATTENTE));
    }

    @Test void leVendeurNeReçoitQueLesSousCommandesDeSaBoutique() {
        List<SousCommandeVendeur> resultats = service.listerMesSousCommandes(0, 50, FiltreSousCommandes.TOUTES);
        assertEquals(ID_BOUTIQUE, derniereBoutiqueDemandee);
        assertEquals(5, resultats.size());
        assertTrue(resultats.stream().noneMatch(sc -> sc.statut() == StatutSousCommande.EN_ATTENTE));
        assertTrue(resultats.stream().noneMatch(sc -> sc.id().equals(7L)));
    }

    private List<StatutSousCommande> statuts(FiltreSousCommandes filtre) {
        return service.listerMesSousCommandes(0, 50, filtre).stream().map(SousCommandeVendeur::statut).toList();
    }

    private Connection connexion() {
        return (Connection) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{Connection.class},
                (proxy, method, args) -> {
                    if (method.getReturnType() == boolean.class) return false;
                    if (method.getReturnType() == int.class) return 0;
                    if (method.getReturnType() == long.class) return 0L;
                    return null;
                });
    }

    private static SousCommandeVendeur resume(Long id, StatutSousCommande statut) {
        return new SousCommandeVendeur(id, 100L + id, LocalDateTime.now(), "Client", "Article",
                "Destinataire", "Dakar", "Plateau", BigDecimal.TEN, statut);
    }

    private record LigneTest(Long idBoutique, SousCommandeVendeur sousCommande) { }
}
