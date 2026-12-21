package sn.isep.marketplace.service;

import sn.isep.marketplace.dao.BoutiqueLectureDao;
import sn.isep.marketplace.dao.CategorieDao;
import sn.isep.marketplace.dao.CommandeDao;
import sn.isep.marketplace.dao.OffreDao;
import sn.isep.marketplace.dao.PanierDao;
import sn.isep.marketplace.dao.ProduitLectureDaoTemporaire;
import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.Categorie;
import sn.isep.marketplace.modele.Commande;
import sn.isep.marketplace.modele.LigneCommande;
import sn.isep.marketplace.modele.LignePanier;
import sn.isep.marketplace.modele.Offre;
import sn.isep.marketplace.modele.Panier;
import sn.isep.marketplace.modele.Produit;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.StatutBoutique;
import sn.isep.marketplace.modele.StatutCommande;
import sn.isep.marketplace.modele.SousCommande;
import sn.isep.marketplace.modele.SousCommandeVendeur;
import sn.isep.marketplace.modele.FiltreSousCommandes;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.exception.AccesDonneesException;
import sn.isep.marketplace.service.exception.AccesInterditException;
import sn.isep.marketplace.service.exception.BoutiqueInvalideException;
import sn.isep.marketplace.service.exception.CategorieIntrouvableException;
import sn.isep.marketplace.service.exception.CommandeInvalideException;
import sn.isep.marketplace.service.exception.OffreIntrouvableException;
import sn.isep.marketplace.service.exception.PanierInvalideException;
import sn.isep.marketplace.service.exception.ProduitInvalideException;
import sn.isep.marketplace.service.exception.StockInsuffisantException;
import sn.isep.marketplace.util.ConnexionBd;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/** Création transactionnelle des commandes à partir du panier client. */
public class CommandeService {
    private static final BigDecimal TAUX_DEFAUT = new BigDecimal("0.10");
    private static final int TAILLE_MAX_HISTORIQUE = 50;

    private final PanierDao panierDao;
    private final CommandeDao commandeDao;
    private final OffreDao offreDao;
    private final ProduitLectureDaoTemporaire produitDao;
    private final CategorieDao categorieDao;
    private final BoutiqueLectureDao boutiqueDao;
    private final Supplier<Connection> ouvrirConnexion;

    public CommandeService(PanierDao panierDao, CommandeDao commandeDao, OffreDao offreDao,
                           ProduitLectureDaoTemporaire produitDao, CategorieDao categorieDao,
                           BoutiqueLectureDao boutiqueDao, ConnexionBd db) {
        this(panierDao, commandeDao, offreDao, produitDao, categorieDao, boutiqueDao,
                () -> ouvrir(db));
    }

    CommandeService(PanierDao panierDao, CommandeDao commandeDao, OffreDao offreDao,
                    ProduitLectureDaoTemporaire produitDao, CategorieDao categorieDao,
                    BoutiqueLectureDao boutiqueDao, Supplier<Connection> ouvrirConnexion) {
        this.panierDao = panierDao;
        this.commandeDao = commandeDao;
        this.offreDao = offreDao;
        this.produitDao = produitDao;
        this.categorieDao = categorieDao;
        this.boutiqueDao = boutiqueDao;
        this.ouvrirConnexion = ouvrirConnexion;
    }

    /** Réserve le stock, crée les sous-commandes par boutique et vide le panier, atomiquement. */
    public Commande commanderDepuisPanier(String destinataire, String ville, String quartier,
                                          String indications) {
        Utilisateur client = clientConnecte();
        validerAdresse(destinataire, ville, quartier, indications);
        return avecTransaction("Impossible de créer la commande.", cx -> {
            expirerCommandesEnRetard(cx, LocalDateTime.now());
            Panier panier = panierDao.trouverParUtilisateur(cx, client.getId())
                    .orElseThrow(() -> new PanierInvalideException("Votre panier est vide."));
            if (panier.estVide()) {
                throw new PanierInvalideException("Votre panier est vide.");
            }

            Map<Long, SousCommande> sousCommandesParBoutique = new LinkedHashMap<>();
            for (LignePanier ligne : panier.getLignes()) {
                Offre offre = offreDao.trouverParId(cx, ligne.getIdOffre())
                        .orElseThrow(() -> new OffreIntrouvableException(ligne.getIdOffre()));
                validerOffreCommandable(cx, offre, ligne.getQuantite());

                Produit produit = produitDao.trouverParId(cx, offre.getProduitId())
                        .orElseThrow(() -> new ProduitInvalideException("Le produit de cette offre est introuvable."));
                Categorie categorie = categorieDao.trouverParId(cx, produit.getCategorieId())
                        .orElseThrow(() -> new CategorieIntrouvableException(produit.getCategorieId()));
                Boutique boutique = boutiqueDao.trouverParId(cx, offre.getBoutiqueId())
                        .orElseThrow(() -> new BoutiqueInvalideException("La boutique de cette offre est introuvable."));

                BigDecimal tauxCommission = determinerTauxCommission(boutique, categorie);
                LigneCommande ligneCommande = new LigneCommande(
                        offre.getId(), ligne.getQuantite(), offre.getPrix(), tauxCommission);
                SousCommande sousCommande = sousCommandesParBoutique.computeIfAbsent(
                        boutique.getId(), SousCommande::new);
                sousCommande.ajouterLigne(ligneCommande);

                offre.reserverStock(ligne.getQuantite());
                if (!offreDao.mettreAJourStock(cx, offre)) {
                    throw new StockInsuffisantException(
                            "Le stock vient d'être modifié. Actualisez le panier puis réessayez.");
                }
            }

            Commande commande = new Commande(client.getId(), destinataire.trim(), ville.trim(),
                    quartier.trim(), normaliserIndications(indications));
            for (SousCommande sousCommande : sousCommandesParBoutique.values()) {
                commande.ajouterSousCommande(sousCommande);
            }
            commandeDao.enregistrer(cx, commande);

            panier.vider();
            panierDao.sauvegarderLignes(cx, panier);
            return commande;
        });
    }

