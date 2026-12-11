package sn.isep.marketplace.service;

import sn.isep.marketplace.dao.CategorieDao;
import sn.isep.marketplace.modele.Categorie;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.exception.AccesDonneesException;
import sn.isep.marketplace.service.exception.AccesInterditException;
import sn.isep.marketplace.service.exception.CategorieDejaExistanteException;
import sn.isep.marketplace.service.exception.CategorieIntrouvableException;
import sn.isep.marketplace.service.exception.CategorieInvalideException;
import sn.isep.marketplace.service.exception.CategorieNonSupprimableException;
import sn.isep.marketplace.util.ConnexionBd;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Règles métier et accès transactionnel aux catégories. */
public class CategorieService {
    private static final int LONGUEUR_MAX_NOM = 120;
    private static final BigDecimal TAUX_MINIMUM = BigDecimal.ZERO;
    private static final BigDecimal TAUX_MAXIMUM = BigDecimal.ONE;

    private final CategorieDao dao;
    private final ConnexionBd db;

    public CategorieService(CategorieDao dao, ConnexionBd db) {
        this.dao = dao;
        this.db = db;
    }

    public Categorie creer(Categorie categorie) {
        verifierAdministrateur();
        validerCategorie(categorie);
        categorie.setNom(normaliserNom(categorie.getNom()));

        return avecTransaction("Impossible de créer la catégorie.", cx -> {
            validerTaux(categorie.getTauxCommission());
            validerParent(cx, categorie.getParentId());
            if (dao.existeParNom(cx, categorie.getNom())) {
                throw new CategorieDejaExistanteException(categorie.getNom());
            }
            try {
                return dao.enregistrer(cx, categorie);
            } catch (SQLException e) {
                if (estViolationNomUnique(e)) {
                    throw new CategorieDejaExistanteException(categorie.getNom());
                }
                throw e;
            }
        });
    }

    public void modifier(Categorie categorie) {
        verifierAdministrateur();
        validerCategorie(categorie);
        if (categorie.getId() == null || categorie.getId() <= 0) {
            throw new CategorieInvalideException("L'identifiant de la catégorie est invalide.");
        }
        categorie.setNom(normaliserNom(categorie.getNom()));

        avecTransaction("Impossible de modifier la catégorie.", cx -> {
            trouverOuEchouer(cx, categorie.getId());
            validerTaux(categorie.getTauxCommission());
            validerParentPourModification(cx, categorie.getId(), categorie.getParentId());
            if (dao.existeAutreParNom(cx, categorie.getNom(), categorie.getId())) {
                throw new CategorieDejaExistanteException(categorie.getNom());
            }
            try {
                dao.modifier(cx, categorie);
            } catch (SQLException e) {
                if (estViolationNomUnique(e)) {
                    throw new CategorieDejaExistanteException(categorie.getNom());
                }
                throw e;
            }
            return null;
        });
    }

    public void supprimer(Long id) {
        verifierAdministrateur();
        validerId(id);
        avecTransaction("Impossible de supprimer la catégorie.", cx -> {
            trouverOuEchouer(cx, id);
            if (dao.compterEnfants(cx, id) > 0) {
                throw new CategorieNonSupprimableException(
                        "Cette catégorie possède des sous-catégories et ne peut pas être supprimée.");
            }
            try {
                dao.supprimer(cx, id);
            } catch (SQLIntegrityConstraintViolationException e) {
                throw new CategorieNonSupprimableException(
                        "Cette catégorie est utilisée par des produits et ne peut pas être supprimée.", e);
            } catch (SQLException e) {
                if ("23000".equals(e.getSQLState())) {
                    throw new CategorieNonSupprimableException(
                            "Cette catégorie est utilisée et ne peut pas être supprimée.", e);
                }
                throw e;
            }
            return null;
        });
    }

    public Optional<Categorie> trouverParId(Long id) {
        validerId(id);
        return avecConnexion("Impossible de récupérer la catégorie.", cx -> dao.trouverParId(cx, id));
    }

