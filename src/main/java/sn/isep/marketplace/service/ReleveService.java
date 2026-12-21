package sn.isep.marketplace.service;

import sn.isep.marketplace.dao.ReleveDao;
import sn.isep.marketplace.dao.ReleveDonnees;
import sn.isep.marketplace.modele.LigneReleve;
import sn.isep.marketplace.modele.ReleveVendeur;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.exception.AccesDonneesException;
import sn.isep.marketplace.service.exception.AccesInterditException;
import sn.isep.marketplace.service.exception.ReleveInvalideException;
import sn.isep.marketplace.util.ConnexionBd;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;

public class ReleveService {
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private final ReleveDao releveDao;
    private final Supplier<Connection> ouvrirConnexion;

    public ReleveService(ReleveDao releveDao, ConnexionBd db) {
        this(releveDao, () -> ouvrir(db));
    }

    ReleveService(ReleveDao releveDao, Supplier<Connection> ouvrirConnexion) {
        this.releveDao = releveDao;
        this.ouvrirConnexion = ouvrirConnexion;
    }

    public ReleveVendeur genererReleve(LocalDate debut, LocalDate fin) {
        Utilisateur vendeur = vendeurConnecte();
        if (debut == null || fin == null) {
            throw new ReleveInvalideException("Les dates de début et de fin sont obligatoires.");
        }
        if (debut.isAfter(fin)) {
            throw new ReleveInvalideException("La date de début doit être antérieure ou égale à la date de fin.");
        }

        try (Connection cx = ouvrirConnexion.get()) {
            ReleveDonnees donnees = releveDao.charger(cx, vendeur.getId(),
                    debut.atStartOfDay(), fin.plusDays(1).atStartOfDay())
                    .orElseThrow(() -> new ReleveInvalideException("Votre boutique validée est introuvable."));
            List<LigneReleve> lignes = donnees.lignes();
            BigDecimal chiffreAffaires = ZERO;
            BigDecimal commissions = ZERO;
            BigDecimal net = ZERO;
            for (LigneReleve ligne : lignes) {
                chiffreAffaires = chiffreAffaires.add(ligne.montantBrut());
                commissions = commissions.add(ligne.montantCommission());
                net = net.add(ligne.montantNetVendeur());
            }
            return new ReleveVendeur(donnees.nomBoutique(), debut, fin, arrondir(chiffreAffaires),
                    arrondir(commissions), arrondir(net), lignes);
        } catch (SQLException e) {
            throw new AccesDonneesException("Impossible de générer le relevé vendeur.", e);
        }
    }

    private static BigDecimal arrondir(BigDecimal montant) {
        return montant.setScale(2, RoundingMode.HALF_UP);
    }

    private static Utilisateur vendeurConnecte() {
        Utilisateur utilisateur = UtilisateurSession.getUtilisateurConnecte().orElse(null);
        if (utilisateur == null || utilisateur.getId() == null || utilisateur.getRole() != Role.VENDEUR) {
            throw new AccesInterditException("Connectez-vous avec un compte vendeur pour consulter le relevé.");
        }
        return utilisateur;
    }

    private static Connection ouvrir(ConnexionBd db) {
        try { return db.ouvrir(); }
        catch (SQLException e) { throw new AccesDonneesException("Impossible d'ouvrir la connexion à la base.", e); }
    }
}
