package sn.isep.marketplace.service;

import sn.isep.marketplace.dao.UtilisateurDao;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.modele.UtilisateurResume;
import sn.isep.marketplace.service.exception.AccesDonneesException;
import sn.isep.marketplace.service.exception.EmailDejaUtiliseException;
import sn.isep.marketplace.service.exception.IdentifiantsInvalidesException;
import sn.isep.marketplace.service.exception.ValidationException;
import sn.isep.marketplace.util.ConnexionBd;
import sn.isep.marketplace.util.HachageMotDePasse;

import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import java.security.spec.InvalidKeySpecException;

public class UtilisateurService {
    private static final int LONGUEUR_MAX_NOM = 120;
    private static final Pattern NOM_AVEC_LETTRE = Pattern.compile(".*\\p{L}.*");
    private static final Pattern EMAIL_VALIDE = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern TELEPHONE_VALIDE = Pattern.compile("(?:\\+221|00221)?7[05678]\\d{7}");
    private static final String SEL_FICTIF = "MDEyMzQ1Njc4OWFiY2RlZg==";
    private static final char[] MOT_DE_PASSE_FICTIF = "mot-de-passe-fictif".toCharArray();

    private final UtilisateurDao dao;
    private final ConnexionBd db;

    public UtilisateurService(UtilisateurDao dao, ConnexionBd db) {
        this.dao = dao;
        this.db = db;
    }

    public Utilisateur inscrire(String nom, String email, char[] motDePasse, String telephone) {
        try {
            String nomNormalise = validerNom(nom);
            String emailNormalise = validerEmail(email);
            String telephoneNormalise = validerTelephone(telephone);
            validerMotDePasse(motDePasse);

            try (Connection cx = db.ouvrir()) {
                cx.setAutoCommit(false);
                try {
                    if (dao.trouverParEmail(cx, emailNormalise).isPresent()) {
                        throw new EmailDejaUtiliseException();
                    }

                    String sel = HachageMotDePasse.genererSel();
                    String hash = HachageMotDePasse.hacher(motDePasse, sel);
                    Utilisateur utilisateur = new Utilisateur(
                            nomNormalise, emailNormalise, hash, sel,
                            telephoneNormalise, Role.CLIENT);
                    Utilisateur inscrit = dao.inserer(cx, utilisateur);
                    cx.commit();
                    return inscrit;
                } catch (SQLIntegrityConstraintViolationException e) {
                    rollback(cx, e);
                    if ("23000".equals(e.getSQLState())) {
                        throw new EmailDejaUtiliseException(e);
                    }
                    throw new AccesDonneesException("Échec de l'inscription.", e);
                } catch (SQLException e) {
                    rollback(cx, e);
                    if ("23000".equals(e.getSQLState())) {
                        throw new EmailDejaUtiliseException(e);
                    }
                    throw new AccesDonneesException("Impossible d'enregistrer le compte.", e);
                } catch (RuntimeException e) {
                    rollback(cx, e);
                    throw e;
                }
            } catch (SQLException e) {
                throw new AccesDonneesException("Impossible d'accéder à la base de données.", e);
            }
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Impossible de sécuriser le mot de passe.", e);
        } finally {
            effacer(motDePasse);
        }
    }

    public Utilisateur seConnecter(String email, char[] motDePasse) {
        try {
            String emailNormalise = validerEmail(email);
            validerMotDePasseConnexion(motDePasse);

            try (Connection cx = db.ouvrir()) {
                Optional<Utilisateur> resultat = dao.trouverParEmail(cx, emailNormalise);
                if (resultat.isEmpty()) {
                    char[] motDePasseFictif = MOT_DE_PASSE_FICTIF.clone();
                    try {
                        HachageMotDePasse.hacher(motDePasseFictif, SEL_FICTIF);
                    } finally {
                        effacer(motDePasseFictif);
                    }
                    throw new IdentifiantsInvalidesException();
                }

                Utilisateur utilisateur = resultat.get();
                if (!HachageMotDePasse.verifier(
                        motDePasse, utilisateur.getSel(), utilisateur.getMotDePasseHash())) {
                    throw new IdentifiantsInvalidesException();
                }
                return utilisateur;
            } catch (SQLException e) {
                throw new AccesDonneesException("Impossible d'accéder à la base de données.", e);
            }
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Impossible de vérifier le mot de passe.", e);
        } finally {
            effacer(motDePasse);
        }
    }

    private static String validerNom(String nom) {
        if (nom == null || nom.isBlank())
            throw new ValidationException("Le nom est obligatoire.");
        String normalise = nom.trim();
        if (normalise.length() > LONGUEUR_MAX_NOM) {
            throw new ValidationException("Le nom ne doit pas dépasser 120 caractères.");
        }
        if (!NOM_AVEC_LETTRE.matcher(normalise).matches()) {
            throw new ValidationException("Le nom doit contenir au moins une lettre.");
        }
        return normalise;
    }

    private static String validerEmail(String email) {
        if (email == null || email.isBlank())
            throw new ValidationException("L'adresse e-mail est obligatoire.");
        String normalise = email.trim().toLowerCase(Locale.ROOT);
        if (normalise.length() > 190 || !EMAIL_VALIDE.matcher(normalise).matches()) {
            throw new ValidationException("L'adresse e-mail n'est pas valide.");
        }
        return normalise;
    }

    private static String validerTelephone(String telephone) {
        if (telephone == null || telephone.isBlank())
            throw new ValidationException("Le téléphone est obligatoire.");
        String normalise = telephone.trim().replaceAll("[\\s-]", "");
        if (!TELEPHONE_VALIDE.matcher(normalise).matches()) {
            throw new ValidationException("Saisissez un numéro sénégalais valide, par exemple 77 123 45 67.");
        }
        return normalise.replaceFirst("^(\\+221|00221)", "");
    }

    private static void validerMotDePasse(char[] motDePasse) {
        if (motDePasse == null || motDePasse.length < 8) {
            throw new ValidationException("Le mot de passe doit contenir au moins 8 caractères.");
        }
    }

    private static void validerMotDePasseConnexion(char[] motDePasse) {
        if (motDePasse == null || motDePasse.length == 0) {
            throw new ValidationException("Le mot de passe est obligatoire.");
        }
    }

    private static void effacer(char[] motDePasse) {
        if (motDePasse != null)
            Arrays.fill(motDePasse, '\0');
    }

    private static void rollback(Connection cx, Exception cause) {
        try {
            cx.rollback();
        } catch (SQLException rollbackErreur) {
            cause.addSuppressed(rollbackErreur);
        }
    }

    public List<UtilisateurResume> listerUtilisateurs() {
        try (Connection cx = db.ouvrir()) {
            return dao.lister(cx);
        } catch (SQLException e) {
            throw new AccesDonneesException(
                    "Impossible de récupérer la liste des utilisateurs.", e);
        }
    }
}
