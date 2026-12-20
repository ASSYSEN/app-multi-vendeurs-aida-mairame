package sn.isep.marketplace.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.sql.Connection;
import java.sql.SQLException;

import sn.isep.marketplace.dao.ProduitDao;
import sn.isep.marketplace.modele.Produit;

public class ProduitDaoFactice implements ProduitDao {

    private final Map<Long, Produit> produits = new HashMap<>();
    private long prochainId = 1;
    private boolean echecInsertionAttribut;

    @Override
    public Produit enregistrer(Connection cx, Produit produit) throws SQLException {
        produit.setId(prochainId++);
        if (echecInsertionAttribut && !produit.getAttributs().isEmpty()) {
            throw new SQLException("Échec simulé pendant l'insertion d'un attribut.");
        }
        produits.put(produit.getId(), produit);
        return produit;
    }

    void echouerInsertionAttribut(boolean echouer) { echecInsertionAttribut = echouer; }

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

    @Override
    public List<Produit> rechercherParNom(String texte) {
        String recherche = texte.toLowerCase(java.util.Locale.ROOT);
        return produits.values().stream()
                .filter(p -> p.getNom().toLowerCase(java.util.Locale.ROOT).contains(recherche))
                .limit(20).toList();
    }
}
