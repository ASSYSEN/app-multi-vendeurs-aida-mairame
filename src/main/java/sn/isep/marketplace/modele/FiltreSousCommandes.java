package sn.isep.marketplace.modele;

import java.util.List;

/** Groupes de statuts affichables dans l'espace vendeur. */
public enum FiltreSousCommandes {
    A_TRAITER(List.of(StatutSousCommande.PAYEE, StatutSousCommande.EN_PREPARATION)),
    EXPEDIEES(List.of(StatutSousCommande.EXPEDIEE)),
    TERMINEES(List.of(StatutSousCommande.LIVREE)),
    ANNULEES(List.of(StatutSousCommande.ANNULEE)),
    TOUTES(List.of(StatutSousCommande.PAYEE, StatutSousCommande.EN_PREPARATION,
            StatutSousCommande.EXPEDIEE, StatutSousCommande.LIVREE, StatutSousCommande.ANNULEE));

    private final List<StatutSousCommande> statuts;

    FiltreSousCommandes(List<StatutSousCommande> statuts) {
        this.statuts = statuts;
    }

    public List<StatutSousCommande> getStatuts() {
        return statuts;
    }

    @Override
    public String toString() {
        return switch (this) {
            case A_TRAITER -> "À traiter";
            case EXPEDIEES -> "Expédiées";
            case TERMINEES -> "Terminées";
            case ANNULEES -> "Annulées";
            case TOUTES -> "Toutes";
        };
    }
}
