package sn.isep.marketplace.service;

import sn.isep.marketplace.dao.BoutiqueLectureDao;
import sn.isep.marketplace.dao.OffreDao;
import sn.isep.marketplace.dao.PanierDao;
import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.Offre;
import sn.isep.marketplace.modele.Panier;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.StatutBoutique;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.exception.AccesDonneesException;
import sn.isep.marketplace.service.exception.AccesInterditException;
import sn.isep.marketplace.service.exception.BoutiqueInvalideException;
import sn.isep.marketplace.service.exception.OffreIntrouvableException;
import sn.isep.marketplace.service.exception.PanierInvalideException;
import sn.isep.marketplace.service.exception.StockInsuffisantException;
import sn.isep.marketplace.util.ConnexionBd;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

/** Règles métier du panier client. Les quantités du panier ne réservent pas encore le stock. */
public class PanierService {
    private final PanierDao panierDao;
    private final OffreDao offreDao;
    private final BoutiqueLectureDao boutiqueDao;
    private final ConnexionBd db;

    public PanierService(PanierDao panierDao, OffreDao offreDao,
                         BoutiqueLectureDao boutiqueDao, ConnexionBd db) {
        this.panierDao = panierDao;
        this.offreDao = offreDao;
        this.boutiqueDao = boutiqueDao;
        this.db = db;
    }

    public Panier obtenirPanier() {
        Utilisateur client = clientConnecte();
        return avecConnexion("Impossible de récupérer le panier.", cx ->
                panierDao.trouverParUtilisateur(cx, client.getId())
                        .orElseGet(() -> new Panier(client.getId())));
    }

    public void ajouterOffre(Long idOffre, int quantite) {
        Utilisateur client = clientConnecte();
        validerIdOffre(idOffre);
        if (quantite <= 0) {
            throw new PanierInvalideException("La quantité à ajouter doit être positive.");
        }
        avecTransaction("Impossible d'ajouter cette offre au panier.", cx -> {
            Offre offre = chargerOffreDisponible(cx, idOffre);
            Panier panier = chargerOuCreer(cx, client.getId());
            int quantiteExistante = panier.getLignes().stream()
                    .filter(ligne -> idOffre.equals(ligne.getIdOffre()))
                    .mapToInt(ligne -> ligne.getQuantite())
                    .findFirst().orElse(0);
            int nouvelleQuantite;
            try {
                nouvelleQuantite = Math.addExact(quantiteExistante, quantite);
            } catch (ArithmeticException e) {
                throw new PanierInvalideException("La quantité demandée est trop grande.");
            }
            verifierStock(offre, nouvelleQuantite);
            panier.ajouterOffre(idOffre, quantite);
            panierDao.sauvegarderLignes(cx, panier);
            return null;
        });
    }

    public void modifierQuantite(Long idOffre, int quantite) {
        Utilisateur client = clientConnecte();
        validerIdOffre(idOffre);
        if (quantite <= 0) {
            throw new PanierInvalideException("La quantité doit être positive. Utilisez Retirer pour supprimer l'offre.");
        }
        avecTransaction("Impossible de modifier la quantité du panier.", cx -> {
            Panier panier = chargerExistant(cx, client.getId());
            Offre offre = chargerOffreDisponible(cx, idOffre);
            verifierStock(offre, quantite);
            panier.modifierQuantite(idOffre, quantite);
            panierDao.sauvegarderLignes(cx, panier);
            return null;
        });
    }

    public void retirerOffre(Long idOffre) {
        Utilisateur client = clientConnecte();
        validerIdOffre(idOffre);
        avecTransaction("Impossible de retirer l'offre du panier.", cx -> {
            Panier panier = chargerExistant(cx, client.getId());
            panier.retirerOffre(idOffre);
            panierDao.sauvegarderLignes(cx, panier);
            return null;
        });
    }

    public void vider() {
        Utilisateur client = clientConnecte();
        avecTransaction("Impossible de vider le panier.", cx -> {
            Optional<Panier> trouve = panierDao.trouverParUtilisateur(cx, client.getId());
            if (trouve.isPresent()) {
                Panier panier = trouve.get();
                panier.vider();
                panierDao.sauvegarderLignes(cx, panier);
            }
            return null;
        });
    }

    private Panier chargerOuCreer(Connection cx, Long idUtilisateur) throws SQLException {
        Optional<Panier> trouve = panierDao.trouverParUtilisateur(cx, idUtilisateur);
        if (trouve.isPresent()) {
            return trouve.get();
        }
        return panierDao.enregistrer(cx, new Panier(idUtilisateur));
    }

    private Panier chargerExistant(Connection cx, Long idUtilisateur) throws SQLException {
        return panierDao.trouverParUtilisateur(cx, idUtilisateur)
                .orElseThrow(() -> new PanierInvalideException("Votre panier est vide."));
    }

    private Offre chargerOffreDisponible(Connection cx, Long idOffre) throws SQLException {
        Offre offre = offreDao.trouverParId(cx, idOffre)
                .orElseThrow(() -> new OffreIntrouvableException(idOffre));
        if (!offre.isActif()) {
            throw new PanierInvalideException("Cette offre n'est plus active.");
        }
        Boutique boutique = boutiqueDao.trouverParId(cx, offre.getBoutiqueId())
                .orElseThrow(() -> new BoutiqueInvalideException("La boutique de cette offre est introuvable."));
        if (boutique.getStatut() != StatutBoutique.VALIDEE) {
            throw new PanierInvalideException("Cette boutique n'est plus autorisée à vendre.");
        }
        return offre;
    }

    private static void verifierStock(Offre offre, int quantite) {
        if (quantite > offre.stockDisponible()) {
            throw new StockInsuffisantException(
                    "Stock insuffisant : " + offre.stockDisponible() + " unité(s) disponible(s).");
        }
    }

    private static Utilisateur clientConnecte() {
        Utilisateur utilisateur = UtilisateurSession.getUtilisateurConnecte().orElse(null);
        if (utilisateur == null || utilisateur.getId() == null || !utilisateur.getRole().peutAcheter()) {
            throw new AccesInterditException("Connectez-vous avec un compte client pour gérer le panier.");
        }
        return utilisateur;
    }

    private static void validerIdOffre(Long idOffre) {
        if (idOffre == null || idOffre <= 0) {
            throw new PanierInvalideException("L'identifiant de l'offre est invalide.");
        }
    }

    private <T> T avecConnexion(String message, Operation<T> operation) {
        try (Connection cx = db.ouvrir()) {
            return operation.executer(cx);
        } catch (SQLException e) {
            throw new AccesDonneesException(message, e);
        }
    }

    private <T> T avecTransaction(String message, Operation<T> operation) {
        try (Connection cx = db.ouvrir()) {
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

    private static void rollback(Connection cx, Exception cause) {
        try {
            cx.rollback();
        } catch (SQLException e) {
            cause.addSuppressed(e);
        }
    }

    @FunctionalInterface
    private interface Operation<T> {
        T executer(Connection cx) throws SQLException;
    }
}
