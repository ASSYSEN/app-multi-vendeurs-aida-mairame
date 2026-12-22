package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.CritereRecherche;
import sn.isep.marketplace.modele.EtatOffre;
import sn.isep.marketplace.modele.FacettesRecherche;
import sn.isep.marketplace.modele.Offre;
import sn.isep.marketplace.modele.OffreRecherche;
import sn.isep.marketplace.modele.Produit;
import sn.isep.marketplace.modele.ResultatRecherche;
import sn.isep.marketplace.modele.TriRecherche;
import sn.isep.marketplace.modele.ValeurFacette;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** JDBC de la recherche catalogue ; les seules valeurs dynamiques passent par bind. */
public class RechercheDaoJdbc implements RechercheDao {
    private static final String FROM = " FROM offre o "
            + "JOIN produit p ON p.id_produit = o.id_produit "
            + "JOIN boutique b ON b.id_boutique = o.id_boutique ";
    private static final String BASE = "o.actif = TRUE AND b.statut = 'VALIDEE'";
    private static final Pattern MOT = Pattern.compile("[\\p{L}\\p{N}_]+");

    @Override
    public ResultatRecherche rechercher(Connection cx, CritereRecherche criteres) throws SQLException {
        Plan plan = construirePlan(criteres);
        long total = compter(cx, plan);
        List<OffreRecherche> offres = listerPage(cx, plan, criteres);
        chargerAttributs(cx, offres);
        FacettesRecherche facettes = chargerFacettes(cx, plan);
        return new ResultatRecherche(offres, total, criteres.page(), criteres.taille(), facettes);
    }

    private static Plan construirePlan(CritereRecherche criteres) {
        List<Object> valeurs = new ArrayList<>();
        StringBuilder prefixe = new StringBuilder();
        StringBuilder where = new StringBuilder(BASE);

        if (criteres.categorieId() != null) {
            prefixe.append("WITH RECURSIVE categories_recherche AS ("
                    + "SELECT id_categorie FROM categorie WHERE id_categorie = ? "
                    + "UNION ALL SELECT c.id_categorie FROM categorie c "
                    + "JOIN categories_recherche cr ON c.id_categorie_parent = cr.id_categorie) ");
            valeurs.add(criteres.categorieId());
            where.append(" AND p.id_categorie IN (SELECT id_categorie FROM categories_recherche)");
        }

        String texte = criteres.texte();
        String boolFullText = texte != null && texte.length() >= 3 ? expressionFullText(texte) : "";
        if (!boolFullText.isEmpty()) {
            where.append(" AND MATCH(p.nom, p.description) AGAINST (? IN BOOLEAN MODE)");
            valeurs.add(boolFullText);
        } else if (texte != null && !texte.isBlank()) {
            where.append(" AND LOWER(p.nom) LIKE LOWER(?)");
            valeurs.add("%" + texte + "%");
        }
        if (criteres.prixMinimum() != null) {
            where.append(" AND o.prix >= ?");
            valeurs.add(criteres.prixMinimum());
        }
        if (criteres.prixMaximum() != null) {
            where.append(" AND o.prix <= ?");
            valeurs.add(criteres.prixMaximum());
        }
        List<Long> boutiques = criteres.boutiques().isEmpty() && criteres.boutiqueId() != null
                ? List.of(criteres.boutiqueId()) : criteres.boutiques();
        if (!boutiques.isEmpty()) {
            where.append(" AND b.id_boutique IN (")
                    .append(String.join(",", java.util.Collections.nCopies(boutiques.size(), "?"))).append(")");
            valeurs.addAll(boutiques);
        }
        List<String> marques = criteres.marques().isEmpty() && criteres.marque() != null
                && !criteres.marque().isBlank() ? List.of(criteres.marque()) : criteres.marques();
        if (!marques.isEmpty()) {
            where.append(" AND p.marque IN (")
                    .append(String.join(",", java.util.Collections.nCopies(marques.size(), "?"))).append(")");
            valeurs.addAll(marques);
        }
        List<EtatOffre> etats = criteres.etats().isEmpty() && criteres.etat() != null
                ? List.of(criteres.etat()) : criteres.etats();
        if (!etats.isEmpty()) {
            where.append(" AND o.etat IN (")
                    .append(String.join(",", java.util.Collections.nCopies(etats.size(), "?"))).append(")");
            valeurs.addAll(etats.stream().map(Enum::name).toList());
        }
        if (criteres.uniquementDisponibles()) where.append(" AND o.stock_physique > o.stock_reserve");
        for (Map.Entry<String, List<String>> attribut : criteres.attributs().entrySet()) {
            if (attribut.getValue().isEmpty()) continue;
            where.append(" AND EXISTS (SELECT 1 FROM attribut_produit filtre_attr "
                    + "WHERE filtre_attr.id_produit = p.id_produit AND filtre_attr.nom = ? AND filtre_attr.valeur IN (");
            where.append(String.join(",", java.util.Collections.nCopies(attribut.getValue().size(), "?")));
            where.append("))");
            valeurs.add(attribut.getKey());
            valeurs.addAll(attribut.getValue());
        }
        return new Plan(prefixe.toString(), where.toString(), List.copyOf(valeurs), boolFullText);
    }

