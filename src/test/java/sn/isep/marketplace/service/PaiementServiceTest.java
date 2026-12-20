package sn.isep.marketplace.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sn.isep.marketplace.dao.CommandeDao;
import sn.isep.marketplace.dao.MouvementStockDao;
import sn.isep.marketplace.dao.OffreDao;
import sn.isep.marketplace.dao.PaiementDao;
import sn.isep.marketplace.modele.Commande;
import sn.isep.marketplace.modele.EtatOffre;
import sn.isep.marketplace.modele.LigneCommande;
import sn.isep.marketplace.modele.MethodePaiement;
import sn.isep.marketplace.modele.MouvementStock;
import sn.isep.marketplace.modele.Offre;
import sn.isep.marketplace.modele.Paiement;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.StatutCommande;
import sn.isep.marketplace.modele.StatutPaiement;
import sn.isep.marketplace.modele.SousCommande;
import sn.isep.marketplace.modele.SousCommandeVendeur;
import sn.isep.marketplace.modele.FiltreSousCommandes;
import sn.isep.marketplace.modele.Utilisateur;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class PaiementServiceTest {
    private Commande commande;
    private Offre offre;
    private final Map<String, Paiement> paiements = new HashMap<>();
    private final List<MouvementStock> mouvements = new ArrayList<>();
    private final AtomicInteger appelsPasserelle = new AtomicInteger();
    private final List<Paiement> paiementsEnregistres = new ArrayList<>();
    private boolean accepterPasserelle = true;
    private PaiementService service;

    @BeforeEach void preparer() {
        paiements.clear(); paiementsEnregistres.clear(); mouvements.clear(); appelsPasserelle.set(0);
        accepterPasserelle = true;
        commande = new Commande(5L, "Client", "Dakar", "Plateau", null);
        commande.setId(99L);
        SousCommande sousCommande = new SousCommande(7L);
        sousCommande.ajouterLigne(new LigneCommande(8L, 2, new BigDecimal("500.00"), new BigDecimal("0.1000")));
        commande.ajouterSousCommande(sousCommande);
        offre = new Offre(8L, new BigDecimal("500.00"), 5, 2, 1, EtatOffre.NEUF,
                true, 0L, LocalDateTime.now(), 2L, 7L);

        CommandeDao commandeDao = new CommandeDao() {
            public Commande enregistrer(Connection cx, Commande c) { throw new UnsupportedOperationException(); }
            public Optional<Commande> trouverParId(Connection cx, Long id) { return Optional.of(commande); }
            public Optional<Commande> verrouillerParId(Connection cx, Long id) { return Optional.of(commande); }
            public List<Commande> listerParUtilisateur(Connection cx, Long id, int page, int taille) { return List.of(); }
            public List<SousCommandeVendeur> listerSousCommandesParBoutique(Connection cx, Long id, FiltreSousCommandes filtre, int page, int taille) { return List.of(); }
            public void mettreAJourStatuts(Connection cx, Commande c) { }
            public List<Long> listerIdsExpires(Connection cx, LocalDateTime maintenant, int limite) { return List.of(); }
        };
        OffreDao offreDao = new OffreDao() {
            public Offre enregistrer(Connection cx, Offre o) { throw new UnsupportedOperationException(); }
            public void modifier(Connection cx, Offre o) { }
            public Optional<Offre> trouverParId(Connection cx, Long id) { return Optional.of(offre); }
            public List<Offre> listerParBoutique(Connection cx, Long id) { return List.of(); }
            public List<Offre> listerParProduit(Connection cx, Long id) { return List.of(); }
            public List<Offre> listerDisponibles(Connection cx) { return List.of(); }
            public boolean existeOffre(Connection cx, Long b, Long p, EtatOffre e) { return false; }
            public boolean mettreAJourStock(Connection cx, Offre o) { o.setVersion(o.getVersion() + 1); return true; }
            public List<Offre> listerSousSeuil(Connection cx, Long id) { return List.of(); }
        };
        PaiementDao paiementDao = new PaiementDao() {
            public Paiement enregistrer(Connection cx, Paiement p) throws SQLException {
                if (p.getReferenceTransaction() != null && paiements.containsKey(p.getReferenceTransaction())) {
                    throw new SQLException("duplicate", "23000", 1062);
                }
                p.setId((long) paiements.size() + 1);
                paiementsEnregistres.add(p);
                if (p.getReferenceTransaction() != null) paiements.put(p.getReferenceTransaction(), p);
                return p;
            }
            public Optional<Paiement> trouverParReference(Connection cx, String reference) {
                return Optional.ofNullable(paiements.get(reference));
            }
        };
        MouvementStockDao mouvementDao = new MouvementStockDao() {
            public MouvementStock enregistrer(Connection cx, MouvementStock m) { mouvements.add(m); return m; }
            public List<MouvementStock> listerParOffre(Connection cx, Long id, int offset, int taille) { return List.copyOf(mouvements); }
        };
        PasserellePaiement passerelle = (montant, methode, cle) -> {
            appelsPasserelle.incrementAndGet();
            assertEquals(new BigDecimal("1000.00"), montant);
            assertEquals("CMD-99", cle);
            return accepterPasserelle;
        };
        service = new PaiementService(paiementDao, commandeDao, offreDao, mouvementDao,
                passerelle, this::connexion, message -> { });
        UtilisateurSession.ouvrir(new Utilisateur(5L, "Client", "c@test.sn", "h", "s", "770000000", Role.CLIENT, null));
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

    @AfterEach void fermerSession() { UtilisateurSession.fermer(); }

    @Test void paiementAccepteConfirmeLeStockEtEstIdempotent() {
        Paiement premier = service.payer(99L, MethodePaiement.WAVE);
        Paiement second = service.payer(99L, MethodePaiement.WAVE);
        assertEquals(StatutPaiement.ACCEPTE, premier.getStatut());
        assertEquals("CMD-99", premier.getReferenceTransaction());
        assertNotNull(premier.getDatePaiement());
        assertSame(premier, second);
        assertEquals(1, appelsPasserelle.get());
        assertEquals(StatutCommande.PAYEE, commande.getStatut());
        assertEquals(3, offre.getStockPhysique());
        assertEquals(0, offre.getStockReserve());
        assertEquals(1, mouvements.size());
        assertEquals("Paiement commande 99", mouvements.get(0).getCommentaire());
    }

    @Test void paiementRefuseEstEnregistreSansReferenceEtSansConfirmerLeStock() {
        accepterPasserelle = false;
        Paiement paiement = service.payer(99L, MethodePaiement.WAVE);
        assertEquals(StatutPaiement.REFUSE, paiement.getStatut());
        assertNull(paiement.getReferenceTransaction());
        assertNotNull(paiement.getDatePaiement());
        assertEquals(StatutCommande.EN_ATTENTE, commande.getStatut());
        assertEquals(5, offre.getStockPhysique());
        assertEquals(2, offre.getStockReserve());
        assertTrue(mouvements.isEmpty());
        assertEquals(1, paiementsEnregistres.size());
    }
}