    public List<Categorie> listerRacines() {
        return avecConnexion("Impossible de lister les catégories racines.", dao::listerRacines);
    }

    public List<Categorie> listerEnfants(Long parentId) {
        validerId(parentId);
        return avecConnexion("Impossible de lister les sous-catégories.",
                cx -> {
                    trouverOuEchouer(cx, parentId);
                    return dao.listerEnfants(cx, parentId);
                });
    }

    public List<Categorie> listerToutes() {
        return avecConnexion("Impossible de lister les catégories.", dao::listerToutes);
    }

    private void validerParent(Connection cx, Long parentId) throws SQLException {
        if (parentId != null) {
            validerId(parentId);
            trouverOuEchouer(cx, parentId);
        }
    }

    private void validerParentPourModification(Connection cx, Long categorieId, Long parentId)
            throws SQLException {
        if (parentId == null) {
            return;
        }
        validerId(parentId);

        Set<Long> visites = new HashSet<>();
        Long idCourant = parentId;
        while (idCourant != null) {
            if (idCourant.equals(categorieId)) {
                throw new CategorieInvalideException(
                        "Une catégorie ne peut pas devenir son propre parent ou celui d’un de ses ancêtres.");
            }
            if (!visites.add(idCourant)) {
                throw new CategorieInvalideException(
                        "La hiérarchie actuelle contient déjà une boucle.");
            }
            Categorie parent = trouverOuEchouer(cx, idCourant);
            idCourant = parent.getParentId();
        }
    }

    private Categorie trouverOuEchouer(Connection cx, Long id) throws SQLException {
        return dao.trouverParId(cx, id).orElseThrow(() -> new CategorieIntrouvableException(id));
    }

    private static void validerCategorie(Categorie categorie) {
        if (categorie == null) {
            throw new CategorieInvalideException("La catégorie est obligatoire.");
        }
        normaliserNom(categorie.getNom());
    }

    private static String normaliserNom(String nom) {
        if (nom == null || nom.isBlank()) {
            throw new CategorieInvalideException("Le nom de la catégorie est obligatoire.");
        }
        String normalise = nom.trim();
        if (normalise.length() > LONGUEUR_MAX_NOM) {
            throw new CategorieInvalideException("Le nom ne doit pas dépasser 120 caractères.");
        }
        return normalise;
    }

    private static void validerTaux(BigDecimal taux) {
        if (taux == null) {
            return;
        }
        if (taux.compareTo(TAUX_MINIMUM) < 0 || taux.compareTo(TAUX_MAXIMUM) > 0) {
            throw new CategorieInvalideException("Le taux de commission doit être compris entre 0 et 1.");
        }
        if (taux.stripTrailingZeros().scale() > 4) {
            throw new CategorieInvalideException(
                    "Le taux de commission ne peut pas avoir plus de 4 décimales.");
        }
    }

    private static void validerId(Long id) {
        if (id == null || id <= 0) {
            throw new CategorieInvalideException("L'identifiant de catégorie est invalide.");
        }
    }

    private static void verifierAdministrateur() {
        Utilisateur utilisateur = UtilisateurSession.getUtilisateurConnecte().orElse(null);
        if (utilisateur == null || utilisateur.getRole() != Role.ADMIN) {
            throw new AccesInterditException(
                    "Seul un administrateur peut gérer les catégories.");
        }
    }

    private static boolean estViolationNomUnique(SQLException e) {
        return e.getErrorCode() == 1062
                || ("23000".equals(e.getSQLState())
                && e.getMessage() != null
                && e.getMessage().contains("uq_categorie_nom"));
    }

    private <T> T avecConnexion(String messageErreur, Operation<T> operation) {
        try (Connection cx = db.ouvrir()) {
            return operation.executer(cx);
        } catch (SQLException e) {
            throw new AccesDonneesException(messageErreur, e);
        }
    }

    private <T> T avecTransaction(String messageErreur, Operation<T> operation) {
        try (Connection cx = db.ouvrir()) {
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
