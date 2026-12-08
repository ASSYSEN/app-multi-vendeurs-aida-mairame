package sn.isep.marketplace.modele;

public enum Role {
    ADMIN,
    CLIENT,
    VENDEUR;
    public boolean peutAcheter(){
        return this == CLIENT || this == VENDEUR;
    }
}
