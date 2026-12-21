package sn.isep.marketplace.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sn.isep.marketplace.dao.BoutiqueLectureDao;
import sn.isep.marketplace.dao.CommandeDao;
import sn.isep.marketplace.dao.ExpeditionDao;
import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.Commande;
import sn.isep.marketplace.modele.EvenementSuivi;
import sn.isep.marketplace.modele.Expedition;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.StatutBoutique;
import sn.isep.marketplace.modele.StatutCommande;
import sn.isep.marketplace.modele.StatutLivraison;
import sn.isep.marketplace.modele.StatutSousCommande;
import sn.isep.marketplace.modele.SousCommande;
import sn.isep.marketplace.modele.SousCommandeExpedition;
import sn.isep.marketplace.modele.SousCommandeVendeur;
import sn.isep.marketplace.modele.FiltreSousCommandes;
import sn.isep.marketplace.modele.Utilisateur;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ExpeditionServiceTest {
    private final Map<Long, SousCommandeExpedition> sousCommandes = new HashMap<>();
    private final Map<Long, Expedition> expeditions = new HashMap<>();
    private final List<EvenementSuivi> evenements = new ArrayList<>();
    private final AtomicInteger commits = new AtomicInteger();
    private final AtomicInteger rollbacks = new AtomicInteger();
    private final Long idVendeur = 41L;
    private final Long idBoutique = 51L;
    private final Long idCommande = 61L;
    private final Long idSousCommande = 71L;
    private FakeExpeditionDao expeditionDao;
    private FakeCommandeDao commandeDao;
    private ExpeditionService service;

    @BeforeEach void preparer() {
        sousCommandes.clear(); expeditions.clear(); evenements.clear();
        commits.set(0); rollbacks.set(0);
        sousCommandes.put(idSousCommande, sousCommande(idSousCommande, idCommande, idBoutique,
                StatutSousCommande.PAYEE));
        expeditionDao = new FakeExpeditionDao();
        commandeDao = new FakeCommandeDao();
        BoutiqueLectureDao boutiqueDao = new BoutiqueLectureDao() {
            public Boutique enregistrer(Connection cx, Boutique boutique) { throw new UnsupportedOperationException(); }
            public void mettreAJour(Connection cx, Boutique boutique) { }
            public Optional<Boutique> trouverParId(Connection cx, Long id) { return boutique(idBoutique, idVendeur); }
            public Optional<Boutique> trouverParProprietaire(Connection cx, Long id) {
                return id == idVendeur ? boutique(idBoutique, idVendeur) : Optional.empty();
            }
            public List<Boutique> listerParStatut(Connection cx, StatutBoutique statut, int page, int taille) { return List.of(); }
        };
        service = new ExpeditionService(expeditionDao, commandeDao, boutiqueDao,
                new TransporteurSimuleur(true), this::connexion);
        UtilisateurSession.ouvrir(vendeur());
    }

    @AfterEach void fermerSession() { UtilisateurSession.fermer(); }

    @Test void demarrePreparationEtExpedieAvecUnSeulEvenement() {
        service.demarrerPreparation(idSousCommande);
        assertEquals(StatutSousCommande.EN_PREPARATION, sousCommandes.get(idSousCommande).statut());
        assertTrue(expeditions.isEmpty(), "La préparation ne doit pas créer d'expédition.");

        Expedition expedition = service.expedier(idSousCommande, "Louma Express", "TRK-001");
        assertEquals(StatutSousCommande.EXPEDIEE, sousCommandes.get(idSousCommande).statut());
        assertEquals(StatutLivraison.EXPEDIEE, expedition.getStatut());
        assertNotNull(expedition.getDateExpedition());
        assertEquals(1, evenements.size());
        assertEquals(StatutLivraison.EXPEDIEE, evenements.get(0).getStatut());
    }

    @Test void refuseLesTransitionsHorsOrdre() {
        assertThrows(RuntimeException.class, () -> service.expedier(idSousCommande, "Transporteur", "TRK-1"));
        assertEquals(StatutSousCommande.PAYEE, sousCommandes.get(idSousCommande).statut());
        assertTrue(expeditions.isEmpty());
    }

    @Test void refuseUneDeuxiemeExpedition() {
        service.demarrerPreparation(idSousCommande);
        service.expedier(idSousCommande, "Transporteur", "TRK-1");
        assertThrows(sn.isep.marketplace.service.exception.ExpeditionDejaExistanteException.class,
                () -> service.expedier(idSousCommande, "Autre transporteur", "TRK-2"));
        assertEquals(1, expeditions.size());
        assertEquals(1, evenements.size());
    }

    @Test void refuseLaSousCommandeDuneAutreBoutique() {
        sousCommandes.put(idSousCommande, sousCommande(idSousCommande, idCommande, 999L,
                StatutSousCommande.PAYEE));
        assertThrows(sn.isep.marketplace.service.exception.AccesInterditException.class,
                () -> service.demarrerPreparation(idSousCommande));
        assertEquals(StatutSousCommande.PAYEE, sousCommandes.get(idSousCommande).statut());
    }

    @Test void annuleLaTransactionSiLevenementNePeutPasEtreEcrit() {
        service.demarrerPreparation(idSousCommande);
        expeditionDao.echouerEcritureEvenement = true;
        assertThrows(RuntimeException.class,
                () -> service.expedier(idSousCommande, "Transporteur", "TRK-1"));
        assertEquals(1, rollbacks.get());
    }

    @Test void avanceLeSuiviUnEvenementParAppelEtTermineLaCommandeSelonRg12() {
        service.demarrerPreparation(idSousCommande);
        Expedition expedition = service.expedier(idSousCommande, "Transporteur", "TRK-1");
        assertEquals(StatutLivraison.EN_TRANSIT, service.avancerSuivi(idSousCommande).getStatut());
        assertEquals(StatutSousCommande.EXPEDIEE, sousCommandes.get(idSousCommande).statut());
        assertEquals(StatutLivraison.LIVREE, service.avancerSuivi(idSousCommande).getStatut());
        assertEquals(StatutSousCommande.LIVREE, sousCommandes.get(idSousCommande).statut());
        assertEquals(StatutCommande.LIVREE, commandeDao.commande.getStatut());
        assertEquals(3, evenements.size());
        assertThrows(RuntimeException.class, () -> service.avancerSuivi(idSousCommande));
    }

    @Test void unEchecDeLivraisonEstEnregistreSansChangerLeStatutDeLaSousCommande() {
        service.demarrerPreparation(idSousCommande);
        ExpeditionService serviceEchec = new ExpeditionService(expeditionDao, commandeDao,
                new BoutiqueLectureDao() {
                    public Boutique enregistrer(Connection cx, Boutique boutique) { throw new UnsupportedOperationException(); }
                    public void mettreAJour(Connection cx, Boutique boutique) { }
                    public Optional<Boutique> trouverParId(Connection cx, Long id) { return boutique(idBoutique, idVendeur); }
                    public Optional<Boutique> trouverParProprietaire(Connection cx, Long id) {
                        return id == idVendeur ? boutique(idBoutique, idVendeur) : Optional.empty();
                    }
                    public List<Boutique> listerParStatut(Connection cx, StatutBoutique statut, int page, int taille) { return List.of(); }
                }, new TransporteurSimuleur(false), this::connexion);
        Expedition expedition = serviceEchec.expedier(idSousCommande, "Transporteur", "TRK-2");
        assertEquals(StatutLivraison.EN_TRANSIT, serviceEchec.avancerSuivi(idSousCommande).getStatut());
        assertEquals(StatutLivraison.ECHEC, serviceEchec.avancerSuivi(idSousCommande).getStatut());
        assertEquals(StatutSousCommande.EXPEDIEE, sousCommandes.get(idSousCommande).statut());
        assertEquals(StatutLivraison.ECHEC, expeditions.get(expedition.getId()).getStatut());
    }

    @Test void numeroDeSuiviRespecteLeFormatEtDeuxGenerationsSontDifferentes() {
        TransporteurSimuleur simulateur = new TransporteurSimuleur();
        String premier = simulateur.genererNumeroSuivi(idSousCommande);
        String second = simulateur.genererNumeroSuivi(idSousCommande);
        String motif = "SUI-" + idSousCommande + "-"
                + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-[0-9]{4}";
        assertTrue(premier.matches(motif));
        assertTrue(second.matches(motif));
        assertNotEquals(premier, second);
    }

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

    private final class FakeExpeditionDao implements ExpeditionDao {
        private boolean echouerEcritureEvenement;
        public Optional<SousCommandeExpedition> verrouillerSousCommande(Connection cx, Long id) {
            return Optional.ofNullable(sousCommandes.get(id));
        }
        public void modifierStatutSousCommande(Connection cx, Long id, StatutSousCommande statut) {
            SousCommandeExpedition ancienne = sousCommandes.get(id);
            sousCommandes.put(id, sousCommande(id, ancienne.idCommande(), ancienne.idBoutique(), statut));
        }
        public Optional<Expedition> verrouillerParId(Connection cx, Long id) {
            return Optional.ofNullable(expeditions.get(id));
        }
        public Optional<Expedition> trouverParSousCommande(Connection cx, Long id) {
            return expeditions.values().stream().filter(e -> e.getIdSousCommande().equals(id)).findFirst();
        }
        public Expedition enregistrer(Connection cx, Expedition expedition) throws SQLException {
            if (trouverParSousCommande(cx, expedition.getIdSousCommande()).isPresent()) {
                throw new SQLException("duplicate", "23000", 1062);
            }
            expedition.setId((long) expeditions.size() + 1);
            expeditions.put(expedition.getId(), expedition);
            return expedition;
        }
        public void modifierStatut(Connection cx, Expedition expedition) { expeditions.put(expedition.getId(), expedition); }
        public EvenementSuivi enregistrerEvenement(Connection cx, EvenementSuivi evenement) throws SQLException {
            if (echouerEcritureEvenement) throw new SQLException("Échec simulé d'écriture d'événement.");
            evenement.setId((long) evenements.size() + 1);
            evenements.add(evenement);
            return evenement;
        }
        public List<EvenementSuivi> listerEvenements(Connection cx, Long id) {
            return evenements.stream().filter(e -> e.getIdExpedition().equals(id)).toList();
        }
        public boolean appartientAuClient(Connection cx, Long idSous, Long idClient) { return false; }
    }

    private final class FakeCommandeDao implements CommandeDao {
        private Commande commande = creerCommandeAvec(new SousCommande(idSousCommande, idBoutique,
                LocalDateTime.now(), StatutSousCommande.PAYEE));
        public Commande enregistrer(Connection cx, Commande c) { throw new UnsupportedOperationException(); }
        public Optional<Commande> trouverParId(Connection cx, Long id) { return Optional.of(commande); }
        public Optional<Commande> verrouillerParId(Connection cx, Long id) {
            List<SousCommande> actuelles = sousCommandes.values().stream()
                    .filter(sc -> sc.idCommande().equals(id)).map(sc -> new SousCommande(sc.id(), sc.idBoutique(),
                            sc.dateCreation(), sc.statut())).toList();
            commande = creerCommandeAvec(actuelles);
            return Optional.of(commande);
        }
        public List<Commande> listerParUtilisateur(Connection cx, Long id, int page, int taille) { return List.of(); }
        public List<SousCommandeVendeur> listerSousCommandesParBoutique(Connection cx, Long id, FiltreSousCommandes filtre, int page, int taille) { return List.of(); }
        public void mettreAJourStatuts(Connection cx, Commande c) { commande = c; }
        public List<Long> listerIdsExpires(Connection cx, LocalDateTime maintenant, int limite) { return List.of(); }
    }

    private static SousCommandeExpedition sousCommande(Long id, Long idCommande, Long idBoutique,
                                                       StatutSousCommande statut) {
        return new SousCommandeExpedition(id, idCommande, idBoutique, LocalDateTime.now(), statut);
    }

    private static Optional<Boutique> boutique(Long id, Long proprietaire) {
        return Optional.of(new Boutique(id, "Boutique", "", StatutBoutique.VALIDEE, "", null, proprietaire));
    }

    private static Utilisateur vendeur() {
        return new Utilisateur(41L, "Vendeur", "v@test.sn", "hash", "sel", "770000000", Role.VENDEUR, null);
    }

    private static Commande creerCommandeAvec(SousCommande... sousCommandes) {
        return creerCommandeAvec(List.of(sousCommandes));
    }

    private static Commande creerCommandeAvec(List<SousCommande> sousCommandes) {
        Commande commande = new Commande(1L, "Client", "Dakar", "Plateau", null);
        commande.setId(61L);
        commande.marquerPayee();
        for (SousCommande sousCommande : sousCommandes) commande.ajouterSousCommande(sousCommande);
        return commande;
    }
}
