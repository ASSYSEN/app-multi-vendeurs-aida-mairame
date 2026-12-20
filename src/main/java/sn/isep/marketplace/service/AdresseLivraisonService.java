package sn.isep.marketplace.service;

import sn.isep.marketplace.dao.AdresseLivraisonDao;
import sn.isep.marketplace.modele.AdresseLivraison;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.exception.AccesDonneesException;
import sn.isep.marketplace.service.exception.AccesInterditException;
import sn.isep.marketplace.service.exception.AdresseLivraisonInvalideException;
import sn.isep.marketplace.service.exception.AdresseLivraisonIntrouvableException;
import sn.isep.marketplace.util.ConnexionBd;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** Règles métier et accès transactionnel aux adresses de livraison du client. */
public class AdresseLivraisonService {
    private final AdresseLivraisonDao dao;
    private final Supplier<Connection> ouvrirConnexion;

    public AdresseLivraisonService(AdresseLivraisonDao dao, ConnexionBd db) {
        this(dao, () -> ouvrir(db));
    }

    AdresseLivraisonService(AdresseLivraisonDao dao, Supplier<Connection> ouvrirConnexion) {
        this.dao = dao;
        this.ouvrirConnexion = ouvrirConnexion;
    }

    public AdresseLivraison ajouter(AdresseLivraison adresse) {
        Utilisateur client = clientConnecte();
        validerChamps(adresse);
        adresse.setIdUtilisateur(client.getId());
        return avecTransaction("Impossible d'ajouter l'adresse de livraison.", cx -> {
            dao.verrouillerUtilisateur(cx, client.getId());
            boolean premiere = dao.listerParUtilisateur(cx, client.getId()).isEmpty();
            adresse.setParDefaut(premiere || adresse.isParDefaut());
            if (adresse.isParDefaut()) dao.retirerStatutParDefautAutres(cx, client.getId(), 0L);
            return dao.ajouter(cx, adresse);
        });
    }

    public void modifier(AdresseLivraison adresse) {
        Utilisateur client = clientConnecte();
        validerChamps(adresse);
        validerId(adresse == null ? null : adresse.getId());
        adresse.setIdUtilisateur(client.getId());
        avecTransaction("Impossible de modifier l'adresse de livraison.", cx -> {
            dao.verrouillerUtilisateur(cx, client.getId());
            AdresseLivraison existante = trouverPossedee(cx, adresse.getId(), client.getId());
            if (adresse.isParDefaut()) dao.retirerStatutParDefautAutres(cx, client.getId(), adresse.getId());
            else if (existante.isParDefaut()) {
                List<AdresseLivraison> autres = dao.listerParUtilisateur(cx, client.getId()).stream()
                        .filter(a -> !a.getId().equals(adresse.getId())).toList();
                if (autres.isEmpty()) adresse.setParDefaut(true);
                else {
                    AdresseLivraison nouvelleDefaut = autres.get(0);
                    nouvelleDefaut.setParDefaut(true);
                    dao.modifier(cx, nouvelleDefaut);
                }
            }
            dao.modifier(cx, adresse);
            return null;
        });
    }

    public void supprimer(Long id) {
        Utilisateur client = clientConnecte();
        validerId(id);
        avecTransaction("Impossible de supprimer l'adresse de livraison.", cx -> {
            dao.verrouillerUtilisateur(cx, client.getId());
            AdresseLivraison adresse = trouverPossedee(cx, id, client.getId());
            dao.supprimer(cx, id);
            if (adresse.isParDefaut()) {
                List<AdresseLivraison> restantes = dao.listerParUtilisateur(cx, client.getId());
                if (!restantes.isEmpty()) {
                    AdresseLivraison nouvelleDefaut = restantes.get(0);
                    nouvelleDefaut.setParDefaut(true);
                    dao.retirerStatutParDefautAutres(cx, client.getId(), nouvelleDefaut.getId());
                    dao.modifier(cx, nouvelleDefaut);
                }
            }
            return null;
        });
    }

    public List<AdresseLivraison> listerParUtilisateur() {
        Utilisateur client = clientConnecte();
        return avecConnexion("Impossible de récupérer vos adresses de livraison.",
                cx -> dao.listerParUtilisateur(cx, client.getId()));
    }

    public Optional<AdresseLivraison> trouverParId(Long id) {
        Utilisateur client = clientConnecte();
        validerId(id);
        return avecConnexion("Impossible de récupérer l'adresse de livraison.", cx -> {
            Optional<AdresseLivraison> adresse = dao.trouverParId(cx, id);
            if (adresse.isPresent() && !client.getId().equals(adresse.get().getIdUtilisateur())) {
                throw new AccesInterditException("Vous ne pouvez pas consulter l'adresse d'un autre client.");
            }
            return adresse;
        });
    }

    private AdresseLivraison trouverPossedee(Connection cx, Long id, Long idUtilisateur) throws SQLException {
        AdresseLivraison adresse = dao.trouverParId(cx, id)
                .orElseThrow(() -> new AdresseLivraisonIntrouvableException(id));
        if (!idUtilisateur.equals(adresse.getIdUtilisateur())) {
            throw new AccesInterditException("Vous ne pouvez pas gérer l'adresse d'un autre client.");
        }
        return adresse;
    }

    private static void validerChamps(AdresseLivraison adresse) {
        if (adresse == null) throw new AdresseLivraisonInvalideException("L'adresse de livraison est obligatoire.");
        verifierTexte(adresse.getVille(), 100, "La ville", true);
        verifierTexte(adresse.getQuartier(), 120, "Le quartier", true);
        verifierTexte(adresse.getIndications(), 255, "Les indications", false);
    }

    private static void verifierTexte(String valeur, int max, String champ, boolean obligatoire) {
        if (valeur == null || valeur.isBlank()) {
            if (obligatoire) throw new AdresseLivraisonInvalideException(champ + " est obligatoire.");
            return;
        }
        if (valeur.trim().length() > max) {
            throw new AdresseLivraisonInvalideException(champ + " ne doit pas dépasser " + max + " caractères.");
        }
    }

    private static void validerId(Long id) {
        if (id == null || id <= 0) throw new AdresseLivraisonInvalideException("L'identifiant de l'adresse est invalide.");
    }

    private static Utilisateur clientConnecte() {
        Utilisateur utilisateur = UtilisateurSession.getUtilisateurConnecte().orElse(null);
        if (utilisateur == null || utilisateur.getId() == null || utilisateur.getRole() == null
                || !utilisateur.getRole().peutAcheter()) {
            throw new AccesInterditException("Connectez-vous avec un compte pouvant acheter pour gérer vos adresses.");
        }
        return utilisateur;
    }

    private <T> T avecConnexion(String message, Operation<T> operation) {
        try (Connection cx = ouvrirConnexion.get()) {
            return operation.executer(cx);
        } catch (SQLException e) { throw new AccesDonneesException(message, e); }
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
        } catch (SQLException e) { throw new AccesDonneesException(message, e); }
    }

    private static Connection ouvrir(ConnexionBd db) {
        try { return db.ouvrir(); }
        catch (SQLException e) { throw new AccesDonneesException("Impossible d'ouvrir la connexion à la base.", e); }
    }

    private static void rollback(Connection cx, Exception cause) {
        try { cx.rollback(); } catch (SQLException e) { cause.addSuppressed(e); }
    }

    @FunctionalInterface
    private interface Operation<T> { T executer(Connection cx) throws SQLException; }
}
