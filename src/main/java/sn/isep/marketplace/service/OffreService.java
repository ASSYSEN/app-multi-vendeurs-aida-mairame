package sn.isep.marketplace.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.FileHandler;
import java.util.logging.Logger;
import java.nio.file.Files;
import java.nio.file.Path;
import sn.isep.marketplace.util.ConnexionBd;

import sn.isep.marketplace.dao.OffreDao;
import sn.isep.marketplace.dao.BoutiqueLectureDao;
import sn.isep.marketplace.dao.MouvementStockDao;
import sn.isep.marketplace.dao.MouvementStockDaoJdbc;
import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.MouvementStock;
import sn.isep.marketplace.modele.Offre;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.StatutBoutique;
import sn.isep.marketplace.modele.TypeMouvement;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.exception.AccesDonneesException;
import sn.isep.marketplace.service.exception.AccesInterditException;
import sn.isep.marketplace.service.exception.BoutiqueInvalideException;
import sn.isep.marketplace.service.exception.OffreDejaExistanteException;
import sn.isep.marketplace.service.exception.OffreIntrouvableException;
import sn.isep.marketplace.service.exception.OffreInvalideException;
import sn.isep.marketplace.service.exception.ConflitVersionOffreException;

public class OffreService {
    private final OffreDao dao;
    private final BoutiqueLectureDao boutiqueDao;
    private final Supplier<Connection> ouvrirConnexion;
    private final MouvementStockDao mouvementDao;
    private final Consumer<String> journalAlerte;
    private static final String MESSAGE_DOUBLON = "Une offre existe déjà pour ce produit, cette boutique et cet état.";

    public OffreService(OffreDao dao, BoutiqueLectureDao boutiqueDao, ConnexionBd db) {
        this(dao, boutiqueDao, new MouvementStockDaoJdbc(), () -> ouvrir(db), OffreService::ecrireAlerteDansJournal);
    }

    public OffreService(OffreDao dao, BoutiqueLectureDao boutiqueDao,
                        MouvementStockDao mouvementDao, ConnexionBd db) {
        this(dao, boutiqueDao, mouvementDao, () -> ouvrir(db), OffreService::ecrireAlerteDansJournal);
    }

    OffreService(OffreDao dao, BoutiqueLectureDao boutiqueDao, MouvementStockDao mouvementDao,
                 Supplier<Connection> ouvrirConnexion, Consumer<String> journalAlerte) {
        this.dao = dao;
        this.boutiqueDao = boutiqueDao;
        this.mouvementDao = mouvementDao;
        this.ouvrirConnexion = ouvrirConnexion;
        this.journalAlerte = journalAlerte;
    }

    public Offre creer(Offre offre) {
        Utilisateur vendeur = vendeurConnecte();
        validerOffre(offre);
        return avecTransaction("Impossible de créer l'offre.", cx -> {
            Boutique boutique;
            Offre offreAEnregistrer = offre;
            if (offre.getBoutiqueId() == null) {
                boutique = boutiqueDao.trouverParProprietaire(cx, vendeur.getId())
                        .orElseThrow(() -> new BoutiqueInvalideException(
                                "Vous n'avez pas encore de boutique."));
                offreAEnregistrer = new Offre(offre.getPrix(), offre.getStockPhysique(),
                        offre.getSeuilAlerte(), offre.getEtat(), offre.getProduitId(), boutique.getId());
            } else {
                boutique = verifierBoutiqueDuVendeur(cx, offre.getBoutiqueId(), vendeur);
            }
            if (boutique.getStatut() != StatutBoutique.VALIDEE) {
                throw new BoutiqueInvalideException(
                        "La boutique doit être validée pour publier une offre.");
            }
            if (dao.existeOffre(cx, boutique.getId(), offreAEnregistrer.getProduitId(), offreAEnregistrer.getEtat())) {
                throw new OffreDejaExistanteException(MESSAGE_DOUBLON);
            }
            try {
                return dao.enregistrer(cx, offreAEnregistrer);
            } catch (SQLException e) {
                if (e.getErrorCode() == 1062) {
                    throw new OffreDejaExistanteException(MESSAGE_DOUBLON);
                }
                throw e;
            }
        });
    }

    public void modifier(Offre offre) {
        Utilisateur vendeur = vendeurConnecte();
        validerModification(offre);
        avecTransaction("Impossible de modifier l'offre.", cx -> {
            Offre offreAncien = dao.trouverParId(cx, offre.getId())
                    .orElseThrow(() -> new OffreIntrouvableException(offre.getId()));
            verifierBoutiqueDuVendeur(cx, offreAncien.getBoutiqueId(), vendeur);
            offreAncien.setPrix(offre.getPrix());
            offreAncien.setSeuilAlerte(offre.getSeuilAlerte());
            dao.modifier(cx, offreAncien);
            return null;
        });
    }

