package sn.isep.marketplace.modele;

import java.math.BigDecimal;

import sn.isep.marketplace.service.exception.BoutiqueInvalideException;

public class Boutique {

    private Long id;
    private String nom;
    private String description;
    private  StatutBoutique statut;
    private String coordonneesReversement;
    private BigDecimal tauxCommission;
    private Long proprietaireId;

    public Boutique (String nom, String description, String coordonneesReversement, Long proprietaireId){
        
        this.nom=nom;
        this.description=description;
        this.statut=StatutBoutique.EN_ATTENTE;
        this.coordonneesReversement=coordonneesReversement;
        this.proprietaireId=proprietaireId;
        this.tauxCommission=null;
    }

    public Boutique(Long id, String nom, String description,
                    StatutBoutique statut, String coordonneesReversement,
                    BigDecimal tauxCommission, Long proprietaireId) {
        this.id = id;
        this.nom = nom;
        this.description = description;
        this.statut = statut;
        this.coordonneesReversement = coordonneesReversement;
        this.tauxCommission = tauxCommission;
        this.proprietaireId = proprietaireId;
    }

    public Long getId (){
        return id;
    }

    public String getNom(){
        return nom;
    }
    public String getDescription(){
        return description;
    }

    public StatutBoutique getStatut (){
        return statut;
    }

    public String getCoordonneesReversement(){
        return coordonneesReversement;
    }
    public BigDecimal getTauxCommission() {
        return tauxCommission; 
        }
    public Long getProprietaireId(){
        return proprietaireId;
    }


    public void setId(Long id){
        this.id=id;
    }

    public void setNom(String nom){
        this.nom=nom;
    }

    public void setDescription(String description){
        this.description=description;
    }

    public void setcoordonneesReversement(String coordonneesReversement){
        this.coordonneesReversement=coordonneesReversement;
    }
    public void setTauxCommission(BigDecimal tauxCommission) {
        this.tauxCommission = tauxCommission;
    }
    
    public void validerBoutique(){
        if(statut != StatutBoutique.EN_ATTENTE){
            throw new BoutiqueInvalideException("Seule les boutiques en attente de validation peuvent être validées !");
        } 
        statut=StatutBoutique.VALIDEE;
    }

    public void suspendreBoutique(){
        if (statut != StatutBoutique.VALIDEE){
            throw new BoutiqueInvalideException("Seule une boutique validee peut être suspendue!");
        }
        statut=StatutBoutique.SUSPENDUE;
         
    }

    public void reactiverBoutique(){
        if(statut != StatutBoutique.SUSPENDUE){
            throw new BoutiqueInvalideException("On ne peut quand même pas réactiver une boutique qui n'est pas suspendue");
        } 
        statut=StatutBoutique.VALIDEE;
    }
}