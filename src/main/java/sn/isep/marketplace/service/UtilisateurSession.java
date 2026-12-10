package sn.isep.marketplace.service;

import sn.isep.marketplace.modele.Utilisateur;

import java.util.Optional;

public final class UtilisateurSession {
    private static Utilisateur utilisateurConnecte;

    private UtilisateurSession() {
        // Classe utilitaire : pas d’instance.
    }

    public static synchronized void ouvrir(Utilisateur utilisateur) {
        if (utilisateur == null) {
            throw new IllegalArgumentException("L'utilisateur est obligatoire.");
        }
        utilisateurConnecte = utilisateur;
    }

    public static synchronized Optional<Utilisateur> getUtilisateurConnecte() {
        return Optional.ofNullable(utilisateurConnecte);
    }

    public static synchronized boolean estConnecte() {
        return utilisateurConnecte != null;
    }

    public static synchronized void fermer() {
        utilisateurConnecte = null;
    }
}