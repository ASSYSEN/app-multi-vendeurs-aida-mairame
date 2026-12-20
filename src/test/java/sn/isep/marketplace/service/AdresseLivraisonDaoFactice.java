package sn.isep.marketplace.service;

import sn.isep.marketplace.dao.AdresseLivraisonDao;
import sn.isep.marketplace.modele.AdresseLivraison;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

class AdresseLivraisonDaoFactice implements AdresseLivraisonDao {
    private final Map<Long, AdresseLivraison> adresses = new LinkedHashMap<>();
    private long prochainId = 1;

    @Override public void verrouillerUtilisateur(Connection cx, Long idUtilisateur) { }
    @Override public AdresseLivraison ajouter(Connection cx, AdresseLivraison a) {
        a.setId(prochainId++); adresses.put(a.getId(), a); return a;
    }
    @Override public void modifier(Connection cx, AdresseLivraison a) { adresses.put(a.getId(), a); }
    @Override public void supprimer(Connection cx, Long id) { adresses.remove(id); }
    @Override public List<AdresseLivraison> listerParUtilisateur(Connection cx, Long idUtilisateur) {
        return adresses.values().stream().filter(a -> idUtilisateur.equals(a.getIdUtilisateur())).toList();
    }
    @Override public Optional<AdresseLivraison> trouverParId(Connection cx, Long id) {
        return Optional.ofNullable(adresses.get(id));
    }
    @Override public void retirerStatutParDefautAutres(Connection cx, Long idUtilisateur, Long idConservee) {
        for (AdresseLivraison a : new ArrayList<>(adresses.values())) {
            if (idUtilisateur.equals(a.getIdUtilisateur()) && !a.getId().equals(idConservee)) a.setParDefaut(false);
        }
    }
}
