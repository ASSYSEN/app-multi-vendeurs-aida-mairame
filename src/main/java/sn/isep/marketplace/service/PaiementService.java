package sn.isep.marketplace.service;

import sn.isep.marketplace.dao.CommandeDao;
import sn.isep.marketplace.dao.MouvementStockDao;
import sn.isep.marketplace.dao.OffreDao;
import sn.isep.marketplace.dao.PaiementDao;
import sn.isep.marketplace.modele.Commande;
import sn.isep.marketplace.modele.LigneCommande;
import sn.isep.marketplace.modele.MethodePaiement;
import sn.isep.marketplace.modele.MouvementStock;
import sn.isep.marketplace.modele.Offre;
import sn.isep.marketplace.modele.Paiement;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.StatutCommande;
import sn.isep.marketplace.modele.StatutPaiement;
import sn.isep.marketplace.modele.SousCommande;
import sn.isep.marketplace.modele.TypeMouvement;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.exception.AccesDonneesException;
import sn.isep.marketplace.service.exception.AccesInterditException;
import sn.isep.marketplace.service.exception.CommandeInvalideException;
import sn.isep.marketplace.service.exception.OffreIntrouvableException;
import sn.isep.marketplace.service.exception.PaiementTransactionException;
import sn.isep.marketplace.service.exception.StockInsuffisantException;
import sn.isep.marketplace.util.ConnexionBd;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.FileHandler;
import java.util.logging.Logger;

public class PaiementService {
    private final PaiementDao paiementDao;
    private final CommandeDao commandeDao;
    private final OffreDao offreDao;
    private final MouvementStockDao mouvementDao;
    private final PasserellePaiement passerelle;
    private final Supplier<Connection> ouvrirConnexion;
    private final Consumer<String> journalIncident;

    public PaiementService(PaiementDao paiementDao, CommandeDao commandeDao, OffreDao offreDao,
                           MouvementStockDao mouvementDao, PasserellePaiement passerelle, ConnexionBd db) {
        this(paiementDao, commandeDao, offreDao, mouvementDao, passerelle,
                () -> ouvrir(db), PaiementService::journaliserIncident);
    }

    PaiementService(PaiementDao paiementDao, CommandeDao commandeDao, OffreDao offreDao,
                    MouvementStockDao mouvementDao, PasserellePaiement passerelle,
                    Supplier<Connection> ouvrirConnexion, Consumer<String> journalIncident) {
        this.paiementDao = paiementDao;
        this.commandeDao = commandeDao;
        this.offreDao = offreDao;
        this.mouvementDao = mouvementDao;
        this.passerelle = passerelle;
        this.ouvrirConnexion = ouvrirConnexion;
        this.journalIncident = journalIncident;
    }

    public Paiement payer(Long idCommande, MethodePaiement methode) {
        Utilisateur client = clientConnecte();
        if (idCommande == null || idCommande <= 0) throw new CommandeInvalideException("L'identifiant de commande est invalide.");
        if (methode == null) throw new CommandeInvalideException("La méthode de paiement est obligatoire.");
        String reference = "CMD-" + idCommande;

        boolean[] passerelleAcceptee = {false};
        try {
            try {
                return avecTransaction("Impossible d'enregistrer le paiement.", cx -> {
                    Commande commande = commandeDao.verrouillerParId(cx, idCommande)
                            .orElseThrow(() -> new CommandeInvalideException("Commande introuvable."));
                    if (!client.getId().equals(commande.getIdUtilisateur())) {
                        throw new AccesInterditException("Vous ne pouvez pas payer la commande d'un autre client.");
                    }
                    Paiement paiementExistant = paiementDao.trouverParReference(cx, reference).orElse(null);
                    if (paiementExistant != null) return paiementExistant;
                    LocalDateTime maintenant = LocalDateTime.now();
                    if (commande.getStatut() != StatutCommande.EN_ATTENTE
                            || !commande.getDateExpiration().isAfter(maintenant)) {
                        throw new CommandeInvalideException("Cette commande n'est plus en attente de paiement ou a expiré.");
                    }
                    BigDecimal montant = commande.getMontantTotal();
                    if (montant == null || montant.signum() <= 0) {
                        throw new CommandeInvalideException("Le montant de la commande doit être positif.");
                    }
                    boolean accepte = passerelle.accepter(montant, methode, reference);
                    if (!accepte) {
                        return paiementDao.enregistrer(cx, new Paiement(montant, LocalDateTime.now(), null,
                                StatutPaiement.REFUSE, methode, idCommande));
                    }
                    passerelleAcceptee[0] = true;
                    Paiement paiement;
                    try {
                        paiement = paiementDao.enregistrer(cx, new Paiement(montant, LocalDateTime.now(), reference,
                                StatutPaiement.ACCEPTE, methode, idCommande));
                    } catch (SQLException e) {
                        if (estViolationUnique(e)) throw new ReferencePaiementDupliquee(reference);
                        throw e;
                    }
                    confirmerStocks(commande, idCommande, cx);
                    commande.marquerPayee();
                    commandeDao.mettreAJourStatuts(cx, commande);
                    return paiement;
                });
            } catch (ReferencePaiementDupliquee doublon) {
                Paiement existant = lirePaiement(doublon.reference);
                if (existant != null) return existant;
                throw new CommandeInvalideException("La référence de paiement existe déjà, mais son paiement est introuvable.");
            }
        } catch (RuntimeException e) {
            if (passerelleAcceptee[0]) {
                try {
                    journalIncident.accept("Paiement accepté pour " + reference
                            + "; transaction base échouée, remboursement requis. Cause : " + e.getMessage());
                } catch (RuntimeException ignored) {
                    // La journalisation ne doit pas masquer l'échec d'enregistrement.
                }
                throw new PaiementTransactionException(idCommande, e);
            }
            throw e;
        }
    }

