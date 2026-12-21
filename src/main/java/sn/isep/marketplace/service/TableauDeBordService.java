package sn.isep.marketplace.service;

import sn.isep.marketplace.dao.TableauDeBordDao;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.TableauDeBordAdmin;
import sn.isep.marketplace.modele.TableauDeBordVendeur;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.exception.AccesDonneesException;
import sn.isep.marketplace.service.exception.AccesInterditException;
import sn.isep.marketplace.service.exception.BoutiqueInvalideException;
import sn.isep.marketplace.util.ConnexionBd;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.function.Supplier;

public class TableauDeBordService {
    private final TableauDeBordDao tableauDao;
    private final Supplier<Connection> ouvrirConnexion;
    private final Clock clock;

    public TableauDeBordService(TableauDeBordDao tableauDao, ConnexionBd db) {
        this(tableauDao, () -> ouvrir(db), Clock.systemDefaultZone());
    }

    TableauDeBordService(TableauDeBordDao tableauDao, Supplier<Connection> ouvrirConnexion, Clock clock) {
        this.tableauDao = tableauDao;
        this.ouvrirConnexion = ouvrirConnexion;
        this.clock = clock;
    }

    public TableauDeBordVendeur chargerVendeur() {
        Utilisateur vendeur = utilisateurAvecRole(Role.VENDEUR,
                "Connectez-vous avec un compte vendeur pour consulter le tableau de bord.");
        LocalDateTime debut = debutMois();
        LocalDateTime suivant = debut.plusMonths(1);
        try (Connection cx = ouvrirConnexion.get()) {
            return tableauDao.chargerVendeur(cx, vendeur.getId(), debut, suivant)
                    .orElseThrow(() -> new BoutiqueInvalideException("Votre boutique validée est introuvable."));
        } catch (SQLException e) {
            throw new AccesDonneesException("Impossible de charger le tableau de bord vendeur.", e);
        }
    }

    public TableauDeBordAdmin chargerAdmin() {
        utilisateurAvecRole(Role.ADMIN,
                "Connectez-vous avec un compte administrateur pour consulter le tableau de bord.");
        LocalDateTime debut = debutMois();
        LocalDateTime suivant = debut.plusMonths(1);
        try (Connection cx = ouvrirConnexion.get()) {
            return tableauDao.chargerAdmin(cx, debut, suivant);
        } catch (SQLException e) {
            throw new AccesDonneesException("Impossible de charger le tableau de bord administrateur.", e);
        }
    }

    private LocalDateTime debutMois() {
        LocalDate premierJour = YearMonth.now(clock).atDay(1);
        return premierJour.atStartOfDay();
    }

    private static Utilisateur utilisateurAvecRole(Role role, String message) {
        Utilisateur utilisateur = UtilisateurSession.getUtilisateurConnecte().orElse(null);
        if (utilisateur == null || utilisateur.getId() == null || utilisateur.getRole() != role) {
            throw new AccesInterditException(message);
        }
        return utilisateur;
    }

    private static Connection ouvrir(ConnexionBd db) {
        try { return db.ouvrir(); }
        catch (SQLException e) {
            throw new AccesDonneesException("Impossible d'ouvrir la connexion à la base.", e);
        }
    }
}
