package sn.isep.marketplace.service;

import sn.isep.marketplace.dao.RechercheDao;
import sn.isep.marketplace.modele.CritereRecherche;
import sn.isep.marketplace.modele.ResultatRecherche;
import sn.isep.marketplace.service.exception.AccesDonneesException;
import sn.isep.marketplace.service.exception.RechercheInvalideException;
import sn.isep.marketplace.util.ConnexionBd;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Validation et orchestration de la recherche du catalogue. */
public class RechercheService {
    private static final Pattern MOT = Pattern.compile("[\\p{L}\\p{N}_]+");
    private final RechercheDao dao;
    private final Supplier<Connection> ouvrirConnexion;

    public RechercheService(RechercheDao dao, ConnexionBd db) {
        this(dao, () -> ouvrir(db));
    }

    RechercheService(RechercheDao dao, Supplier<Connection> ouvrirConnexion) {
        this.dao = dao;
        this.ouvrirConnexion = ouvrirConnexion;
    }

    public ResultatRecherche rechercher(CritereRecherche criteres) {
        CritereRecherche normalises = validerEtNormaliser(criteres);
        try (Connection cx = ouvrirConnexion.get()) {
            cx.setAutoCommit(false);
            try {
                ResultatRecherche resultat = dao.rechercher(cx, normalises);
                cx.commit();
                return resultat;
            } catch (SQLException e) {
                rollback(cx, e);
                throw new AccesDonneesException("Impossible d'effectuer la recherche du catalogue.", e);
            } catch (RuntimeException e) {
                rollback(cx, e);
                throw e;
            }
        } catch (SQLException e) {
            throw new AccesDonneesException("Impossible d'effectuer la recherche du catalogue.", e);
        }
    }

    static CritereRecherche validerEtNormaliser(CritereRecherche criteres) {
        if (criteres == null) throw new RechercheInvalideException("Les critères de recherche sont obligatoires.");
        if (criteres.page() < 0) throw new RechercheInvalideException("Le numéro de page ne peut pas être négatif.");
        if (criteres.taille() < 0) throw new RechercheInvalideException("La taille de page ne peut pas être négative.");
        if (criteres.categorieId() != null && criteres.categorieId() <= 0) {
            throw new RechercheInvalideException("La catégorie sélectionnée est invalide.");
        }
        if (criteres.boutiqueId() != null && criteres.boutiqueId() <= 0) {
            throw new RechercheInvalideException("La boutique sélectionnée est invalide.");
        }
        if (criteres.prixMinimum() != null && criteres.prixMinimum().signum() < 0
                || criteres.prixMaximum() != null && criteres.prixMaximum().signum() < 0) {
            throw new RechercheInvalideException("Les prix ne peuvent pas être négatifs.");
        }
        if (criteres.prixMinimum() != null && criteres.prixMaximum() != null
                && criteres.prixMinimum().compareTo(criteres.prixMaximum()) > 0) {
            throw new RechercheInvalideException("Le prix minimum ne peut pas dépasser le prix maximum.");
        }

        String texte = nettoyerTexteRecherche(criteres.texte());
        String marque = normaliserOption(criteres.marque());
        if (marque != null && marque.length() > 120) {
            throw new RechercheInvalideException("La marque ne peut pas dépasser 120 caractères.");
        }
        Map<String, List<String>> attributs = normaliserAttributs(criteres.attributs());
        int taille = criteres.taille() == 0 ? CritereRecherche.TAILLE_PAR_DEFAUT
                : Math.min(criteres.taille(), CritereRecherche.TAILLE_MAXIMALE);
        return new CritereRecherche(texte, criteres.categorieId(), criteres.prixMinimum(),
                criteres.prixMaximum(), criteres.boutiqueId(), marque, attributs,
                criteres.uniquementDisponibles(), criteres.tri(), criteres.page(), taille,
                criteres.etat(), criteres.marques(), criteres.boutiques(), criteres.etats());
    }

    private static String nettoyerTexteRecherche(String texte) {
        if (texte == null || texte.isBlank()) return null;
        String sansOperateurs = texte.replaceAll("[+\\-<>()~*\\\"@]", " ").trim();
        Matcher matcher = MOT.matcher(sansOperateurs);
        List<String> mots = new ArrayList<>();
        while (matcher.find()) mots.add(matcher.group());
        String normalise = String.join(" ", mots);
        return normalise.isBlank() ? null : normalise;
    }

    private static Map<String, List<String>> normaliserAttributs(Map<String, List<String>> attributs) {
        if (attributs == null || attributs.isEmpty()) return Map.of();
        Map<String, List<String>> normalises = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> entree : attributs.entrySet()) {
            String nom = normaliserOption(entree.getKey());
            if (nom == null) throw new RechercheInvalideException("Le nom d'un attribut filtré est obligatoire.");
            if (nom.length() > 100) throw new RechercheInvalideException("Le nom d'attribut ne peut pas dépasser 100 caractères.");
            List<String> valeurs = entree.getValue() == null ? List.of() : entree.getValue().stream()
                    .map(RechercheService::normaliserOption).filter(java.util.Objects::nonNull).distinct().toList();
            if (valeurs.stream().anyMatch(valeur -> valeur.length() > 190)) {
                throw new RechercheInvalideException("Une valeur d'attribut ne peut pas dépasser 190 caractères.");
            }
            if (!valeurs.isEmpty()) normalises.put(nom, valeurs);
        }
        return normalises;
    }

    private static String normaliserOption(String valeur) {
        if (valeur == null) return null;
        String normalisee = valeur.trim();
        return normalisee.isEmpty() ? null : normalisee;
    }

    private static void rollback(Connection cx, Exception cause) {
        try { cx.rollback(); }
        catch (SQLException e) { cause.addSuppressed(e); }
    }

    private static Connection ouvrir(ConnexionBd db) {
        try { return db.ouvrir(); }
        catch (SQLException e) { throw new AccesDonneesException("Impossible d'ouvrir la connexion à la base.", e); }
    }
}