    private void confirmerStocks(Commande commande, Long idCommande, Connection cx) throws SQLException {
        for (SousCommande sousCommande : commande.getSousCommandes()) {
            for (LigneCommande ligne : sousCommande.getLignes()) {
                Offre offre = offreDao.trouverParId(cx, ligne.getIdOffre())
                        .orElseThrow(() -> new OffreIntrouvableException(ligne.getIdOffre()));
                offre.confirmerSortie(ligne.getQuantite());
                if (!offreDao.mettreAJourStock(cx, offre)) {
                    throw new StockInsuffisantException("Le stock a changé pendant le paiement. Réessayez.");
                }
                mouvementDao.enregistrer(cx, new MouvementStock(TypeMouvement.SORTIE,
                        ligne.getQuantite(), "Paiement commande " + idCommande, offre.getId()));
            }
        }
    }

    private Paiement lirePaiement(String reference) {
        try (Connection cx = ouvrirConnexion.get()) {
            return paiementDao.trouverParReference(cx, reference).orElse(null);
        } catch (SQLException e) {
            throw new AccesDonneesException("Impossible de vérifier la référence du paiement.", e);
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

    private static Utilisateur clientConnecte() {
        Utilisateur utilisateur = UtilisateurSession.getUtilisateurConnecte().orElse(null);
        if (utilisateur == null || utilisateur.getId() == null || utilisateur.getRole() != Role.CLIENT) {
            throw new AccesInterditException("Connectez-vous avec un compte client pour payer.");
        }
        return utilisateur;
    }

    private static Connection ouvrir(ConnexionBd db) {
        try { return db.ouvrir(); }
        catch (SQLException e) { throw new AccesDonneesException("Impossible d'ouvrir la connexion à la base.", e); }
    }

    private static void rollback(Connection cx, Exception cause) {
        try { cx.rollback(); }
        catch (SQLException e) { cause.addSuppressed(e); }
    }

    private static void journaliserIncident(String message) {
        FileHandler handler = null;
        try {
            Path fichier = Path.of("logs", "paiements-a-rembourser.log");
            Files.createDirectories(fichier.getParent());
            Logger journal = Logger.getLogger("sn.isep.marketplace.paiement.incident");
            handler = new FileHandler(fichier.toString(), true);
            handler.setFormatter(new java.util.logging.SimpleFormatter());
            journal.addHandler(handler); journal.setUseParentHandlers(false); journal.severe(message);
            journal.removeHandler(handler);
        } catch (Exception ignored) {
            // Une erreur de journalisation ne doit pas masquer l'incident de paiement.
        } finally { if (handler != null) handler.close(); }
    }

    private static final class ReferencePaiementDupliquee extends RuntimeException {
        private final String reference;
        private ReferencePaiementDupliquee(String reference) { this.reference = reference; }
    }

    @FunctionalInterface private interface Operation<T> { T executer(Connection cx) throws SQLException; }
}
