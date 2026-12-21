package sn.isep.marketplace.modele;

public record BoutiqueAdminResume(Long idBoutique, String nomBoutique, String nomProprietaire,
                                  StatutBoutique statut, String coordonneesReversement) {
}
