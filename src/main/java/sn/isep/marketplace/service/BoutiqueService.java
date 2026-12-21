package sn.isep.marketplace.service;

import java.sql.Connection;
import java.sql.SQLException;

import sn.isep.marketplace.dao.BoutiqueDao;
import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.BoutiqueInvalideException;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.util.ConnexionBd;

public class BoutiqueService {

    private final BoutiqueDao boutiqueDao;
    private final ConnexionBd db;

    public BoutiqueService(BoutiqueDao boutiqueDao, ConnexionBd db) {
        this.boutiqueDao = boutiqueDao;
        this.db = db;
    }

    // EF-02
    public Boutique demanderOuverture(Utilisateur acteur, String nom, String description,
                                      String coordonneesReversement) {
        if (acteur == null) {
            throw new AccesRefuseException("Vous devez être connecté.");
        }
        exigerTexte(nom, "Le nom de la boutique est obligatoire.");
        exigerTexte(description, "La description est obligatoire.");
        exigerTexte(coordonneesReversement,
            "Les coordonnées de reversement sont obligatoires.");

        return avecTransaction("Impossible d'enregistrer la boutique.", cx -> {
            if (boutiqueDao.trouverParProprietaire(cx, acteur.getId()).isPresent()) {
                throw new BoutiqueInvalideException("Vous avez déjà une boutique.");
            }
            Boutique boutique = new Boutique(nom.trim(), description.trim(),
                coordonneesReversement.trim(), acteur.getId());
            return boutiqueDao.enregistrer(cx, boutique);
        });
    }

    // EF-03
    public Boutique valider(Utilisateur acteur, Long idBoutique) {
        exigerAdmin(acteur);
        return avecTransaction("Impossible de valider la boutique.", cx -> {
            Boutique boutique = chargerBoutique(cx, idBoutique);
            boutique.validerBoutique();
            boutiqueDao.mettreAJour(cx, boutique);
            return boutique;
        });
    }

    // EF-03 + RG-01
    public Boutique suspendre(Utilisateur acteur, Long idBoutique) {
        exigerAdmin(acteur);
        return avecTransaction("Impossible de suspendre la boutique.", cx -> {
            Boutique boutique = chargerBoutique(cx, idBoutique);
            boutique.suspendreBoutique();
            boutiqueDao.mettreAJour(cx, boutique);
            // RG-01 : à compléter, désactiver les offres de cette boutique
            // dans la même transaction.
            return boutique;
        });
    }

    // EF-03
    public Boutique reactiver(Utilisateur acteur, Long idBoutique) {
        exigerAdmin(acteur);
        return avecTransaction("Impossible de réactiver la boutique.", cx -> {
            Boutique boutique = chargerBoutique(cx, idBoutique);
            boutique.reactiverBoutique();
            boutiqueDao.mettreAJour(cx, boutique);
            return boutique;
        });
    }

    private Boutique chargerBoutique(Connection cx, Long idBoutique) throws SQLException {
        return boutiqueDao.trouverParId(cx, idBoutique)
            .orElseThrow(() -> new BoutiqueInvalideException("Boutique introuvable."));
    }

    private void exigerTexte(String valeur, String message) {
        if (valeur == null || valeur.isBlank()) {
            throw new BoutiqueInvalideException(message);
        }
    }

    private void exigerAdmin(Utilisateur acteur) {
        if (acteur == null || acteur.getRole() != Role.ADMIN) {
            throw new AccesRefuseException("Action réservée à l'administrateur.");
        }
    }

    private <T> T avecTransaction(String message, Operation<T> operation) {
        try (Connection cx = db.ouvrir()) {
            cx.setAutoCommit(false);
            try {
                T resultat = operation.executer(cx);
                cx.commit();
                return resultat;
            } catch (SQLException | RuntimeException e) {
                cx.rollback();
                if (e instanceof RuntimeException re) {
                    throw re;
                }
                throw new RuntimeException(message, e);
            }
        } catch (SQLException e) {
            throw new RuntimeException(message, e);
        }
    }

    @FunctionalInterface
    private interface Operation<T> {
        T executer(Connection cx) throws SQLException;
    }
}