package sn.isep.marketplace.service;

import sn.isep.marketplace.modele.EvenementSuivi;
import sn.isep.marketplace.modele.Expedition;
import sn.isep.marketplace.modele.StatutLivraison;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.security.SecureRandom;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Produit un événement de suivi à chaque avancée explicite par le vendeur. */
public class TransporteurSimuleur implements TransporteurSimule {
    private static final DateTimeFormatter FORMAT_DATE_SUIVI = DateTimeFormatter.BASIC_ISO_DATE;
    private final SecureRandom aleatoire = new SecureRandom();
    private final Set<String> numerosGeneres = new HashSet<>();
    private final boolean livraisonReussie;

    public TransporteurSimuleur() {
        this(true);
    }

    public TransporteurSimuleur(boolean livraisonReussie) {
        this.livraisonReussie = livraisonReussie;
    }

    @Override
    public synchronized String genererNumeroSuivi(Long idSousCommande) {
        if (idSousCommande == null || idSousCommande <= 0) {
            throw new IllegalArgumentException("L'identifiant de sous-commande est invalide.");
        }
        String prefixe = String.format(Locale.ROOT, "SUI-%d-%s-", idSousCommande,
                LocalDate.now().format(FORMAT_DATE_SUIVI));
        for (int tentative = 0; tentative < 10_000; tentative++) {
            String numero = prefixe + String.format(Locale.ROOT, "%04d", aleatoire.nextInt(10_000));
            if (numerosGeneres.add(numero)) return numero;
        }
        throw new IllegalStateException("Tous les numéros de suivi possibles ont été utilisés aujourd'hui.");
    }

    @Override
    public EvenementSuivi avancer(Expedition expedition) {
        StatutLivraison suivant = switch (expedition.getStatut()) {
            case EXPEDIEE -> StatutLivraison.EN_TRANSIT;
            case EN_TRANSIT -> livraisonReussie ? StatutLivraison.LIVREE : StatutLivraison.ECHEC;
            case PREPAREE, LIVREE, ECHEC -> throw new IllegalStateException(
                    "Aucun nouvel événement de suivi n'est disponible pour cette expédition.");
        };
        String description = switch (suivant) {
            case EN_TRANSIT -> "Le colis est en transit.";
            case LIVREE -> "Le colis a été livré au destinataire.";
            case ECHEC -> "La livraison a échoué. Le transporteur doit intervenir.";
            case PREPAREE, EXPEDIEE -> throw new IllegalStateException("Événement inattendu.");
        };
        return new EvenementSuivi(LocalDateTime.now(), suivant, description, expedition.getId());
    }
}
