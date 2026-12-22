package sn.isep.marketplace.modele;

/** Offre enrichie des données produit et boutique nécessaires au catalogue. */
public record OffreRecherche(Offre offre, Produit produit, Long boutiqueId, String nomBoutique) { }