    private Boutique verifierBoutiqueDuVendeur(Connection cx, Long boutiqueId, Utilisateur vendeur)
            throws SQLException {
        Boutique boutique = boutiqueDao.trouverParId(cx, boutiqueId)
                .orElseThrow(() -> new BoutiqueInvalideException("Boutique introuvable."));
        if (!vendeur.getId().equals(boutique.getProprietaireId())) {
            throw new AccesInterditException(
                    "Vous ne pouvez pas gérer la boutique d'un autre vendeur.");
        }
        return boutique;
    }

    public List<Offre> listerMesOffres() {
        Utilisateur vendeur = vendeurConnecte();
        return avecConnexion("Impossible de lister vos offres.", cx -> {
            Boutique boutique = boutiqueDao.trouverParProprietaire(cx, vendeur.getId())
                    .orElseThrow(() -> new BoutiqueInvalideException("Vous n'avez pas encore de boutique."));
            return dao.listerParBoutique(cx, boutique.getId());
        });

    }

    /** Offres visibles au catalogue : boutique validée, offre active et stock disponible. */
    public List<Offre> listerOffresDisponibles() {
        Utilisateur utilisateur = UtilisateurSession.getUtilisateurConnecte().orElse(null);
        if (utilisateur == null || !utilisateur.getRole().peutAcheter()) {
            throw new AccesInterditException("Connectez-vous avec un compte autorisé à acheter.");
        }
        return avecConnexion("Impossible de récupérer les offres disponibles.", dao::listerDisponibles);
    }

    private void changerActivation(Long id, boolean actif) {
        Utilisateur vendeur = vendeurConnecte();
        validerId(id, "offre");
        avecTransaction("Impossible de changer le statut de l'offre.", cx -> {
            Offre offre = dao.trouverParId(cx, id)
                    .orElseThrow(() -> new OffreIntrouvableException(id));
            Boutique boutique = verifierBoutiqueDuVendeur(cx, offre.getBoutiqueId(), vendeur);
            if (actif) {
                if (boutique.getStatut() != StatutBoutique.VALIDEE) {
                    throw new BoutiqueInvalideException("Il faut une boutique validée pour activer un offre.");
                }
                offre.activer();

            } else {
                offre.desactiver();
            }
            dao.modifier(cx, offre);
            return null;
        });
    }

    public void activer(Long id) {
        changerActivation(id, true);
    }

    public void desactiver(Long id) {
        changerActivation(id, false);
    }

    public void ajusterStock(Long idOffre, int nouveauStockPhysique, String motif) {
        Utilisateur vendeur = vendeurConnecte();
        validerId(idOffre, "offre");
        if (nouveauStockPhysique < 0) {
            throw new OffreInvalideException("Le nouveau stock physique ne peut pas être négatif.");
        }
        String motifValide = validerMotif(motif);
        Offre ajustee = avecTransaction("Impossible d'ajuster le stock.", cx -> {
            Offre offre = dao.trouverParId(cx, idOffre)
                    .orElseThrow(() -> new OffreIntrouvableException(idOffre));
            verifierBoutiqueDuVendeur(cx, offre.getBoutiqueId(), vendeur);
            if (nouveauStockPhysique < offre.getStockReserve()) {
                throw new OffreInvalideException("Le nouveau stock ne peut pas être inférieur au stock réservé.");
            }
            if (nouveauStockPhysique == offre.getStockPhysique()) {
                throw new OffreInvalideException("Le nouveau stock est identique au stock actuel.");
            }
            int difference = Math.abs(nouveauStockPhysique - offre.getStockPhysique());
            TypeMouvement type = nouveauStockPhysique > offre.getStockPhysique()
                    ? TypeMouvement.ENTREE : TypeMouvement.SORTIE;
            offre.setStockPhysique(nouveauStockPhysique);
            if (!dao.mettreAJourStock(cx, offre)) throw new ConflitVersionOffreException(idOffre);
            mouvementDao.enregistrer(cx, new MouvementStock(type, difference, motifValide, idOffre));
            return offre;
        });
        if (ajustee.getSeuilAlerte() > 0 && ajustee.stockDisponible() < ajustee.getSeuilAlerte()) {
            journalAlerte.accept("Stock sous le seuil d'alerte pour l'offre " + idOffre
                    + " : disponible=" + ajustee.stockDisponible() + ", seuil=" + ajustee.getSeuilAlerte());
        }
    }

    public List<MouvementStock> listerMouvements(Long idOffre) {
        Utilisateur vendeur = vendeurConnecte();
        validerId(idOffre, "offre");
        return avecConnexion("Impossible de récupérer l'historique du stock.", cx -> {
            Offre offre = dao.trouverParId(cx, idOffre)
                    .orElseThrow(() -> new OffreIntrouvableException(idOffre));
            verifierBoutiqueDuVendeur(cx, offre.getBoutiqueId(), vendeur);
            return mouvementDao.listerParOffre(cx, idOffre, 0, 50);
        });
    }

