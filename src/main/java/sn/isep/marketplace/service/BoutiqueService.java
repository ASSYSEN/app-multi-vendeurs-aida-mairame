package sn.isep.marketplace.service;

import sn.isep.marketplace.dao.BoutiqueDao;
import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.exception.BoutiqueInvalideException;

public class BoutiqueService {

    private final BoutiqueDao boutiqueDao;

    public BoutiqueService(BoutiqueDao boutiqueDao) {
        this.boutiqueDao = boutiqueDao;
    }

    // EF-02
    public Boutique demanderOuverture(Utilisateur acteur, String nom,
                                      String description,
                                      String coordonneesReversement) {
        if (acteur == null) {
            throw new AccesRefuseException("Vous devez être connecté.");
        }
        exigerTexte(nom, "Le nom de la boutique est obligatoire.");
        exigerTexte(description, "La description est obligatoire.");
        exigerTexte(coordonneesReversement,
            "Les coordonnées de reversement sont obligatoires.");

        if (boutiqueDao.trouverParProprietaire(acteur.getId()).isPresent()) {
            throw new BoutiqueInvalideException(
                "Vous avez déjà une boutique.");
        }

        Boutique boutique = new Boutique(nom.trim(), description.trim(),
            coordonneesReversement.trim(), acteur.getId());
        return boutiqueDao.enregistrer(boutique);
    }

    // EF-03
    public Boutique valider(Utilisateur acteur, Long idBoutique) {
        exigerAdmin(acteur);
        Boutique boutique = chargerBoutique(idBoutique);
        boutique.validerBoutique();
        boutiqueDao.mettreAJour(boutique);
        return boutique;
    }

    // EF-03 + RG-01
    public Boutique suspendre(Utilisateur acteur, Long idBoutique) {
        exigerAdmin(acteur);
        Boutique boutique = chargerBoutique(idBoutique);
        boutique.suspendreBoutique();
        boutiqueDao.mettreAJour(boutique);
        // RG-01 : à compléter quand les offres existeront.
        // Désactiver toutes les offres de cette boutique,
        // dans la même transaction que la suspension.
        return boutique;
    }

    // EF-03
    public Boutique reactiver(Utilisateur acteur, Long idBoutique) {
        exigerAdmin(acteur);
        Boutique boutique = chargerBoutique(idBoutique);
        boutique.reactiverBoutique();
        boutiqueDao.mettreAJour(boutique);
        return boutique;
    }

    // Méthodes privées

    private void exigerTexte(String valeur, String message) {
        if (valeur == null || valeur.isBlank()) {
            throw new BoutiqueInvalideException(message);
        }
    }

    private void exigerAdmin(Utilisateur acteur) {
        if (acteur == null || acteur.getRole() != Role.ADMIN) {
            throw new AccesRefuseException(
                "Action réservée à l'administrateur.");
        }
    }

    private Boutique chargerBoutique(Long idBoutique) {
        return boutiqueDao.trouverParId(idBoutique)
            .orElseThrow(() -> new BoutiqueInvalideException(
                "Boutique introuvable."));
    }
}