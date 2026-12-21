package sn.isep.marketplace.modele;

import java.util.List;
import java.util.Map;

/** Comptages de facettes produits par cinq requêtes GROUP BY fixes. */
public record FacettesRecherche(List<ValeurFacette> categories, List<ValeurFacette> marques,
                                List<ValeurFacette> etats, List<ValeurFacette> boutiques,
                                Map<String, List<ValeurFacette>> attributs) {
    public FacettesRecherche {
        categories = List.copyOf(categories);
        marques = List.copyOf(marques);
        etats = List.copyOf(etats);
        boutiques = List.copyOf(boutiques);
        attributs = attributs.entrySet().stream().collect(java.util.stream.Collectors.toUnmodifiableMap(
                Map.Entry::getKey, entry -> List.copyOf(entry.getValue())));
    }
}
