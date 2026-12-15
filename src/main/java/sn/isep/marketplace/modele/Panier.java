package sn.isep.marketplace.modele;

import sn.isep.marketplace.service.exception.PanierInvalideException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Panier {

    private Long id;
    private final Long idUtilisateur;
    private final LocalDateTime dateCreation;
    private final List<LignePanier> lignes = new ArrayList<>();

    public Panier(Long idUtilisateur) {
        this(null, idUtilisateur, LocalDateTime.now());
    }

    public Panier(Long id, Long idUtilisateur, LocalDateTime dateCreation) {
        this.id = id;
        this.idUtilisateur = idUtilisateur;
        this.dateCreation = dateCreation;
    }
    // Utilisé par le DAO pour reconstruire un panier lu en base
    public void chargerLigne(LignePanier ligne) {
        lignes.add(ligne);
    }
    // EF-16 : le panier peut contenir des offres de plusieurs vendeurs
    public void ajouterOffre(Long idOffre, int quantite) {
        if (quantite <= 0) {
            throw new PanierInvalideException("La quantité doit être positive.");
        }
        for (LignePanier l : lignes) {
            if (l.getIdOffre().equals(idOffre)) {
                l.setQuantite(l.getQuantite() + quantite);
                return;
            }
        }
        lignes.add(new LignePanier(idOffre, quantite));
    }

    public void modifierQuantite(Long idOffre, int quantite) {
        if (quantite <= 0) {
            retirerOffre(idOffre);
            return;
        }
        for (LignePanier l : lignes) {
            if (l.getIdOffre().equals(idOffre)) {
                l.setQuantite(quantite);
                return;
            }
        }
        throw new PanierInvalideException("Cette offre n'est pas dans le panier.");
    }

    public void retirerOffre(Long idOffre) {
        lignes.removeIf(l -> l.getIdOffre().equals(idOffre));
    }

    public void vider() { lignes.clear(); }
    public boolean estVide() { return lignes.isEmpty(); }

    public Long getId() { return id; }
    public Long getIdUtilisateur() { return idUtilisateur; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public List<LignePanier> getLignes() { return Collections.unmodifiableList(lignes); }

    public void setId(Long id) { this.id = id; }
}
