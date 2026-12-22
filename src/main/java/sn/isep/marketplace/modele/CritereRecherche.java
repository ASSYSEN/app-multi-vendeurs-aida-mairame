package sn.isep.marketplace.modele;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Critères indépendants de l'interface pour rechercher les offres du catalogue. */
public record CritereRecherche(String texte, Long categorieId, BigDecimal prixMinimum,
                               BigDecimal prixMaximum, Long boutiqueId, String marque,
                               Map<String, List<String>> attributs, boolean uniquementDisponibles,
                               TriRecherche tri, int page, int taille, EtatOffre etat,
                               List<String> marques, List<Long> boutiques, List<EtatOffre> etats) {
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
        marques = marques == null ? List.of() : List.copyOf(marques);
        boutiques = boutiques == null ? List.of() : List.copyOf(boutiques);
        etats = etats == null ? List.of() : List.copyOf(etats);
    }

    public CritereRecherche(String texte, Long categorieId, BigDecimal prixMinimum,
                            BigDecimal prixMaximum, Long boutiqueId, String marque,
                            Map<String, List<String>> attributs, boolean uniquementDisponibles,
                            TriRecherche tri, int page) {
        this(texte, categorieId, prixMinimum, prixMaximum, boutiqueId, marque, attributs,
                uniquementDisponibles, tri, page, TAILLE_PAR_DEFAUT, null, List.of(), List.of(), List.of());
    }

    public CritereRecherche(String texte, Long categorieId, BigDecimal prixMinimum,
                            BigDecimal prixMaximum, Long boutiqueId, String marque,
                            Map<String, List<String>> attributs, boolean uniquementDisponibles,
                            TriRecherche tri, int page, int taille) {
        this(texte, categorieId, prixMinimum, prixMaximum, boutiqueId, marque, attributs,
                uniquementDisponibles, tri, page, taille, null, List.of(), List.of(), List.of());
    }

    public CritereRecherche(String texte, Long categorieId, BigDecimal prixMinimum,
                            BigDecimal prixMaximum, Long boutiqueId, String marque,
                            Map<String, List<String>> attributs, boolean uniquementDisponibles,
                            TriRecherche tri, int page, int taille, EtatOffre etat) {
        this(texte, categorieId, prixMinimum, prixMaximum, boutiqueId, marque, attributs,
                uniquementDisponibles, tri, page, taille, etat, List.of(), List.of(), List.of());
    }
}
