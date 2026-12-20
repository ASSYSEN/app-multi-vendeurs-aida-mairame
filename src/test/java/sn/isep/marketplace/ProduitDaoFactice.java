package sn.isep.marketplace.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import sn.isep.marketplace.dao.ProduitDao;
import sn.isep.marketplace.modele.Produit;

public class ProduitDaoFactice implements ProduitDao {

    private final Map<Long, Produit> produits = new HashMap<>();
    private long prochainId = 1;

    @Override
    public Produit enregistrer(Produit produit) {
        produit.setId(prochainId++);
        produits.put(produit.getId(), produit);
        return produit;
    }

    @Override
    public Optional<Produit> trouverParId(Long id) {
        return Optional.ofNullable(produits.get(id));
    }

    @Override
    public List<Produit> listerParCategorie(Long categorieId) {
        List<Produit> resultat = new ArrayList<>();
        for (Produit p : produits.values()) {
            if (p.getCategorieId().equals(categorieId)) {
                resultat.add(p);
            }
        }
        return resultat;
    }

    @Override
    public List<Produit> listerTous() {
        return new ArrayList<>(produits.values());
    }
}
