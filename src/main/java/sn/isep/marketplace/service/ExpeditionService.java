package sn.isep.marketplace.service;

import sn.isep.marketplace.dao.BoutiqueLectureDao;
import sn.isep.marketplace.dao.CommandeDao;
import sn.isep.marketplace.dao.ExpeditionDao;
import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.Commande;
import sn.isep.marketplace.modele.EvenementSuivi;
import sn.isep.marketplace.modele.Expedition;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.StatutLivraison;
import sn.isep.marketplace.modele.StatutSousCommande;
import sn.isep.marketplace.modele.SousCommande;
import sn.isep.marketplace.modele.SousCommandeExpedition;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.exception.AccesDonneesException;
import sn.isep.marketplace.service.exception.AccesInterditException;
import sn.isep.marketplace.service.exception.BoutiqueInvalideException;
import sn.isep.marketplace.service.exception.CommandeInvalideException;
import sn.isep.marketplace.service.exception.ExpeditionDejaExistanteException;
import sn.isep.marketplace.util.ConnexionBd;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public class ExpeditionService {
    private final ExpeditionDao expeditionDao;
    private final CommandeDao commandeDao;
    private final BoutiqueLectureDao boutiqueDao;
    private final TransporteurSimule transporteur;
    private final Supplier<Connection> ouvrirConnexion;

    public ExpeditionService(ExpeditionDao expeditionDao, CommandeDao commandeDao,
                             BoutiqueLectureDao boutiqueDao, TransporteurSimule transporteur,
                             ConnexionBd db) {
        this(expeditionDao, commandeDao, boutiqueDao, transporteur, () -> ouvrir(db));
    }

    ExpeditionService(ExpeditionDao expeditionDao, CommandeDao commandeDao,
                      BoutiqueLectureDao boutiqueDao, TransporteurSimule transporteur,
                      Supplier<Connection> ouvrirConnexion) {
        this.expeditionDao = expeditionDao;
        this.commandeDao = commandeDao;
        this.boutiqueDao = boutiqueDao;
        this.transporteur = transporteur;
        this.ouvrirConnexion = ouvrirConnexion;
    }

    /** Passe PAYEE à EN_PREPARATION sans créer d'expédition. */
    public void demarrerPreparation(Long idSousCommande) {
        Utilisateur vendeur = vendeurConnecte();
        validerId(idSousCommande, "sous-commande");
        avecTransaction("Impossible de démarrer la préparation de la sous-commande.", cx -> {
            SousCommandeExpedition sousCommande = verrouillerEtVerifierVendeur(cx, vendeur, idSousCommande);
            transitionner(sousCommande, StatutSousCommande.EN_PREPARATION);
            expeditionDao.modifierStatutSousCommande(cx, idSousCommande, StatutSousCommande.EN_PREPARATION);
            return null;
        });
    }

    /** Crée l'expédition, passe la sous-commande à EXPEDIEE et enregistre son premier événement. */
    public Expedition expedier(Long idSousCommande, String transporteurNom, String numeroSuivi) {
        Utilisateur vendeur = vendeurConnecte();
        validerId(idSousCommande, "sous-commande");
        validerTexte(transporteurNom, "Le nom du transporteur est obligatoire.", 120);
        validerTexte(numeroSuivi, "Le numéro de suivi est obligatoire.", 190);
        try {
            return avecTransaction("Impossible d'enregistrer l'expédition.", cx -> {
                SousCommandeExpedition sousCommande = verrouillerEtVerifierVendeur(cx, vendeur, idSousCommande);
                if (expeditionDao.trouverParSousCommande(cx, idSousCommande).isPresent()) {
                    throw dejaExpediee();
                }
                transitionner(sousCommande, StatutSousCommande.EXPEDIEE);
                LocalDateTime maintenant = LocalDateTime.now();
                Expedition expedition = new Expedition(transporteurNom.trim(), numeroSuivi.trim(), maintenant,
                        StatutLivraison.EXPEDIEE, idSousCommande);
                try {
                    expeditionDao.enregistrer(cx, expedition);
                } catch (SQLException e) {
                    if (estViolationUnique(e)) throw dejaExpediee();
                    throw e;
                }
                expeditionDao.modifierStatutSousCommande(cx, idSousCommande, StatutSousCommande.EXPEDIEE);
                expeditionDao.enregistrerEvenement(cx, new EvenementSuivi(maintenant,
                        StatutLivraison.EXPEDIEE, "Le colis a été confié au transporteur "
                        + transporteurNom.trim() + ".", expedition.getId()));
                return expedition;
            });
        } catch (ExpeditionDejaExistanteException e) {
            throw e;
        }
    }

    /** Génère un numéro de suivi suggéré pour le formulaire vendeur. */
    public String genererNumeroSuivi(Long idSousCommande) {
        vendeurConnecte();
        validerId(idSousCommande, "sous-commande");
        return transporteur.genererNumeroSuivi(idSousCommande);
    }

    /** Ajoute un seul événement de simulation à chaque appel. */
    public EvenementSuivi avancerSuivi(Long idSousCommande) {
        Utilisateur vendeur = vendeurConnecte();
        validerId(idSousCommande, "sous-commande");
        return avecTransaction("Impossible d'avancer le suivi de l'expédition.", cx -> {
            SousCommandeExpedition sousCommande = verrouillerEtVerifierVendeur(cx, vendeur, idSousCommande);
            Expedition existante = expeditionDao.trouverParSousCommande(cx, idSousCommande)
                    .orElseThrow(() -> new CommandeInvalideException("Aucune expédition n'existe pour cette sous-commande."));
            Expedition expedition = expeditionDao.verrouillerParId(cx, existante.getId())
                    .orElseThrow(() -> new CommandeInvalideException("Expédition introuvable."));
            EvenementSuivi evenement = transporteur.avancer(expedition);
            expedition.avancerA(evenement.getStatut());
            expeditionDao.modifierStatut(cx, expedition);
            expeditionDao.enregistrerEvenement(cx, evenement);

            if (evenement.getStatut() == StatutLivraison.LIVREE) {
                transitionner(sousCommande, StatutSousCommande.LIVREE);
                expeditionDao.modifierStatutSousCommande(cx, sousCommande.id(), StatutSousCommande.LIVREE);
                Commande commande = commandeDao.verrouillerParId(cx, sousCommande.idCommande())
                        .orElseThrow(() -> new CommandeInvalideException("Commande parente introuvable."));
                commande.recalculerStatut();
                commandeDao.mettreAJourStatuts(cx, commande);
            }
            return evenement;
        });
    }

    /** Historique visible uniquement par le vendeur de la boutique concernée. */
    public List<EvenementSuivi> listerHistoriqueVendeur(Long idSousCommande) {
        Utilisateur vendeur = vendeurConnecte();
        validerId(idSousCommande, "sous-commande");
        return avecTransaction("Impossible de récupérer l'historique du suivi.", cx -> {
            verrouillerEtVerifierVendeur(cx, vendeur, idSousCommande);
            Optional<Expedition> expedition = expeditionDao.trouverParSousCommande(cx, idSousCommande);
            return expedition.map(value -> {
                try {
                    return expeditionDao.listerEvenements(cx, value.getId());
                } catch (SQLException e) {
                    throw new AccesDonneesException("Impossible de récupérer l'historique du suivi.", e);
                }
            }).orElseGet(List::of);
        });
    }

    /** Historique de suivi accessible au client propriétaire de la commande parente. */
    public List<EvenementSuivi> listerHistoriqueClient(Long idSousCommande) {
        Utilisateur client = clientConnecte();
        validerId(idSousCommande, "sous-commande");
        return avecConnexion("Impossible de récupérer l'historique du suivi.", cx -> {
            if (!expeditionDao.appartientAuClient(cx, idSousCommande, client.getId())) {
                throw new AccesInterditException("Vous ne pouvez pas consulter le suivi d'une commande qui ne vous appartient pas.");
            }
            Optional<Expedition> expedition = expeditionDao.trouverParSousCommande(cx, idSousCommande);
            return expedition.map(value -> {
                try {
                    return expeditionDao.listerEvenements(cx, value.getId());
                } catch (SQLException e) {
                    throw new AccesDonneesException("Impossible de récupérer l'historique du suivi.", e);
                }
            }).orElseGet(List::of);
        });
    }

    private SousCommandeExpedition verrouillerEtVerifierVendeur(Connection cx, Utilisateur vendeur,
                                                                 Long idSousCommande) throws SQLException {
        SousCommandeExpedition sousCommande = expeditionDao.verrouillerSousCommande(cx, idSousCommande)
                .orElseThrow(() -> new CommandeInvalideException("Sous-commande introuvable."));
        Boutique boutique = boutiqueDao.trouverParProprietaire(cx, vendeur.getId())
                .orElseThrow(() -> new BoutiqueInvalideException("Votre boutique est introuvable."));
        if (!boutique.getId().equals(sousCommande.idBoutique())) {
            throw new AccesInterditException("Cette sous-commande appartient à une autre boutique.");
        }
        return sousCommande;
    }

    private static void transitionner(SousCommandeExpedition sousCommande, StatutSousCommande suivant) {
        SousCommande modele = new SousCommande(sousCommande.id(), sousCommande.idBoutique(),
                sousCommande.dateCreation(), sousCommande.statut());
        modele.changerStatut(suivant);
    }

    private static ExpeditionDejaExistanteException dejaExpediee() {
        return new ExpeditionDejaExistanteException("Une expédition existe déjà pour cette sous-commande.");
    }

    private static void validerTexte(String texte, String message, int maximum) {
        if (texte == null || texte.isBlank()) throw new CommandeInvalideException(message);
        if (texte.trim().length() > maximum) {
            throw new CommandeInvalideException("La valeur ne doit pas dépasser " + maximum + " caractères.");
        }
    }

    private static void validerId(Long id, String nom) {
        if (id == null || id <= 0) throw new CommandeInvalideException("L'identifiant de " + nom + " est invalide.");
    }

    private static Utilisateur vendeurConnecte() {
        Utilisateur utilisateur = UtilisateurSession.getUtilisateurConnecte().orElse(null);
        if (utilisateur == null || utilisateur.getId() == null || utilisateur.getRole() != Role.VENDEUR) {
            throw new AccesInterditException("Connectez-vous avec un compte vendeur pour gérer les expéditions.");
        }
        return utilisateur;
    }

    private static Utilisateur clientConnecte() {
        Utilisateur utilisateur = UtilisateurSession.getUtilisateurConnecte().orElse(null);
        if (utilisateur == null || utilisateur.getId() == null || utilisateur.getRole() != Role.CLIENT) {
            throw new AccesInterditException("Connectez-vous avec un compte client pour consulter le suivi.");
        }
        return utilisateur;
    }

    private <T> T avecConnexion(String message, Operation<T> operation) {
        try (Connection cx = ouvrirConnexion.get()) {
            return operation.executer(cx);
        } catch (SQLException e) {
            throw new AccesDonneesException(message, e);
        }
    }

    private <T> T avecTransaction(String message, Operation<T> operation) {
        try (Connection cx = ouvrirConnexion.get()) {
            cx.setAutoCommit(false);
            try {
                T resultat = operation.executer(cx);
                cx.commit();
                return resultat;
            } catch (SQLException e) {
                rollback(cx, e);
                throw new AccesDonneesException(message, e);
            } catch (RuntimeException e) {
                rollback(cx, e);
                throw e;
            }
        } catch (SQLException e) {
            throw new AccesDonneesException(message, e);
        }
    }

    private static boolean estViolationUnique(SQLException e) {
        for (SQLException cause = e; cause != null; cause = cause.getNextException()) {
            if (cause.getErrorCode() == 1062 || "23505".equals(cause.getSQLState())) return true;
        }
        return false;
    }

    private static Connection ouvrir(ConnexionBd db) {
        try { return db.ouvrir(); }
        catch (SQLException e) { throw new AccesDonneesException("Impossible d'ouvrir la connexion à la base.", e); }
    }

    private static void rollback(Connection cx, Exception cause) {
        try { cx.rollback(); }
        catch (SQLException e) { cause.addSuppressed(e); }
    }

    @FunctionalInterface
    private interface Operation<T> { T executer(Connection cx) throws SQLException; }
}
