package sn.isep.marketplace.modele;

public enum StatutBoutique {
   EN_ATTENTE,
   VALIDEE,
   SUSPENDUE;
   public boolean peutPublierDesOffres(){
    return this == VALIDEE;
   }
}
