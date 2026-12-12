package sn.isep.marketplace.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import sn.isep.marketplace.dao.BoutiqueDao;
import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.StatutBoutique;

public class BoutiqueDaoFactice implements BoutiqueDao {

    private final Map<Long, Boutique> boutiques = new HashMap<>();
    private long prochainId = 1;

    @Override
    public Boutique enregistrer(Boutique boutique) {
        boutique.setId(prochainId++);
        boutiques.put(boutique.getId(), boutique);
        return boutique;
    }

    @Override
    public void mettreAJour(Boutique boutique) {
        boutiques.put(boutique.getId(), boutique);
    }

    @Override
    public Optional<Boutique> trouverParId(Long id) {
        return Optional.ofNullable(boutiques.get(id));
    }

    @Override
    public Optional<Boutique> trouverParProprietaire(Long proprietaireId) {
        for (Boutique b : boutiques.values()) {
            if (b.getProprietaireId().equals(proprietaireId)) {
                return Optional.of(b);
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Boutique> listerParStatut(StatutBoutique statut, int page, int taille) {
        List<Boutique> filtrees = new ArrayList<>();
        for (Boutique b : boutiques.values()) {
            if (b.getStatut() == statut) {
                filtrees.add(b);
            }
        }
        filtrees.sort((a, b) -> a.getId().compareTo(b.getId()));
        int debut = Math.min(page * taille, filtrees.size());
        int fin = Math.min(debut + taille, filtrees.size());
        return filtrees.subList(debut, fin);
    }
}