    private static long compter(Connection cx, Plan plan) throws SQLException {
        String req = plan.prefixe() + "SELECT COUNT(DISTINCT o.id_offre)" + FROM + "WHERE " + plan.where();
        try (PreparedStatement pstmt = cx.prepareStatement(req)) {
            binder(pstmt, plan.valeurs());
            try (ResultSet rs = pstmt.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private static List<OffreRecherche> listerPage(Connection cx, Plan plan,
                                                    CritereRecherche criteres) throws SQLException {
        StringBuilder req = new StringBuilder(plan.prefixe())
                .append("SELECT o.id_offre, o.prix, o.stock_physique, o.stock_reserve, o.seuil_alerte, "
                        + "o.etat, o.actif, o.version, o.date_creation, o.id_produit, o.id_boutique, "
                        + "p.nom AS nom_produit, p.description AS description_produit, p.marque, "
                        + "p.id_categorie, b.nom AS nom_boutique")
                .append(FROM).append("WHERE ").append(plan.where()).append(" ORDER BY ");
        List<Object> valeurs = new ArrayList<>(plan.valeurs());
        if (criteres.tri() == TriRecherche.PERTINENCE && !plan.boolFullText().isEmpty()) {
            req.append("MATCH(p.nom, p.description) AGAINST (? IN BOOLEAN MODE) DESC, ");
            valeurs.add(plan.boolFullText());
            req.append("o.date_creation DESC, o.id_offre DESC");
        } else if (criteres.tri() == TriRecherche.PRIX_CROISSANT) {
            req.append("o.prix ASC, o.id_offre DESC");
        } else if (criteres.tri() == TriRecherche.PRIX_DECROISSANT) {
            req.append("o.prix DESC, o.id_offre DESC");
        } else {
            req.append("o.date_creation DESC, o.id_offre DESC");
        }
        req.append(" LIMIT ? OFFSET ?");
        valeurs.add(criteres.taille());
        valeurs.add((long) criteres.page() * criteres.taille());

        List<OffreRecherche> offres = new ArrayList<>();
        try (PreparedStatement pstmt = cx.prepareStatement(req.toString())) {
            binder(pstmt, valeurs);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Timestamp date = rs.getTimestamp("date_creation");
                    Offre offre = new Offre(rs.getLong("id_offre"), rs.getBigDecimal("prix"),
                            rs.getInt("stock_physique"), rs.getInt("stock_reserve"),
                            rs.getInt("seuil_alerte"), EtatOffre.valueOf(rs.getString("etat")),
                            rs.getBoolean("actif"), rs.getLong("version"),
                            date == null ? null : date.toLocalDateTime(),
                            rs.getLong("id_produit"), rs.getLong("id_boutique"));
                    Produit produit = new Produit(rs.getLong("id_produit"), rs.getString("nom_produit"),
                            rs.getString("description_produit"), rs.getString("marque"), rs.getLong("id_categorie"));
                    offres.add(new OffreRecherche(offre, produit, rs.getLong("id_boutique"), rs.getString("nom_boutique")));
                }
            }
        }
        return offres;
    }

    private static void chargerAttributs(Connection cx, List<OffreRecherche> offres) throws SQLException {
        Set<Long> idsProduit = new LinkedHashSet<>();
        Map<Long, List<Produit>> produits = new LinkedHashMap<>();
        for (OffreRecherche resultat : offres) {
            idsProduit.add(resultat.produit().getId());
            produits.computeIfAbsent(resultat.produit().getId(), ignored -> new ArrayList<>())
                    .add(resultat.produit());
        }
        if (idsProduit.isEmpty()) return;
        String placeholders = String.join(",", java.util.Collections.nCopies(idsProduit.size(), "?"));
        String req = "SELECT id_produit, nom, valeur FROM attribut_produit WHERE id_produit IN ("
                + placeholders + ") ORDER BY id_produit, id_attribut";
        try (PreparedStatement pstmt = cx.prepareStatement(req)) {
            binder(pstmt, new ArrayList<>(idsProduit));
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    List<Produit> correspondants = produits.get(rs.getLong("id_produit"));
                    if (correspondants != null) {
                        for (Produit produit : correspondants) {
                            produit.ajouterAttribut(rs.getString("nom"), rs.getString("valeur"));
                        }
                    }
                }
            }
        }
    }

    private static FacettesRecherche chargerFacettes(Connection cx, Plan plan) throws SQLException {
        List<ValeurFacette> categories = lireFacette(cx, plan,
                "c.id_categorie", "c.nom", "JOIN categorie c ON c.id_categorie = p.id_categorie",
                "c.id_categorie, c.nom", true);
        List<ValeurFacette> marques = lireFacette(cx, plan,
                "p.marque", "p.marque", "", "p.marque", false,
                "p.marque IS NOT NULL AND p.marque <> ''");
        List<ValeurFacette> etats = lireFacette(cx, plan,
                "o.etat", "o.etat", "", "o.etat", false);
        List<ValeurFacette> boutiques = lireFacette(cx, plan,
                "b.id_boutique", "b.nom", "", "b.id_boutique, b.nom", true);
        Map<String, List<ValeurFacette>> attributs = lireFacettesAttributs(cx, plan);
        return new FacettesRecherche(categories, marques, etats, boutiques, attributs);
    }

    private static List<ValeurFacette> lireFacette(Connection cx, Plan plan,
            String cle, String libelle, String jointure, String groupBy, boolean cleNumerique,
            String... conditionSupplementaire) throws SQLException {
        String supplement = conditionSupplementaire.length == 0 ? "" : " AND " + conditionSupplementaire[0];
        String req = plan.prefixe() + "SELECT " + cle + " AS cle, " + libelle + " AS libelle, "
                + "COUNT(DISTINCT o.id_offre) AS nombre" + FROM + jointure
                + " WHERE " + plan.where() + supplement + " GROUP BY " + groupBy
                + " ORDER BY nombre DESC, libelle ASC LIMIT 10";
        List<ValeurFacette> valeurs = new ArrayList<>();
        try (PreparedStatement pstmt = cx.prepareStatement(req)) {
            binder(pstmt, plan.valeurs());
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    String id = cleNumerique ? String.valueOf(rs.getLong("cle")) : rs.getString("cle");
                    valeurs.add(new ValeurFacette(id, rs.getString("libelle"), rs.getLong("nombre")));
                }
            }
        }
        return valeurs;
    }

    private static Map<String, List<ValeurFacette>> lireFacettesAttributs(Connection cx, Plan plan)
            throws SQLException {
        String req = plan.prefixe() + "SELECT nom, valeur, nombre FROM ("
                + "SELECT af.nom, af.valeur, COUNT(DISTINCT o.id_offre) AS nombre, "
                + "ROW_NUMBER() OVER (PARTITION BY af.nom ORDER BY COUNT(DISTINCT o.id_offre) DESC, af.valeur) AS rang"
                + FROM + "JOIN attribut_produit af ON af.id_produit = p.id_produit "
                + "WHERE " + plan.where() + " GROUP BY af.nom, af.valeur"
                + ") comptages WHERE rang <= 10 ORDER BY nom, nombre DESC, valeur";
        Map<String, List<ValeurFacette>> facettes = new LinkedHashMap<>();
        try (PreparedStatement pstmt = cx.prepareStatement(req)) {
            binder(pstmt, plan.valeurs());
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    String nom = rs.getString("nom");
                    facettes.computeIfAbsent(nom, ignored -> new ArrayList<>())
                            .add(new ValeurFacette(rs.getString("valeur"), rs.getString("valeur"),
                                    rs.getLong("nombre")));
                }
            }
        }
        return facettes;
    }

    private static String expressionFullText(String texte) {
        Matcher matcher = MOT.matcher(texte);
        List<String> mots = new ArrayList<>();
        while (matcher.find()) mots.add(matcher.group() + "*");
        return String.join(" ", mots);
    }

    private static void binder(PreparedStatement pstmt, List<Object> valeurs) throws SQLException {
        for (int i = 0; i < valeurs.size(); i++) pstmt.setObject(i + 1, valeurs.get(i));
    }

    private record Plan(String prefixe, String where, List<Object> valeurs, String boolFullText) { }
}