    private static String validerMotif(String motif) {
        if (motif == null || motif.isBlank()) {
            throw new OffreInvalideException("Le motif de l'ajustement est obligatoire.");
        }
        String normalise = motif.trim();
        if (normalise.length() > 255) {
            throw new OffreInvalideException("Le motif ne doit pas dépasser 255 caractères.");
        }
        return normalise;
    }

    private static void ecrireAlerteDansJournal(String message) {
        FileHandler handler = null;
        try {
            Path fichier = Path.of("logs", "stock-alertes.log");
            Files.createDirectories(fichier.getParent());
            Logger journal = Logger.getLogger("sn.isep.marketplace.stock.alertes");
            handler = new FileHandler(fichier.toString(), true);
            handler.setFormatter(new java.util.logging.SimpleFormatter());
            journal.addHandler(handler);
            journal.setUseParentHandlers(false);
            journal.warning(message);
            journal.removeHandler(handler);
        } catch (Exception ignored) {
            // Une panne du journal ne doit pas interrompre un ajustement validé.
        } finally {
            if (handler != null) handler.close();
        }
    }

    private static void validerModification(Offre offre) {
        if (offre == null) {
            throw new OffreInvalideException("L'offre est obligatoire.");
        }
        validerId(offre.getId(), "offre");
        validerPrix(offre.getPrix());
        if (offre.getSeuilAlerte() < 0) {
            throw new OffreInvalideException("Le seuil d'alerte ne peut pas être négatif.");
        }
    }

    private static void validerOffre(Offre offre) {
        if (offre == null) {
            throw new OffreInvalideException("L'offre est obligatoire.");
        }
        validerPrix(offre.getPrix());
        if (offre.getId() != null) {
            throw new OffreInvalideException("Une nouvelle offre ne doit pas avoir d'identifiant.");
        }
        validerId(offre.getProduitId(), "produit");
        if (offre.getBoutiqueId() != null) {
            validerId(offre.getBoutiqueId(), "boutique");
        }
        if (offre.getEtat() == null) {
            throw new OffreInvalideException("L'état de l'offre est obligatoire.");
        }
        if (offre.getStockPhysique() < 0) {
            throw new OffreInvalideException("Le stock physique ne peut pas être négatif.");
        }
        if (offre.getStockReserve() < 0 || offre.getStockReserve() > offre.getStockPhysique()) {
            throw new OffreInvalideException("Le stock réservé doit être compris entre zéro et le stock physique.");
        }
        if (offre.getSeuilAlerte() < 0) {
            throw new OffreInvalideException("Le seuil d'alerte ne peut pas être négatif.");
        }
    }

    private static void validerPrix(BigDecimal prix) {
        if (prix == null || prix.compareTo(BigDecimal.ZERO) <= 0) {
            throw new OffreInvalideException("Le prix doit être strictement supérieur à zéro.");
        }
        if (prix.scale() > 2 || prix.precision() > 12) {
            throw new OffreInvalideException("Le prix doit respecter le format DECIMAL(12,2).");
        }
    }

    private static void validerId(Long id, String type) {
        if (id == null || id <= 0) {
            throw new OffreInvalideException("L'identifiant du " + type + " est invalide.");
        }
    }

    private static Utilisateur vendeurConnecte() {
        Utilisateur utilisateur = UtilisateurSession.getUtilisateurConnecte().orElse(null);
        if (utilisateur == null || utilisateur.getRole() != Role.VENDEUR) {
            throw new AccesInterditException(
                    "Seul un vendeur peut gérer les offres.");
        }
        return utilisateur;
    }

    public Optional<Offre> trouverParId(Long id) {
        validerId(id, "offre");
        return avecConnexion("Impossible de récupérer l'offre.", cx -> dao.trouverParId(cx, id));
    }

    private <T> T avecConnexion(String messageErreur, Operation<T> operation) {
        try (Connection cx = ouvrirConnexion.get()) {
            return operation.executer(cx);
        } catch (SQLException e) {
            throw new AccesDonneesException(messageErreur, e);
        }
    }

    private static Connection ouvrir(ConnexionBd db) {
        try {
            return db.ouvrir();
        } catch (SQLException e) {
            throw new AccesDonneesException("Impossible d'ouvrir la connexion à la base.", e);
        }
    }

    private <T> T avecTransaction(String messageErreur, Operation<T> operation) {
        try (Connection cx = ouvrirConnexion.get()) {
            cx.setAutoCommit(false);
            try {
                T resultat = operation.executer(cx);
                cx.commit();
                return resultat;
            } catch (SQLException e) {
                rollback(cx, e);
                throw new AccesDonneesException(messageErreur, e);
            } catch (RuntimeException e) {
                rollback(cx, e);
                throw e;
            }
        } catch (SQLException e) {
            throw new AccesDonneesException(messageErreur, e);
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
