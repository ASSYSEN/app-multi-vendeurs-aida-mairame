package sn.isep.marketplace.service;

import sn.isep.marketplace.dao.UtilisateurDao;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.util.ConnexionBd;
import sn.isep.marketplace.util.HachageMotDePasse;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Locale;
import java.util.Optional;

public class UtilisateurService {
    private final UtilisateurDao dao;
    private final ConnexionBd db;

    public UtilisateurService(UtilisateurDao dao, ConnexionBd db) {
        this.dao = dao;
        this.db = db;
    }

    public Utilisateur inscrire(
            String nom,
            String email,
            char[] motDePasse,
            String telephone) throws SQLException {

        // Validation et normalisation des champs
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom est obligatoire.");
        }

        String nomNormalise = nom.trim();

        if (!nomNormalise.matches(".*\\p{L}.*")) {
            throw new IllegalArgumentException("Le nom doit contenir au moins une lettre.");
        }

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("L'adresse e-mail est obligatoire.");
        }

        if (telephone == null || telephone.isBlank()) {
            throw new IllegalArgumentException("Le téléphone est obligatoire.");
        }

        String telephoneNormalise = telephone.trim().replaceAll("[\\s-]", "");

        if (!telephoneNormalise.matches("(?:\\+221|00221)?7[05678]\\d{7}")) {
            throw new IllegalArgumentException(
                    "Saisissez un numéro sénégalais valide, par exemple 77 123 45 67.");
        }

        if (motDePasse == null || motDePasse.length < 8) {
            throw new IllegalArgumentException(
                    "Le mot de passe doit contenir au moins 8 caractères.");
        }

        String emailNormalise = email.trim().toLowerCase(Locale.ROOT);

        // Vérifier le format de base de l'e-mail
        if (!emailNormalise.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("L'adresse e-mail n'est pas valide.");
        }

        try (Connection cx = db.ouvrir()) {
            cx.setAutoCommit(false);

            try {
                Optional<Utilisateur> existant = dao.trouverParEmail(cx, emailNormalise);

                if (existant.isPresent()) {
                    throw new IllegalArgumentException(
                            "Cette adresse e-mail est déjà utilisée.");
                }

                String sel = HachageMotDePasse.genererSel();
                String hash;

                try {
                    hash = HachageMotDePasse.hacher(motDePasse, sel);
                } catch (Exception e) {
                    throw new IllegalStateException(
                            "Impossible de sécuriser le mot de passe.", e);
                }

                Utilisateur utilisateur = new Utilisateur(
                        nomNormalise,
                        emailNormalise,
                        hash,
                        sel,
                        telephoneNormalise,
                        Role.CLIENT);

                Utilisateur utilisateurInscrit = dao.inserer(cx, utilisateur);
                cx.commit();

                return utilisateurInscrit;

            } catch (SQLException | RuntimeException e) {
                cx.rollback();
                throw e;
            }
        }
    }

    public Utilisateur seConnecter(String email, char[] motDePasse) throws SQLException {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("L'adresse e-mail est obligatoire.");
        }

        if (motDePasse == null || motDePasse.length == 0) {
            throw new IllegalArgumentException("Le mot de passe est obligatoire.");
        }

        String emailNormalise = email.trim().toLowerCase(Locale.ROOT);

        try (Connection cx = db.ouvrir()) {
            Optional<Utilisateur> resultat = dao.trouverParEmail(cx, emailNormalise);

            if (resultat.isEmpty()) {
                throw new IllegalArgumentException("E-mail ou mot de passe incorrect.");
            }

            Utilisateur utilisateur = resultat.get();

            boolean motDePasseCorrect;
            try {
                motDePasseCorrect = HachageMotDePasse.verifier(
                        motDePasse,
                        utilisateur.getSel(),
                        utilisateur.getMotDePasseHash());
            } catch (Exception e) {
                throw new IllegalStateException(
                        "Impossible de vérifier le mot de passe.", e);
            }

            if (!motDePasseCorrect) {
                throw new IllegalArgumentException("E-mail ou mot de passe incorrect.");
            }

            return utilisateur;
        }
    }
}
