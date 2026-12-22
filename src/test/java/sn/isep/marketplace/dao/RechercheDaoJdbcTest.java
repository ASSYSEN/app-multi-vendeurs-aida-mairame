package sn.isep.marketplace.dao;

import org.junit.jupiter.api.Test;
import sn.isep.marketplace.modele.CritereRecherche;
import sn.isep.marketplace.modele.EtatOffre;
import sn.isep.marketplace.modele.TriRecherche;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RechercheDaoJdbcTest {
    @Test void construitLesFiltresCommunementEtCompteLesFacettesSansDupliquerLesOffres() throws Exception {
        JdbcCapture capture = new JdbcCapture();
        CritereRecherche criteres = new CritereRecherche("ordinateur portable", 7L,
                new BigDecimal("1000"), new BigDecimal("900000"), 21L, "HP",
                Map.of("Couleur", List.of("Rouge", "Bleu"), "Taille", List.of("M", "L")),
                true, TriRecherche.PRIX_CROISSANT, 2, 20);

        var resultat = new RechercheDaoJdbc().rechercher(capture.connection(), criteres);

        assertEquals(42, resultat.total());
        assertEquals(2, resultat.offres().size());
        assertEquals(2, resultat.offres().get(0).produit().getAttributs().size());
        assertEquals(2, resultat.offres().get(1).produit().getAttributs().size());
        assertEquals(1, resultat.facettes().categories().size());
        assertEquals("7", resultat.facettes().categories().get(0).cle());
        assertEquals(10, resultat.facettes().categories().get(0).nombre());
        assertEquals(List.of("Rouge", "Bleu"), resultat.facettes().attributs().get("Couleur").stream()
                .map(f -> f.libelle()).toList());
        assertEquals(8, capture.requetes.size()); // comptage, page, un lot d'attributs et cinq requêtes de facettes

        String requetePage = capture.requetes.get(1).sql;
        assertTrue(requetePage.contains("WITH RECURSIVE categories_recherche"));
        assertTrue(requetePage.contains("MATCH(p.nom, p.description) AGAINST (? IN BOOLEAN MODE)"));
        assertTrue(requetePage.contains("o.prix >= ?"));
        assertTrue(requetePage.contains("o.prix <= ?"));
        assertTrue(requetePage.contains("p.marque IN (?)"));
        assertTrue(requetePage.contains("o.stock_physique > o.stock_reserve"));
        assertTrue(requetePage.contains("o.actif = TRUE"));
        assertTrue(requetePage.contains("b.statut = 'VALIDEE'"));
        assertEquals(2, occurrences(requetePage, "EXISTS (SELECT 1 FROM attribut_produit filtre_attr"));
        assertTrue(requetePage.contains("filtre_attr.valeur IN (?,?)"));
        assertTrue(requetePage.contains("ORDER BY o.prix ASC, o.id_offre DESC LIMIT ? OFFSET ?"));
        assertEquals(20, capture.requetes.get(1).parametres.get(capture.requetes.get(1).parametres.size() - 2));
        assertEquals(40L, capture.requetes.get(1).parametres.get(capture.requetes.get(1).parametres.size() - 1));

        assertTrue(capture.requetes.get(2).sql.contains("FROM attribut_produit WHERE id_produit IN (?)"));
        for (int i = 3; i < 8; i++) {
            assertTrue(capture.requetes.get(i).sql.contains("COUNT(DISTINCT o.id_offre)"));
            assertTrue(capture.requetes.get(i).sql.contains("o.actif = TRUE"));
            assertTrue(capture.requetes.get(i).sql.contains("b.statut = 'VALIDEE'"));
            assertTrue(capture.requetes.get(i).sql.contains("filtre_attr.valeur IN (?,?)"));
        }
        assertTrue(capture.requetes.get(7).sql.contains("ROW_NUMBER() OVER (PARTITION BY af.nom"));
        assertTrue(capture.requetes.get(7).sql.contains("rang <= 10"));
    }

    @Test void texteCourtUtiliseLikeEtTriPertinenceSansTexteTrieParNouveaute() throws Exception {
        JdbcCapture court = new JdbcCapture();
        new RechercheDaoJdbc().rechercher(court.connection(), criteres("hp", TriRecherche.PERTINENCE));
        assertTrue(court.requetes.get(1).sql.contains("LOWER(p.nom) LIKE LOWER(?)"));
        assertTrue(court.requetes.get(1).sql.contains("ORDER BY o.date_creation DESC"));
        assertFalse(court.requetes.get(1).sql.contains("MATCH("));

        JdbcCapture prixDesc = new JdbcCapture();
        new RechercheDaoJdbc().rechercher(prixDesc.connection(), criteres(null, TriRecherche.PRIX_DECROISSANT));
        assertTrue(prixDesc.requetes.get(1).sql.contains("ORDER BY o.prix DESC, o.id_offre DESC"));
    }

    @Test void filtresDisponibiliteEtExclusionsSontToujoursAppliques() throws Exception {
        JdbcCapture disponible = new JdbcCapture();
        new RechercheDaoJdbc().rechercher(disponible.connection(), criteres(null, TriRecherche.NOUVEAUTE));
        String sql = disponible.requetes.get(1).sql;
        assertTrue(sql.contains("o.actif = TRUE"));
        assertTrue(sql.contains("b.statut = 'VALIDEE'"));
        assertFalse(sql.contains("o.stock_physique > o.stock_reserve"));
        assertTrue(sql.contains("ORDER BY o.date_creation DESC, o.id_offre DESC"));

        JdbcCapture nonEpuise = new JdbcCapture();
        CritereRecherche filtreStock = new CritereRecherche(null, null, null, null, null, null,
                Map.of(), true, TriRecherche.NOUVEAUTE, 0, 12);
        new RechercheDaoJdbc().rechercher(nonEpuise.connection(), filtreStock);
        assertTrue(nonEpuise.requetes.get(1).sql.contains("o.stock_physique > o.stock_reserve"));
    }

    @Test void rechercheTexteEtOrdreDeTriRestentSurLaListeBlanche() throws Exception {
        JdbcCapture longue = new JdbcCapture();
        CritereRecherche texte = criteres("HP pavilion 15", TriRecherche.PERTINENCE);
        new RechercheDaoJdbc().rechercher(longue.connection(), texte);
        assertEquals("HP* pavilion* 15*", longue.requetes.get(1).parametres.get(0));
        assertTrue(longue.requetes.get(1).sql.contains("MATCH(p.nom, p.description) AGAINST (? IN BOOLEAN MODE)"));
        assertTrue(longue.requetes.get(1).sql.contains("ORDER BY MATCH(p.nom, p.description) AGAINST (? IN BOOLEAN MODE) DESC"));

        JdbcCapture asc = new JdbcCapture();
        new RechercheDaoJdbc().rechercher(asc.connection(), criteres(null, TriRecherche.PRIX_CROISSANT));
        assertTrue(asc.requetes.get(1).sql.contains("ORDER BY o.prix ASC"));
        JdbcCapture desc = new JdbcCapture();
        new RechercheDaoJdbc().rechercher(desc.connection(), criteres(null, TriRecherche.PRIX_DECROISSANT));
        assertTrue(desc.requetes.get(1).sql.contains("ORDER BY o.prix DESC"));
    }

    @Test void filtresEtFacettesGardentDesComptagesDistinctsEtLaPaginationEstBornee() throws Exception {
        JdbcCapture capture = new JdbcCapture();
        CritereRecherche criteres = new CritereRecherche(null, null, null, null, null, null,
                Map.of("Couleur", List.of("Rouge", "Bleu")), false,
                TriRecherche.NOUVEAUTE, 4, 50);
        new RechercheDaoJdbc().rechercher(capture.connection(), criteres);
        assertEquals(50, capture.requetes.get(1).parametres.get(capture.requetes.get(1).parametres.size() - 2));
        assertEquals(200L, capture.requetes.get(1).parametres.get(capture.requetes.get(1).parametres.size() - 1));
        assertTrue(capture.requetes.get(0).sql.contains("COUNT(DISTINCT o.id_offre)"));
        for (int i = 3; i < capture.requetes.size(); i++) {
            assertTrue(capture.requetes.get(i).sql.contains("COUNT(DISTINCT o.id_offre)"));
            assertTrue(capture.requetes.get(i).sql.contains("filtre_attr.valeur IN (?,?)"));
        }
    }

    @Test void valeursMultiplesDesFacettesSontRelieesParDesIn() throws Exception {
        JdbcCapture capture = new JdbcCapture();
        CritereRecherche criteres = new CritereRecherche(null, null, null, null, null, null,
                Map.of(), false, TriRecherche.NOUVEAUTE, 0, 12, null,
                List.of("HP", "Apple"), List.of(3L, 8L), List.of(EtatOffre.NEUF, EtatOffre.OCCASION));
        new RechercheDaoJdbc().rechercher(capture.connection(), criteres);
        String sql = capture.requetes.get(1).sql;
        assertTrue(sql.contains("p.marque IN (?,?)"));
        assertTrue(sql.contains("b.id_boutique IN (?,?)"));
        assertTrue(sql.contains("o.etat IN (?,?)"));
    }

    private static CritereRecherche criteres(String texte, TriRecherche tri) {
        return new CritereRecherche(texte, null, null, null, null, null, Map.of(), false, tri, 0, 12);
    }

    private static int occurrences(String texte, String recherche) {
        int total = 0;
        for (int position = 0; (position = texte.indexOf(recherche, position)) >= 0; position += recherche.length()) total++;
        return total;
    }

    private static final class JdbcCapture {
        private final List<Requete> requetes = new ArrayList<>();

        private Connection connection() {
            return (Connection) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{Connection.class},
                    (proxy, method, args) -> {
                        if (method.getName().equals("prepareStatement")) {
                            Requete requete = new Requete((String) args[0]);
                            requetes.add(requete);
                            return statement(requete);
                        }
                        return valeurParDefaut(method.getReturnType());
                    });
        }

        private PreparedStatement statement(Requete requete) {
            return (PreparedStatement) Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class[]{PreparedStatement.class}, (proxy, method, args) -> {
                        if (method.getName().startsWith("set") && args != null && args.length >= 2
                                && args[0] instanceof Integer index) {
                            while (requete.parametres.size() < index) requete.parametres.add(null);
                            requete.parametres.set(index - 1, args[1]);
                            return null;
                        }
                        if (method.getName().equals("executeQuery")) return resultSet(lignes(requete.sql));
                        return valeurParDefaut(method.getReturnType());
                    });
        }

        private List<Map<String, Object>> lignes(String sql) {
            if (sql.contains("SELECT COUNT(DISTINCT o.id_offre)")) return List.of(Map.of("1", 42L));
            if (sql.contains("ROW_NUMBER() OVER")) return List.of(
                    ligne("nom", "Couleur", "valeur", "Rouge", "nombre", 6L),
                    ligne("nom", "Couleur", "valeur", "Bleu", "nombre", 4L));
            if (sql.contains("FROM attribut_produit WHERE id_produit IN")) return List.of(
                    ligne("id_produit", 99L, "nom", "Couleur", "valeur", "Rouge"),
                    ligne("id_produit", 99L, "nom", "Taille", "valeur", "M"));
            if (sql.contains("p.nom AS nom_produit")) return List.of(offrePage(101L), offrePage(102L));
            if (sql.contains("c.id_categorie AS cle")) {
                return List.of(ligne("cle", 7L, "libelle", "Informatique", "nombre", 10L));
            }
            if (sql.contains("p.marque AS cle")) return List.of(ligne("cle", "HP", "libelle", "HP", "nombre", 9L));
            if (sql.contains("o.etat AS cle")) return List.of(ligne("cle", "NEUF", "libelle", "NEUF", "nombre", 8L));
            if (sql.contains("b.id_boutique AS cle")) {
                return List.of(ligne("cle", 21L, "libelle", "Boutique HP", "nombre", 5L));
            }
            return List.of();
        }

        private ResultSet resultSet(List<Map<String, Object>> lignes) {
            int[] index = {-1};
            boolean[] nullValue = {false};
            return (ResultSet) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{ResultSet.class},
                    (proxy, method, args) -> {
                        if (method.getName().equals("next")) return ++index[0] < lignes.size();
                        if (method.getName().equals("wasNull")) return nullValue[0];
                        if (method.getName().startsWith("get") && args != null && args.length == 1) {
                            String key = args[0] instanceof Integer ? String.valueOf(args[0]) : (String) args[0];
                            Object value = lignes.get(index[0]).get(key);
                            nullValue[0] = value == null;
                            if (method.getName().equals("getLong")) return value == null ? 0L : ((Number) value).longValue();
                            if (method.getName().equals("getInt")) return value == null ? 0 : ((Number) value).intValue();
                            if (method.getName().equals("getBoolean")) return value != null && (Boolean) value;
                            if (method.getName().equals("getTimestamp")) return value;
                            if (method.getName().equals("getString")) return value == null ? null : value.toString();
                            return value;
                        }
                        return valeurParDefaut(method.getReturnType());
                    });
        }

        private static Map<String, Object> ligne(Object... paires) {
            Map<String, Object> ligne = new LinkedHashMap<>();
            for (int i = 0; i < paires.length; i += 2) ligne.put((String) paires[i], paires[i + 1]);
            return ligne;
        }

        private static Map<String, Object> offrePage(long idOffre) {
            return ligne("id_offre", idOffre, "prix", new BigDecimal("10000.00"),
                    "stock_physique", 9, "stock_reserve", 1, "seuil_alerte", 2,
                    "etat", "NEUF", "actif", true, "version", 1L,
                    "date_creation", java.sql.Timestamp.valueOf("2026-12-21 10:00:00"),
                    "id_produit", 99L, "id_boutique", 21L, "nom_produit", "HP Pavilion",
                    "description_produit", "Ordinateur", "marque", "HP", "id_categorie", 7L,
                    "nom_boutique", "Boutique HP");
        }

        private static Object valeurParDefaut(Class<?> type) {
            if (type == boolean.class) return false;
            if (type == int.class) return 0;
            if (type == long.class) return 0L;
            return null;
        }
    }

    private static final class Requete {
        private final String sql;
        private final List<Object> parametres = new ArrayList<>();
        private Requete(String sql) { this.sql = sql; }
    }
}
