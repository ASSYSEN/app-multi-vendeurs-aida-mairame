package sn.isep.marketplace.modele;

import java.time.LocalDateTime;
import java.util.Objects;

public class Utilisateur {

    private Long id;
    private String nom;
    private final String email;
    private final String motDePasseHash;
    private final String sel;
    private String telephone;
    private Role role;
    private LocalDateTime dateCreation;
    /** Reconstruction depuis une ligne de la base (utilisé par le DAO). */
    public Utilisateur(Long id, String nom, String email, String motDePasseHash,
                       String sel, String telephone, Role role,
                       LocalDateTime dateCreation) {
        this.id = id;
        this.nom = Objects.requireNonNull(nom, "Le nom est obligatoire");
        this.email = Objects.requireNonNull(email, "L'e-mail est obligatoire");
        this.motDePasseHash = Objects.requireNonNull(motDePasseHash, "Le hash est obligatoire");
        this.sel = Objects.requireNonNull(sel, "Le sel est obligatoire");
        this.telephone = Objects.requireNonNull(telephone, "Le téléphone est obligatoire");
        this.role = Objects.requireNonNull(role, "Le rôle est obligatoire");
        this.dateCreation = dateCreation;
    }
    /** Nouvelle inscription : l'id et la date sont attribués par la base. */
    public Utilisateur(String nom, String email, String motDePasseHash,
                       String sel, String telephone, Role role) {
                        // Appelle du second constructeur afin d'eviter de refaire les validations
        this(null, nom, email, motDePasseHash, sel, telephone, role, null);
    }

    

    // --- Règle métier : la validation de la boutique par l'administrateur ---
    public void devenirVendeur() {
        if (role != Role.CLIENT) {
            throw new IllegalStateException(
                "Seul un client peut devenir vendeur (rôle actuel : " + role + ")");
        }
        this.role = Role.VENDEUR;
    }

    // --- Accesseurs ---
    public Long getId() { return id; }
    public String getNom() { return nom; }
    public String getEmail() { return email; }
    public String getMotDePasseHash() { return motDePasseHash; }
    public String getSel() { return sel; }
    public String getTelephone() { return telephone; }
    public Role getRole() { return role; }
    public LocalDateTime getDateCreation() { return dateCreation; }

    // --- Modifications autorisées ---
    /** Appelé par le DAO après l'insertion, avec l'id généré par la base. */
    public void setId(Long id) { this.id = id; }
    public void setNom(String nom) { this.nom = Objects.requireNonNull(nom); }
    public void setTelephone(String telephone) { this.telephone = Objects.requireNonNull(telephone); }

    // L'e-mail est unique et sert d'identité : deux utilisateurs avec le même e-mail sont égaux.
    @Override
    public boolean equals(Object o) {
        return o instanceof Utilisateur autre && email.equals(autre.email);
    }

    @Override
    public int hashCode() {
        return Objects.hash(email);
    }

    
    @Override
    public String toString() {
        return "Utilisateur#" + id + " " + nom + " <" + email + "> (" + role + ")";
    }
}