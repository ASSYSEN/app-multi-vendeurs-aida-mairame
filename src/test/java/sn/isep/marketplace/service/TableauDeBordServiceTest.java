package sn.isep.marketplace.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sn.isep.marketplace.dao.ReleveDao;
import sn.isep.marketplace.dao.ReleveDonnees;
import sn.isep.marketplace.dao.TableauDeBordDao;
import sn.isep.marketplace.modele.LigneReleve;
import sn.isep.marketplace.modele.OffreSousSeuil;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.StatutSousCommande;
import sn.isep.marketplace.modele.TableauDeBordAdmin;
import sn.isep.marketplace.modele.TableauDeBordVendeur;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.exception.AccesInterditException;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class TableauDeBordServiceTest {
    private static final Long ID_VENDEUR = 41L;
    private static final ZoneId ZONE = ZoneId.of("Africa/Dakar");
    private static final Clock HORLOGE = Clock.fixed(Instant.parse("2026-12-20T12:00:00Z"), ZONE);
    private final List<LigneReleve> lignes = new ArrayList<>();
    private final FakeTableauDao tableauDao = new FakeTableauDao();
    private TableauDeBordService tableauService;
    private ReleveService releveService;

    @BeforeEach void preparer() {
        lignes.clear();
        tableauDao.debutMois = null;
        tableauDao.finMois = null;
        tableauService = new TableauDeBordService(tableauDao, this::connexion, HORLOGE);
        releveService = new ReleveService(new FakeReleveDao(), this::connexion);
    }

    @AfterEach void fermerSession() { UtilisateurSession.fermer(); }

    @Test void chiffreAffairesVendeurEstEgalAuBrutDuReleveDuMemeMois() {
        UtilisateurSession.ouvrir(utilisateur(Role.VENDEUR));
        lignes.add(ligne(10L, "1000.00", LocalDateTime.of(2026, 12, 1, 0, 0), StatutSousCommande.PAYEE));
        lignes.add(ligne(11L, "2500.00", LocalDateTime.of(2026, 12, 31, 23, 59), StatutSousCommande.LIVREE));
        lignes.add(ligne(12L, "9000.00", LocalDateTime.of(2027, 1, 1, 0, 0), StatutSousCommande.PAYEE));
        lignes.add(ligne(13L, "4000.00", LocalDateTime.of(2026, 12, 10, 8, 0), StatutSousCommande.ANNULEE));

        TableauDeBordVendeur tableau = tableauService.chargerVendeur();
        var releve = releveService.genererReleve(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));

        assertEquals(new BigDecimal("3500.00"), tableau.chiffreAffairesMois());
        assertEquals(releve.chiffreAffairesBrut(), tableau.chiffreAffairesMois());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 0), tableauDao.debutMois);
        assertEquals(LocalDateTime.of(2027, 1, 1, 0, 0), tableauDao.finMois);
    }

    @Test void refuseUnRoleAutreQueVendeurPourLeTableauVendeur() {
        UtilisateurSession.ouvrir(utilisateur(Role.CLIENT));
        assertThrows(AccesInterditException.class, () -> tableauService.chargerVendeur());
        assertFalse(tableauDao.vendeurAppelee);
    }

    @Test void refuseUnRoleAutreQuAdminPourLeTableauAdmin() {
        UtilisateurSession.ouvrir(utilisateur(Role.VENDEUR));
        assertThrows(AccesInterditException.class, () -> tableauService.chargerAdmin());
        assertFalse(tableauDao.adminAppelee);
    }

    @Test void exposeLesIndicateursAdminAgreges() {
        UtilisateurSession.ouvrir(utilisateur(Role.ADMIN));
        tableauDao.adminResultat = new TableauDeBordAdmin(3, new BigDecimal("9700.00"), new BigDecimal("800.00"));
        TableauDeBordAdmin resultat = tableauService.chargerAdmin();
        assertEquals(3, resultat.boutiquesAValider());
        assertEquals(new BigDecimal("9700.00"), resultat.commissionsPercuesTotal());
        assertEquals(new BigDecimal("800.00"), resultat.commissionsPercuesMois());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 0), tableauDao.debutMois);
        assertEquals(LocalDateTime.of(2027, 1, 1, 0, 0), tableauDao.finMois);
    }

    @Test void retourneUneListeAlerteBorneeA10Offres() {
        UtilisateurSession.ouvrir(utilisateur(Role.VENDEUR));
        tableauDao.offres = java.util.stream.IntStream.range(0, 10)
                .mapToObj(i -> new OffreSousSeuil((long) i + 1, "Produit " + i, 1, 5)).toList();
        TableauDeBordVendeur resultat = tableauService.chargerVendeur();
        assertEquals(10, resultat.offresEnAlerte().size());
        assertEquals(12, resultat.offresSousSeuil());
    }

    private static Utilisateur utilisateur(Role role) {
        return new Utilisateur(1L, "Compte", "compte@test.sn", "hash", "sel", "770000000", role, null);
    }

    private static LigneReleve ligne(long id, String brut, LocalDateTime date, StatutSousCommande statut) {
        BigDecimal montant = new BigDecimal(brut);
        BigDecimal commission = montant.movePointLeft(1).setScale(2);
        return new LigneReleve(id, id + 1000, id + 2000, date, id + 3000, "Produit " + id, 1,
                montant, montant, new BigDecimal("0.1000"), commission, montant.subtract(commission), statut);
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

    private final class FakeReleveDao implements ReleveDao {
        @Override public Optional<ReleveDonnees> charger(Connection cx, Long idVendeur,
                LocalDateTime debut, LocalDateTime fin) {
            return Optional.of(new ReleveDonnees("Boutique", lignes.stream()
                    .filter(ligne -> !ligne.datePaiement().isBefore(debut) && ligne.datePaiement().isBefore(fin))
                    .filter(ligne -> ligne.statutSousCommande() == StatutSousCommande.PAYEE
                            || ligne.statutSousCommande() == StatutSousCommande.EN_PREPARATION
                            || ligne.statutSousCommande() == StatutSousCommande.EXPEDIEE
                            || ligne.statutSousCommande() == StatutSousCommande.LIVREE)
                    .toList()));
        }
    }

    private final class FakeTableauDao implements TableauDeBordDao {
        private LocalDateTime debutMois;
        private LocalDateTime finMois;
        private boolean vendeurAppelee;
        private boolean adminAppelee;
        private List<OffreSousSeuil> offres = List.of();
        private TableauDeBordAdmin adminResultat = new TableauDeBordAdmin(0,
                new BigDecimal("0.00"), new BigDecimal("0.00"));

        @Override public Optional<TableauDeBordVendeur> chargerVendeur(Connection cx, Long idVendeur,
                LocalDateTime debut, LocalDateTime fin) {
            vendeurAppelee = true;
            debutMois = debut;
            finMois = fin;
            BigDecimal ca = lignes.stream()
                    .filter(ligne -> !ligne.datePaiement().isBefore(debut) && ligne.datePaiement().isBefore(fin))
                    .filter(ligne -> ligne.statutSousCommande() == StatutSousCommande.PAYEE
                            || ligne.statutSousCommande() == StatutSousCommande.EN_PREPARATION
                            || ligne.statutSousCommande() == StatutSousCommande.EXPEDIEE
                            || ligne.statutSousCommande() == StatutSousCommande.LIVREE)
                    .map(LigneReleve::montantBrut).reduce(BigDecimal.ZERO, BigDecimal::add);
            return Optional.of(new TableauDeBordVendeur(2, 12, ca, offres));
        }

        @Override public TableauDeBordAdmin chargerAdmin(Connection cx, LocalDateTime debut, LocalDateTime fin) {
            adminAppelee = true;
            debutMois = debut;
            finMois = fin;
            return adminResultat;
        }
    }
}