    /** Historique client ; les commandes échues libèrent leur stock réservé avant lecture. */
    public List<Commande> listerMesCommandes(int page, int taille) {
        Utilisateur client = clientConnecte();
        if (page < 0 || taille <= 0) {
            throw new CommandeInvalideException("La page doit être positive ou nulle et la taille positive.");
        }
        int tailleDemandee = Math.min(taille, TAILLE_MAX_HISTORIQUE);
        return avecTransaction("Impossible de récupérer vos commandes.", cx -> {
            expirerCommandesEnRetard(cx, LocalDateTime.now());
            return commandeDao.listerParUtilisateur(cx, client.getId(), page, tailleDemandee);
        });
    }

    /** Charge les sous-commandes d'une commande appartenant au client connecté. */
    public Commande trouverMaCommande(Long idCommande) {
        Utilisateur client = clientConnecte();
        if (idCommande == null || idCommande <= 0) {
            throw new CommandeInvalideException("L'identifiant de commande est invalide.");
        }
        return avecTransaction("Impossible de récupérer le détail de la commande.", cx -> {
            Commande commande = commandeDao.trouverParId(cx, idCommande)
                    .orElseThrow(() -> new CommandeInvalideException("Commande introuvable."));
            if (!client.getId().equals(commande.getIdUtilisateur())) {
                throw new AccesInterditException("Vous ne pouvez pas consulter cette commande.");
            }
            return commande;
        });
    }

    /** Historique vendeur, toujours limité à la boutique du compte connecté. */
    public List<SousCommandeVendeur> listerMesSousCommandes(int page, int taille,
                                                            FiltreSousCommandes filtre) {
        Utilisateur vendeur = vendeurConnecte();
        if (page < 0 || taille <= 0) {
            throw new CommandeInvalideException("La page doit être positive ou nulle et la taille positive.");
        }
        if (filtre == null) throw new CommandeInvalideException("Le filtre de sous-commandes est obligatoire.");
        int tailleDemandee = Math.min(taille, TAILLE_MAX_HISTORIQUE);
        return avecTransaction("Impossible de récupérer les sous-commandes de votre boutique.", cx -> {
            Boutique boutique = boutiqueDao.trouverParProprietaire(cx, vendeur.getId())
                    .orElseThrow(() -> new BoutiqueInvalideException("Votre boutique est introuvable."));
            if (boutique.getStatut() != StatutBoutique.VALIDEE) {
                throw new BoutiqueInvalideException("Votre boutique n'est pas validée.");
            }
            return commandeDao.listerSousCommandesParBoutique(cx, boutique.getId(), filtre, page, tailleDemandee);
        });
    }

    /** EF-19, RG-11 : le client annule sa commande tant qu'aucune sous-commande n'est expédiée. */
    public Commande annulerCommande(Long idCommande) {
        Utilisateur client = clientConnecte();
        return avecTransaction("Impossible d'annuler la commande.", cx -> {
            Commande commande = commandeDao.verrouillerParId(cx, idCommande)
                    .orElseThrow(() -> new CommandeInvalideException("Commande introuvable."));
            if (!commande.getIdUtilisateur().equals(client.getId())) {
                throw new AccesInterditException("Cette commande n'est pas la vôtre.");
            }
            boolean etaitPayee = commande.getStatut() == StatutCommande.PAYEE;

            commande.annuler(); // RG-11 vérifiée dans le modèle

            // Libération du stock réservé (EF-14), comme dans expirerCommandesEnRetard
            for (SousCommande sousCommande : commande.getSousCommandes()) {
                for (LigneCommande ligne : sousCommande.getLignes()) {
                    Offre offre = offreDao.trouverParId(cx, ligne.getIdOffre())
                            .orElseThrow(() -> new OffreIntrouvableException(ligne.getIdOffre()));
                    offre.libererStock(ligne.getQuantite());
                    if (!offreDao.mettreAJourStock(cx, offre)) {
                        throw new StockInsuffisantException(
                                "Le stock a changé pendant l'annulation. Réessayez.");
                    }
                }
            }
            commandeDao.mettreAJourStatuts(cx, commande);

            if (etaitPayee) {
                // EF-24 : remboursement total, à brancher avec le service de paiement,
                // dans cette même transaction.
            }
            return commande;
        });
    }
    private void validerOffreCommandable(Connection cx, Offre offre, int quantite) throws SQLException {
        if (!offre.isActif()) {
            throw new CommandeInvalideException("Une offre de votre panier n'est plus active.");
        }
        Boutique boutique = boutiqueDao.trouverParId(cx, offre.getBoutiqueId())
                .orElseThrow(() -> new BoutiqueInvalideException("Boutique introuvable."));
        if (boutique.getStatut() != StatutBoutique.VALIDEE) {
            throw new CommandeInvalideException("Une boutique de votre panier n'est plus validée.");
        }
        if (quantite <= 0 || quantite > offre.stockDisponible()) {
            throw new StockInsuffisantException(
                    "Stock insuffisant pour l'offre " + offre.getId() + " : "
                            + offre.stockDisponible() + " unité(s) disponible(s).");
        }
    }

