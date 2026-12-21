package sn.isep.marketplace.modele;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import sn.isep.marketplace.service.exception.CommandeInvalideException;


class CommandeTest {

    private Commande commandeVide() {
        return new Commande(1L, "Aida", "Dakar", "Plateau", null);
    }

    // Crée une sous-commande et la fait avancer jusqu'au statut voulu
    private SousCommande sousCommandeAu(StatutSousCommande cible) {
        SousCommande sc = new SousCommande(10L);
        if (cible == StatutSousCommande.EN_ATTENTE) {
            return sc;
        }
        StatutSousCommande[] chaine = {
            StatutSousCommande.PAYEE, StatutSousCommande.EN_PREPARATION,
            StatutSousCommande.EXPEDIEE, StatutSousCommande.LIVREE };
        for (StatutSousCommande s : chaine) {
            sc.changerStatut(s);
            if (s == cible) {
                break;
            }
        }
        return sc;
    }

    // RG-11
    @Test
    void commandeSansSousCommandeExpedieeEstAnnulable() {
        Commande c = commandeVide();
        c.ajouterSousCommande(sousCommandeAu(StatutSousCommande.EN_ATTENTE));
        c.ajouterSousCommande(sousCommandeAu(StatutSousCommande.EN_PREPARATION));
        c.annuler();
        assertEquals(StatutCommande.ANNULEE, c.getStatut());
        for (SousCommande sc : c.getSousCommandes()) {
            assertEquals(StatutSousCommande.ANNULEE, sc.getStatut());
        }
    }

    // RG-11
    @Test
    void sousCommandeExpedieeBloqueLAnnulation() {
        Commande c = commandeVide();
        c.ajouterSousCommande(sousCommandeAu(StatutSousCommande.EXPEDIEE));
        assertThrows(CommandeInvalideException.class, c::annuler);
        assertEquals(StatutCommande.EN_ATTENTE, c.getStatut());
    }

    // RG-11
    @Test
    void sousCommandeLivreeBloqueLAnnulation() {
        Commande c = commandeVide();
        c.ajouterSousCommande(sousCommandeAu(StatutSousCommande.LIVREE));
        assertThrows(CommandeInvalideException.class, c::annuler);
    }

    // RG-11 : refus total, aucune sous-commande n'est touchée
    @Test
    void refusNeModifieAucuneSousCommande() {
        Commande c = commandeVide();
        SousCommande enPreparation = sousCommandeAu(StatutSousCommande.EN_PREPARATION);
        c.ajouterSousCommande(enPreparation);
        c.ajouterSousCommande(sousCommandeAu(StatutSousCommande.EXPEDIEE));
        assertThrows(CommandeInvalideException.class, c::annuler);
        assertEquals(StatutSousCommande.EN_PREPARATION, enPreparation.getStatut());
    }

    // RG-11
    @Test
    void onNePeutPasAnnulerDeuxFois() {
        Commande c = commandeVide();
        c.annuler();
        assertThrows(CommandeInvalideException.class, c::annuler);
    }
}