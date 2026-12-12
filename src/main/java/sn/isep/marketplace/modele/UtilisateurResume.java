package sn.isep.marketplace.modele;

public class UtilisateurResume {
    private final Long id;
    private final String nom;
    private final String email;
    private final String telephone;
    private final Role role;
    public UtilisateurResume(Long id , String nom, String email,String telephone, Role role){
        this.id = id;
        this.nom =nom;
        this.email = email;
        this.telephone = telephone;
        this.role = role;
    }

    public Long getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getEmail() {
        return email;
    }

    public String getTelephone() {
        return telephone;
    }

    public Role getRole() {
        return role;
    }
}
