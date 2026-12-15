package sn.isep.marketplace.service;

import sn.isep.marketplace.dao.ProduitLectureDaoTemporaire;
import sn.isep.marketplace.modele.Produit;
import sn.isep.marketplace.service.exception.AccesDonneesException;
import sn.isep.marketplace.service.exception.ProduitInvalideException;
import sn.isep.marketplace.util.ConnexionBd;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Service provisoire de consultation des produits affichés dans le catalogue. */
public class ProduitServiceTemporaire {
    private final ProduitLectureDaoTemporaire produitDao;
    private final ConnexionBd db;

    public ProduitServiceTemporaire(ProduitLectureDaoTemporaire produitDao, ConnexionBd db) {
        this.produitDao = produitDao;
        this.db = db;
    }

    public Optional<Produit> trouverParId(Long id) {
        validerId(id);
        return avecConnexion("Impossible de récupérer le produit.",
                cx -> produitDao.trouverParId(cx, id));
    }

    public List<Produit> listerTous() {
        return avecConnexion("Impossible de récupérer les produits du catalogue.",
                produitDao::listerTous);
    }

    private static void validerId(Long id) {
        if (id == null || id <= 0) {
            throw new ProduitInvalideException("L'identifiant du produit est invalide.");
        }
    }

    private <T> T avecConnexion(String messageErreur, Operation<T> operation) {
        try (Connection cx = db.ouvrir()) {
            return operation.executer(cx);
        } catch (SQLException e) {
            throw new AccesDonneesException(messageErreur, e);
        }
    }

    @FunctionalInterface
    private interface Operation<T> {
        T executer(Connection cx) throws SQLException;
    }
}
