package sn.isep.marketplace.modele;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Critères indépendants de l'interface pour rechercher les offres du catalogue. */
public record CritereRecherche(String texte, Long categorieId, BigDecimal prixMinimum,
                               BigDecimal prixMaximum, Long boutiqueId, String marque,
                               Map<String, List<String>> attributs, boolean uniquementDisponibles,
                               TriRecherche tri, int page, int taille) {
    public static final int TAILLE_PAR_DEFAUT = 12;
    public static final int TAILLE_MAXIMALE = 50;

    public CritereRecherche {
        if (attributs == null || attributs.isEmpty()) {
            attributs = Map.of();
        } else {
            Map<String, List<String>> copie = new LinkedHashMap<>();
            attributs.forEach((nom, valeurs) -> copie.put(nom, valeurs == null ? List.of()
                    : java.util.Collections.unmodifiableList(new java.util.ArrayList<>(valeurs))));
            attributs = java.util.Collections.unmodifiableMap(copie);
        }
        if (tri == null) tri = TriRecherche.PERTINENCE;
    }

    public CritereRecherche(String texte, Long categorieId, BigDecimal prixMinimum,
                            BigDecimal prixMaximum, Long boutiqueId, String marque,
                            Map<String, List<String>> attributs, boolean uniquementDisponibles,
                            TriRecherche tri, int page) {
        this(texte, categorieId, prixMinimum, prixMaximum, boutiqueId, marque, attributs,
                uniquementDisponibles, tri, page, TAILLE_PAR_DEFAUT);
    }
}
