package sn.isep.marketplace.modele;

/** Résumé d'une offre dont le stock disponible est sous son seuil positif. */
public record OffreSousSeuil(Long idOffre, String nomProduit, int stockDisponible, int seuilAlerte) {
}
