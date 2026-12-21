package sn.isep.marketplace.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sn.isep.marketplace.dao.ReleveDao;
import sn.isep.marketplace.dao.ReleveDonnees;
import sn.isep.marketplace.modele.LigneReleve;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.StatutPaiement;
import sn.isep.marketplace.modele.StatutSousCommande;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.exception.ReleveInvalideException;
import sn.isep.marketplace.service.exception.AccesInterditException;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReleveServiceTest {
    private static final LocalDate DEBUT = LocalDate.of(2026, 10, 1);
    private static final LocalDate FIN = LocalDate.of(2026, 10, 31);
    private static final Long ID_VENDEUR = 15L;
    private static final Long ID_BOUTIQUE = 25L;
    private final List<Candidat> candidats = new ArrayList<>();
    private FakeReleveDao releveDao;
    private ReleveService service;

    @BeforeEach void preparer() {
        candidats.clear();
        releveDao = new FakeReleveDao();
        service = new ReleveService(releveDao, this::connexion);
        UtilisateurSession.ouvrir(new Utilisateur(ID_VENDEUR, "Vendeur", "v@test.sn", "hash", "sel",
                "770000000", Role.VENDEUR, null));
    }

    @AfterEach void fermerSession() { UtilisateurSession.fermer(); }

    @Test void inclutLaVenteA23h59LeDernierJour() {
        LocalDateTime finJour = FIN.atTime(23, 59);
        candidats.add(candidat(ID_BOUTIQUE, StatutSousCommande.LIVREE, StatutPaiement.ACCEPTE,
                finJour, ligne(100L, 900L, "0.1000", "10000.00", "1000.00", "9000.00", finJour)));
        var releve = service.genererReleve(DEBUT, FIN);
        assertEquals(1, releve.lignes().size());
        assertEquals("Boutique Test", releve.nomBoutique());
        assertEquals(finJour, releve.lignes().get(0).datePaiement());
        assertEquals(DEBUT.atStartOfDay(), releveDao.debutInclus);
        assertEquals(FIN.plusDays(1).atStartOfDay(), releveDao.finExclusive);
    }

    @Test void paiementRefusePuisAccepteNeCompteLaLigneQuuneFois() {
        LocalDateTime paiement = LocalDateTime.of(2026, 10, 12, 10, 15);
        LigneReleve ligne = ligne(101L, 901L, "0.1000", "5000.00", "500.00", "4500.00", paiement);
        candidats.add(candidat(ID_BOUTIQUE, StatutSousCommande.PAYEE, StatutPaiement.REFUSE, paiement, ligne));
        candidats.add(candidat(ID_BOUTIQUE, StatutSousCommande.PAYEE, StatutPaiement.ACCEPTE, paiement, ligne));
        assertEquals(1, service.genererReleve(DEBUT, FIN).lignes().size());
        assertEquals(1, releveDao.nombreRequetes);
    }

    @Test void exclutUneCommandeAnnuleeEtUneAutreBoutique() {
        LocalDateTime paiement = LocalDateTime.of(2026, 10, 20, 12, 0);
        candidats.add(candidat(ID_BOUTIQUE, StatutSousCommande.ANNULEE, StatutPaiement.ACCEPTE,
                paiement, ligne(102L, 902L, "0.1000", "1000.00", "100.00", "900.00", paiement)));
        candidats.add(candidat(999L, StatutSousCommande.PAYEE, StatutPaiement.ACCEPTE,
                paiement, ligne(103L, 903L, "0.1000", "2000.00", "200.00", "1800.00", paiement)));
        assertTrue(service.genererReleve(DEBUT, FIN).lignes().isEmpty());
    }

    @Test void conserveLesTauxDifferentsEtCalculeLesTotauxParLigne() {
        LocalDateTime paiement = LocalDateTime.of(2026, 10, 21, 14, 30);
        candidats.add(candidat(ID_BOUTIQUE, StatutSousCommande.PAYEE, StatutPaiement.ACCEPTE,
                paiement, ligne(104L, 904L, "0.1000", "10000.00", "1000.00", "9000.00", paiement)));
        candidats.add(candidat(ID_BOUTIQUE, StatutSousCommande.PAYEE, StatutPaiement.ACCEPTE,
                paiement, ligne(104L, 905L, "0.2000", "20000.00", "4000.00", "16000.00", paiement)));
        var releve = service.genererReleve(DEBUT, FIN);
        assertEquals(2, releve.lignes().size());
        assertEquals(new BigDecimal("30000.00"), releve.chiffreAffairesBrut());
        assertEquals(new BigDecimal("5000.00"), releve.commissions());
        assertEquals(new BigDecimal("25000.00"), releve.netAReverser());
        assertEquals(new BigDecimal("0.1000"), releve.lignes().get(0).tauxCommission());
        assertEquals(new BigDecimal("0.2000"), releve.lignes().get(1).tauxCommission());
    }

    @Test void periodeSansVenteRetourneDesTotauxNulsEtUneListeVide() {
        var releve = service.genererReleve(DEBUT, FIN);
        assertEquals("Boutique Test", releve.nomBoutique());
        assertTrue(releve.lignes().isEmpty());
        assertEquals(new BigDecimal("0.00"), releve.chiffreAffairesBrut());
        assertEquals(new BigDecimal("0.00"), releve.commissions());
        assertEquals(new BigDecimal("0.00"), releve.netAReverser());
    }

    @Test void datesNullesOuInversesSontRefusees() {
        assertThrows(ReleveInvalideException.class, () -> service.genererReleve(null, FIN));
        assertThrows(ReleveInvalideException.class, () -> service.genererReleve(DEBUT, null));
        assertThrows(ReleveInvalideException.class, () -> service.genererReleve(FIN, DEBUT));
    }

    @Test void unCompteClientNePeutPasGenererDeReleve() {
        UtilisateurSession.ouvrir(new Utilisateur(7L, "Client", "c@test.sn", "hash", "sel",
                "770000000", Role.CLIENT, null));
        assertThrows(AccesInterditException.class, () -> service.genererReleve(DEBUT, FIN));
        assertEquals(0, releveDao.nombreRequetes);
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

    private static LigneReleve ligne(Long idCommande, Long idLigne, String taux, String brut,
                                     String commission, String net, LocalDateTime paiement) {
        return new LigneReleve(idCommande, idCommande + 1000, idLigne, paiement,
                idLigne + 1000, "Produit", 1, new BigDecimal(brut), new BigDecimal(brut),
                new BigDecimal(taux), new BigDecimal(commission), new BigDecimal(net), StatutSousCommande.PAYEE);
    }

    private static Candidat candidat(Long idBoutique, StatutSousCommande statut,
                                     StatutPaiement paiement, LocalDateTime date, LigneReleve ligne) {
        Long idVendeur = idBoutique.equals(ID_BOUTIQUE) ? ID_VENDEUR : 999L;
        return new Candidat(idVendeur, statut, paiement, date, ligne);
    }

    private final class FakeReleveDao implements ReleveDao {
        private LocalDateTime debutInclus;
        private LocalDateTime finExclusive;
        private int nombreRequetes;

        @Override public java.util.Optional<ReleveDonnees> charger(Connection cx, Long idVendeur,
                LocalDateTime debutInclus, LocalDateTime finExclusive) {
            this.debutInclus = debutInclus;
            this.finExclusive = finExclusive;
            nombreRequetes++;
            List<LigneReleve> lignes = candidats.stream()
                    .filter(c -> c.idVendeur().equals(idVendeur))
                    .filter(c -> c.paiement() == StatutPaiement.ACCEPTE)
                    .filter(c -> c.statutSousCommande() == StatutSousCommande.PAYEE
                            || c.statutSousCommande() == StatutSousCommande.EN_PREPARATION
                            || c.statutSousCommande() == StatutSousCommande.EXPEDIEE
                            || c.statutSousCommande() == StatutSousCommande.LIVREE)
                    .filter(c -> !c.datePaiement().isBefore(debutInclus) && c.datePaiement().isBefore(finExclusive))
                    .map(Candidat::ligne).toList();
            return idVendeur.equals(ID_VENDEUR)
                    ? java.util.Optional.of(new ReleveDonnees("Boutique Test", lignes))
                    : java.util.Optional.empty();
        }
    }

    private record Candidat(Long idVendeur, StatutSousCommande statutSousCommande,
                            StatutPaiement paiement, LocalDateTime datePaiement,
                            LigneReleve ligne) { }
}