    /** Le taux boutique personnalisé prime ; sinon on applique celui de la catégorie, ou zéro. */
    static BigDecimal determinerTauxCommission(Boutique boutique, Categorie categorie) {
        BigDecimal taux = boutique.getTauxCommission() != null
                ? boutique.getTauxCommission()
                : categorie.getTauxCommission() != null ? categorie.getTauxCommission() : TAUX_DEFAUT;
        if (taux.compareTo(BigDecimal.ZERO) < 0 || taux.compareTo(BigDecimal.ONE) > 0) {
            throw new CommandeInvalideException("Le taux de commission configuré est invalide.");
        }
        return taux;
    }

    private void expirerCommandesEnRetard(Connection cx, LocalDateTime maintenant) throws SQLException {
        List<Long> idsExpires = commandeDao.listerIdsExpires(cx, maintenant, TAILLE_MAX_HISTORIQUE);
        for (Long idCommande : idsExpires) {
            Optional<Commande> trouvee = commandeDao.trouverParId(cx, idCommande);
            if (trouvee.isEmpty()) {
                continue;
            }
            Commande commande = trouvee.get();
            if (!commande.estExpiree(maintenant)) {
                continue;
            }
            commande.expirer();
            for (SousCommande sousCommande : commande.getSousCommandes()) {
                for (LigneCommande ligne : sousCommande.getLignes()) {
                    Offre offre = offreDao.trouverParId(cx, ligne.getIdOffre())
                            .orElseThrow(() -> new OffreIntrouvableException(ligne.getIdOffre()));
                    offre.libererStock(ligne.getQuantite());
                    if (!offreDao.mettreAJourStock(cx, offre)) {
                        throw new StockInsuffisantException(
                                "Le stock a changé pendant la libération d'une commande expirée.");
                    }
                }
            }
            commandeDao.mettreAJourStatuts(cx, commande);
        }
    }

    private static void validerAdresse(String destinataire, String ville,
                                       String quartier, String indications) {
        exigerTexte(destinataire, "Le nom du destinataire est obligatoire.");
        exigerTexte(ville, "La ville de livraison est obligatoire.");
        exigerTexte(quartier, "Le quartier de livraison est obligatoire.");
        verifierLongueur(destinataire, 120, "Le nom du destinataire ne doit pas dépasser 120 caractères.");
        verifierLongueur(ville, 100, "La ville ne doit pas dépasser 100 caractères.");
        verifierLongueur(quartier, 120, "Le quartier ne doit pas dépasser 120 caractères.");
        if (indications != null && indications.trim().length() > 255) {
            throw new CommandeInvalideException("Les indications ne doivent pas dépasser 255 caractères.");
        }
    }

    private static void exigerTexte(String valeur, String message) {
        if (valeur == null || valeur.isBlank()) {
            throw new CommandeInvalideException(message);
        }
    }

    private static void verifierLongueur(String valeur, int limite, String message) {
        if (valeur.trim().length() > limite) {
            throw new CommandeInvalideException(message);
        }
    }

    private static String normaliserIndications(String indications) {
        return indications == null || indications.isBlank() ? null : indications.trim();
    }

    private static Utilisateur clientConnecte() {
        Utilisateur utilisateur = UtilisateurSession.getUtilisateurConnecte().orElse(null);
        if (utilisateur == null || utilisateur.getId() == null || utilisateur.getRole() != Role.CLIENT) {
            throw new AccesInterditException("Connectez-vous avec un compte client pour commander.");
        }
        return utilisateur;
    }

    private static Utilisateur vendeurConnecte() {
        Utilisateur utilisateur = UtilisateurSession.getUtilisateurConnecte().orElse(null);
        if (utilisateur == null || utilisateur.getId() == null || utilisateur.getRole() != Role.VENDEUR) {
            throw new AccesInterditException("Connectez-vous avec un compte vendeur pour consulter les sous-commandes.");
        }
        return utilisateur;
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

    private static Connection ouvrir(ConnexionBd db) {
        try { return db.ouvrir(); }
        catch (SQLException e) { throw new AccesDonneesException("Impossible d'ouvrir la connexion à la base.", e); }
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
