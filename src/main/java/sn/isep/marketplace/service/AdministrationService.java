package sn.isep.marketplace.service;

import sn.isep.marketplace.dao.AdministrationLectureDao;
import sn.isep.marketplace.modele.BoutiqueAdminResume;
import sn.isep.marketplace.modele.CommandeAdminResume;
import sn.isep.marketplace.modele.PaiementAdminResume;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.StatutBoutique;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.exception.AccesDonneesException;
import sn.isep.marketplace.service.exception.AccesInterditException;
import sn.isep.marketplace.util.ConnexionBd;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.function.Supplier;

/** Lectures globales réservées à l'espace administrateur. */
public class AdministrationService {
    private static final int LIMITE_LISTES = 200;
    private final AdministrationLectureDao dao;
    private final Supplier<Connection> ouvrirConnexion;

    public AdministrationService(AdministrationLectureDao dao, ConnexionBd db) {
        this(dao, () -> ouvrir(db));
    }

    AdministrationService(AdministrationLectureDao dao, Supplier<Connection> ouvrirConnexion) {
        this.dao = dao;
        this.ouvrirConnexion = ouvrirConnexion;
    }

    public List<CommandeAdminResume> listerCommandes() {
        exigerAdmin();
        return avecConnexion("Impossible de charger les commandes.", cx -> dao.listerCommandes(cx, LIMITE_LISTES));
    }

    public List<PaiementAdminResume> listerPaiements() {
        exigerAdmin();
        return avecConnexion("Impossible de charger les paiements.", cx -> dao.listerPaiements(cx, LIMITE_LISTES));
    }

    public List<BoutiqueAdminResume> listerBoutiques(StatutBoutique statut) {
        exigerAdmin();
        return avecConnexion("Impossible de charger les boutiques.",
                cx -> dao.listerBoutiques(cx, statut));
    }

    private static void exigerAdmin() {
        Utilisateur utilisateur = UtilisateurSession.getUtilisateurConnecte().orElse(null);
        if (utilisateur == null || utilisateur.getId() == null || utilisateur.getRole() != Role.ADMIN) {
            throw new AccesInterditException("Connectez-vous avec un compte administrateur.");
        }
    }

    private <T> T avecConnexion(String message, Operation<T> operation) {
        try (Connection cx = ouvrirConnexion.get()) {
            return operation.executer(cx);
        } catch (SQLException e) {
            throw new AccesDonneesException(message, e);
        }
    }

    private static Connection ouvrir(ConnexionBd db) {
        try { return db.ouvrir(); }
        catch (SQLException e) { throw new AccesDonneesException("Impossible d'ouvrir la connexion à la base.", e); }
    }

    @FunctionalInterface
    private interface Operation<T> { T executer(Connection cx) throws SQLException; }
}
