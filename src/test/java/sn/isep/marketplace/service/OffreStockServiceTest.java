package sn.isep.marketplace.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sn.isep.marketplace.dao.BoutiqueLectureDao;
import sn.isep.marketplace.dao.MouvementStockDao;
import sn.isep.marketplace.dao.OffreDao;
import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.EtatOffre;
import sn.isep.marketplace.modele.MouvementStock;
import sn.isep.marketplace.modele.Offre;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.StatutBoutique;
import sn.isep.marketplace.modele.TypeMouvement;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.exception.AccesDonneesException;
import sn.isep.marketplace.service.exception.AccesInterditException;
import sn.isep.marketplace.service.exception.ConflitVersionOffreException;
import sn.isep.marketplace.service.exception.OffreInvalideException;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class OffreStockServiceTest {
    private final AtomicInteger commits = new AtomicInteger();
    private final AtomicInteger rollbacks = new AtomicInteger();
    private final List<MouvementStock> mouvements = new ArrayList<>();
    private final List<String> alertes = new ArrayList<>();
    private Offre offre;
    private boolean conflitVersion;
    private boolean echecMouvement;
    private OffreService service;

    @BeforeEach void preparer() {
        commits.set(0); rollbacks.set(0); mouvements.clear(); alertes.clear();
        conflitVersion = false; echecMouvement = false;
        offre = new Offre(42L, new BigDecimal("1000.00"), 10, 2, 5, EtatOffre.NEUF,
                true, 0L, LocalDateTime.now(), 8L, 7L);
        OffreDao offreDao = new OffreDao() {
            public Offre enregistrer(Connection cx, Offre o) { throw new UnsupportedOperationException(); }
            public void modifier(Connection cx, Offre o) { }
            public Optional<Offre> trouverParId(Connection cx, Long id) {
                return id.equals(offre.getId()) ? Optional.of(offre) : Optional.empty();
            }
            public List<Offre> listerParBoutique(Connection cx, Long id) { return List.of(); }
            public List<Offre> listerParProduit(Connection cx, Long id) { return List.of(); }
            public List<Offre> listerDisponibles(Connection cx) { return List.of(); }
            public boolean existeOffre(Connection cx, Long b, Long p, EtatOffre e) { return false; }
            public boolean mettreAJourStock(Connection cx, Offre candidate) {
                if (conflitVersion) return false;
                offre.setStockPhysique(candidate.getStockPhysique());
                offre.setVersion(offre.getVersion() + 1);
                return true;
            }
            public List<Offre> listerSousSeuil(Connection cx, Long id) { return List.of(); }
        };
        BoutiqueLectureDao boutiqueDao = new BoutiqueLectureDao() {
            public Boutique enregistrer(Connection cx, Boutique b) { throw new UnsupportedOperationException(); }
            public void mettreAJour(Connection cx, Boutique b) { }
            public Optional<Boutique> trouverParId(Connection cx, Long id) {
                return Optional.of(new Boutique(7L, "Boutique", "", StatutBoutique.VALIDEE,
                        "", BigDecimal.ZERO, 1L));
            }
            public Optional<Boutique> trouverParProprietaire(Connection cx, Long id) { return Optional.empty(); }
            public List<Boutique> listerParStatut(Connection cx, StatutBoutique s, int p, int t) { return List.of(); }
        };
        MouvementStockDao mouvementDao = new MouvementStockDao() {
            public MouvementStock enregistrer(Connection cx, MouvementStock mouvement) throws SQLException {
                if (echecMouvement) throw new SQLException("échec volontaire");
                mouvements.add(mouvement); return mouvement;
            }
            public List<MouvementStock> listerParOffre(Connection cx, Long id, int offset, int taille) {
                return List.copyOf(mouvements);
            }
        };
        AtomicReference<Integer> stockAvant = new AtomicReference<>();
        AtomicReference<Long> versionAvant = new AtomicReference<>();
        service = new OffreService(offreDao, boutiqueDao, mouvementDao, () -> connexion(stockAvant, versionAvant), alertes::add);
        UtilisateurSession.ouvrir(new Utilisateur(1L, "Vendeur", "v@test.sn", "h", "s", "770000000", Role.VENDEUR, null));
    }

    private Connection connexion(AtomicReference<Integer> stockAvant, AtomicReference<Long> versionAvant) {
        return (Connection) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{Connection.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("setAutoCommit")) {
                        stockAvant.set(offre.getStockPhysique()); versionAvant.set(offre.getVersion());
                    } else if (method.getName().equals("commit")) commits.incrementAndGet();
                    else if (method.getName().equals("rollback")) {
                        rollbacks.incrementAndGet();
                        offre.setStockPhysique(stockAvant.get()); offre.setVersion(versionAvant.get());
                        mouvements.clear();
                    }
                    if (method.getReturnType() == boolean.class) return false;
                    if (method.getReturnType() == int.class) return 0;
                    if (method.getReturnType() == long.class) return 0L;
                    return null;
                });
    }

    @AfterEach void fermerSession() { UtilisateurSession.fermer(); }

    @Test void ajustementReussiEcritMouvementEtValideTransaction() {
        service.ajusterStock(42L, 15, "Réception de marchandises");
        assertEquals(15, offre.getStockPhysique());
        assertEquals(1, commits.get());
        assertEquals(TypeMouvement.ENTREE, mouvements.get(0).getType());
        assertEquals(5, mouvements.get(0).getQuantite());
        assertEquals("Réception de marchandises", mouvements.get(0).getCommentaire());
    }

    @Test void stockNegatifRefuse() {
        assertThrows(OffreInvalideException.class, () -> service.ajusterStock(42L, -1, "Correction"));
    }

    @Test void stockInferieurAuReserveRefuse() {
        assertThrows(OffreInvalideException.class, () -> service.ajusterStock(42L, 1, "Correction"));
    }

    @Test void offreDUnAutreVendeurRefusee() {
        UtilisateurSession.ouvrir(new Utilisateur(2L, "Autre", "a@test.sn", "h", "s", "770000000", Role.VENDEUR, null));
        assertThrows(AccesInterditException.class, () -> service.ajusterStock(42L, 15, "Correction"));
    }

    @Test void conflitDeVersionRefuseEtRollback() {
        conflitVersion = true;
        assertThrows(ConflitVersionOffreException.class, () -> service.ajusterStock(42L, 15, "Correction"));
        assertEquals(1, rollbacks.get());
        assertEquals(10, offre.getStockPhysique());
    }

    @Test void echecMouvementAnnuleMiseAJourDuStock() {
        echecMouvement = true;
        assertThrows(AccesDonneesException.class, () -> service.ajusterStock(42L, 15, "Correction"));
        assertEquals(1, rollbacks.get());
        assertEquals(10, offre.getStockPhysique());
        assertTrue(mouvements.isEmpty());
    }

    @Test void alerteJournaliseeQuandStockDisponiblePasseSousSeuil() {
        service.ajusterStock(42L, 6, "Correction");
        assertEquals(1, alertes.size());
        assertTrue(alertes.get(0).contains("offre 42"));
    }
}
