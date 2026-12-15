package sn.isep.marketplace.service;

import sn.isep.marketplace.dao.BoutiqueLectureDao;
import sn.isep.marketplace.dao.UtilisateurDao;
import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.StatutBoutique;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.exception.AccesDonneesException;
import sn.isep.marketplace.service.exception.AccesInterditException;
import sn.isep.marketplace.service.exception.BoutiqueInvalideException;
import sn.isep.marketplace.util.ConnexionBd;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Service provisoire pour gérer les demandes d'ouverture et leur validation. */
public class BoutiqueServiceTemporaire {
    private static final int LONGUEUR_MAX_NOM = 150;
    private static final int LONGUEUR_MAX_COORDONNEES = 255;

    private final BoutiqueLectureDao boutiqueDao;
    private final UtilisateurDao utilisateurDao;
    private final ConnexionBd db;

    public BoutiqueServiceTemporaire(BoutiqueLectureDao boutiqueDao,
                                     UtilisateurDao utilisateurDao,
                                     ConnexionBd db) {
        this.boutiqueDao = boutiqueDao;
        this.utilisateurDao = utilisateurDao;
        this.db = db;
    }

    /** Un client soumet une demande ; son statut initial est EN_ATTENTE. */
    public Boutique demanderOuverture(Utilisateur acteur, String nom,
                                      String description, String coordonneesReversement) {
        exigerRole(acteur, Role.CLIENT, "Seul un client peut demander l'ouverture d'une boutique.");
        validerDemande(nom, description, coordonneesReversement);

        String nomNormalise = nom.trim();
        String descriptionNormalisee = description.trim();
        String coordonneesNormalisees = coordonneesReversement.trim();
        return avecTransaction("Impossible d'enregistrer la demande de boutique.", cx -> {
            if (boutiqueDao.trouverParProprietaire(cx, acteur.getId()).isPresent()) {
                throw new BoutiqueInvalideException("Cet utilisateur possède déjà une boutique.");
            }

            Boutique boutique = new Boutique(nomNormalise, descriptionNormalisee,
                    coordonneesNormalisees, acteur.getId());
            try {
                return boutiqueDao.enregistrer(cx, boutique);
            } catch (SQLException e) {
                // La contrainte unique sur id_utilisateur protège aussi les demandes concurrentes.
                if (e.getErrorCode() == 1062) {
                    throw new BoutiqueInvalideException("Cet utilisateur possède déjà une boutique.");
                }
                throw e;
            }
        });
    }

    /** Liste les demandes en attente, accessible uniquement à un administrateur. */
    public List<Boutique> listerDemandesEnAttente(Utilisateur acteur, int page, int taille) {
        exigerRole(acteur, Role.ADMIN, "Action réservée à l'administrateur.");
        if (page < 0 || taille <= 0) {
            throw new BoutiqueInvalideException("La page doit être positive ou nulle et la taille positive.");
        }
        return avecConnexion("Impossible de récupérer les demandes de boutique.",
                cx -> boutiqueDao.listerParStatut(cx, StatutBoutique.EN_ATTENTE, page, taille));
    }

    /** Recherche une boutique par son identifiant pour enrichir les offres affichées. */
    public Optional<Boutique> trouverParId(Long idBoutique) {
        validerIdBoutique(idBoutique);
        return avecConnexion("Impossible de récupérer la boutique.",
                cx -> boutiqueDao.trouverParId(cx, idBoutique));
    }

    /** Valide une demande en attente et fait passer son propriétaire au rôle VENDEUR. */
    public Boutique valider(Utilisateur acteur, Long idBoutique) {
        exigerRole(acteur, Role.ADMIN, "Action réservée à l'administrateur.");
        validerIdBoutique(idBoutique);

        return avecTransaction("Impossible de valider la boutique.", cx -> {
            Boutique boutique = boutiqueDao.trouverParId(cx, idBoutique)
                    .orElseThrow(() -> new BoutiqueInvalideException("Boutique introuvable."));
            Utilisateur proprietaire = utilisateurDao.trouverParId(cx, boutique.getProprietaireId())
                    .orElseThrow(() -> new BoutiqueInvalideException(
                            "Le propriétaire de la boutique est introuvable."));

            if (proprietaire.getRole() != Role.CLIENT) {
                throw new BoutiqueInvalideException(
                        "Seule la demande d'un client peut être validée.");
            }

            boutique.validerBoutique();
            proprietaire.devenirVendeur();
            boutiqueDao.mettreAJour(cx, boutique);
            utilisateurDao.modifierRole(cx, proprietaire.getId(), Role.VENDEUR);
            return boutique;
        });
    }

    private static void validerDemande(String nom, String description, String coordonnees) {
        exigerTexte(nom, "Le nom de la boutique est obligatoire.");
        exigerTexte(description, "La description de la boutique est obligatoire.");
        exigerTexte(coordonnees, "Les coordonnées de reversement sont obligatoires.");
        if (nom.trim().length() > LONGUEUR_MAX_NOM) {
            throw new BoutiqueInvalideException("Le nom ne doit pas dépasser 150 caractères.");
        }
        if (coordonnees.trim().length() > LONGUEUR_MAX_COORDONNEES) {
            throw new BoutiqueInvalideException(
                    "Les coordonnées de reversement ne doivent pas dépasser 255 caractères.");
        }
    }

    private static void exigerTexte(String valeur, String message) {
        if (valeur == null || valeur.isBlank()) {
            throw new BoutiqueInvalideException(message);
        }
    }

    private static void exigerRole(Utilisateur acteur, Role role, String message) {
        if (acteur == null || acteur.getId() == null || acteur.getId() <= 0
                || acteur.getRole() != role) {
            throw new AccesInterditException(message);
        }
    }

    private static void validerIdBoutique(Long idBoutique) {
        if (idBoutique == null || idBoutique <= 0) {
            throw new BoutiqueInvalideException("L'identifiant de la boutique est invalide.");
        }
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
