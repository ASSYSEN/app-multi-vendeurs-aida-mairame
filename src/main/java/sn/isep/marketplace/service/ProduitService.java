package sn.isep.marketplace.service;

import sn.isep.marketplace.dao.BoutiqueLectureDao;
import sn.isep.marketplace.dao.CategorieDao;
import sn.isep.marketplace.dao.ProduitDao;
import sn.isep.marketplace.modele.AttributProduit;
import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.Produit;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.StatutBoutique;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.exception.AccesDonneesException;
import sn.isep.marketplace.service.exception.AccesInterditException;
import sn.isep.marketplace.service.exception.BoutiqueInvalideException;
import sn.isep.marketplace.service.exception.CategorieIntrouvableException;
import sn.isep.marketplace.service.exception.ProduitInvalideException;
import sn.isep.marketplace.util.ConnexionBd;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/** Règles métier de création et de consultation des produits. */
public class ProduitService {
    private final ProduitDao produitDao;
    private final CategorieDao categorieDao;
    private final BoutiqueLectureDao boutiqueDao;
    private final Supplier<Connection> ouvrirConnexion;

    public ProduitService(ProduitDao produitDao, CategorieDao categorieDao,
                          BoutiqueLectureDao boutiqueDao, ConnexionBd db) {
        this(produitDao, categorieDao, boutiqueDao, () -> ouvrir(db));
    }

    ProduitService(ProduitDao produitDao, CategorieDao categorieDao,
                   BoutiqueLectureDao boutiqueDao, Supplier<Connection> ouvrirConnexion) {
        this.produitDao = produitDao;
        this.categorieDao = categorieDao;
        this.boutiqueDao = boutiqueDao;
        this.ouvrirConnexion = ouvrirConnexion;
    }

    public Produit creerFiche(String nom, String description, String marque,
                              Long categorieId, List<AttributProduit> attributs) {
        Utilisateur vendeur = vendeurConnecte();
        String nomNormalise = texteObligatoire(nom, "Le nom du produit est obligatoire.");
        String marqueNormalisee = texteObligatoire(marque, "La marque est obligatoire.");
        if (categorieId == null || categorieId <= 0) {
            throw new ProduitInvalideException("La catégorie du produit est invalide.");
        }
        List<AttributProduit> attributsNormalises = normaliserAttributs(attributs);
        Produit produit = new Produit(nomNormalise, nettoyer(description), marqueNormalisee, categorieId);
        for (AttributProduit attribut : attributsNormalises) {
            produit.ajouterAttribut(attribut.getNom(), attribut.getValeur());
        }

        return avecTransaction("Impossible de créer le produit.", cx -> {
            Boutique boutique = boutiqueDao.trouverParProprietaire(cx, vendeur.getId())
                    .orElseThrow(() -> new BoutiqueInvalideException(
                            "Vous devez posséder une boutique validée pour créer un produit."));
            if (boutique.getStatut() != StatutBoutique.VALIDEE) {
                throw new BoutiqueInvalideException(
                        "Votre boutique doit être validée pour créer un produit.");
            }
            if (categorieDao.trouverParId(cx, categorieId).isEmpty()) {
                throw new CategorieIntrouvableException(categorieId);
            }
            return produitDao.enregistrer(cx, produit);
        });
    }

    public Optional<Produit> trouverParId(Long id) {
        if (id == null || id <= 0) {
            throw new ProduitInvalideException("L'identifiant du produit est invalide.");
        }
        return produitDao.trouverParId(id);
    }

    public List<Produit> listerTous() {
        return produitDao.listerTous();
    }

    public List<Produit> rechercherParNom(String texte) {
        vendeurConnecte();
        String recherche = texteObligatoire(texte, "Le nom recherché est obligatoire.");
        return produitDao.rechercherParNom(recherche);
    }

    private static List<AttributProduit> normaliserAttributs(List<AttributProduit> attributs) {
        if (attributs == null || attributs.isEmpty()) return List.of();
        Set<String> noms = new HashSet<>();
        java.util.ArrayList<AttributProduit> normalises = new java.util.ArrayList<>();
        for (AttributProduit attribut : attributs) {
            if (attribut == null) {
                throw new ProduitInvalideException("Un attribut du produit est invalide.");
            }
            String nom = texteObligatoire(attribut.getNom(), "Le nom d'un attribut est obligatoire.");
            String valeur = texteObligatoire(attribut.getValeur(), "La valeur d'un attribut est obligatoire.");
            if (!noms.add(nom.toLowerCase(Locale.ROOT))) {
                throw new ProduitInvalideException("Deux attributs du produit ne peuvent pas avoir le même nom.");
            }
            normalises.add(new AttributProduit(nom, valeur));
        }
        return normalises;
    }

    private <T> T avecTransaction(String message, Operation<T> operation) {
        try (Connection cx = ouvrirConnexion.get()) {
            cx.setAutoCommit(false);
            try {
                T resultat = operation.executer(cx);
                cx.commit();
                return resultat;
            } catch (SQLException e) {
                rollback(cx, e);
                throw new AccesDonneesException(message, e);
            } catch (RuntimeException e) {
                rollback(cx, e);
                throw e;
            }
        } catch (SQLException e) {
            throw new AccesDonneesException(message, e);
        }
    }

    private static void rollback(Connection cx, Exception cause) {
        try { cx.rollback(); }
        catch (SQLException e) { cause.addSuppressed(e); }
    }

    private static Connection ouvrir(ConnexionBd db) {
        try { return db.ouvrir(); }
        catch (SQLException e) { throw new AccesDonneesException("Impossible d'ouvrir la connexion à la base.", e); }
    }

    private static Utilisateur vendeurConnecte() {
        Utilisateur utilisateur = UtilisateurSession.getUtilisateurConnecte().orElse(null);
        if (utilisateur == null || utilisateur.getId() == null || utilisateur.getRole() != Role.VENDEUR) {
            throw new AccesInterditException("Seul un vendeur connecté peut gérer les produits.");
        }
        return utilisateur;
    }

    private static String texteObligatoire(String texte, String message) {
        if (texte == null || texte.isBlank()) throw new ProduitInvalideException(message);
        return texte.trim();
    }

    private static String nettoyer(String valeur) { return valeur == null ? null : valeur.trim(); }

    @FunctionalInterface
    private interface Operation<T> { T executer(Connection cx) throws SQLException; }
}
