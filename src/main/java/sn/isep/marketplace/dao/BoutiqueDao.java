package sn.isep.marketplace.dao;

import java.util.List;
import java.util.Optional;

import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.StatutBoutique;

public interface BoutiqueDao {
    
    Boutique enregistrer(Boutique boutique);

    void mettreAJour(Boutique boutique);

    Optional<Boutique> trouverParId(Long id);

    Optional<Boutique> trouverParProprietaire(Long proprietaireId);

    List<Boutique> listerParStatut(StatutBoutique statut, int page, int taille);
}