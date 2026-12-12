package sn.isep.marketplace.dao;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Types;
import java.util.List;
import java.util.Optional;
import java.util.ArrayList;

import sn.isep.marketplace.modele.Categorie;

public class CategorieDaoJdbc implements CategorieDao {
    private Categorie construireCategorie(ResultSet rs) throws SQLException {
        long parent = rs.getLong("id_categorie_parent");
        Long parentId = rs.wasNull() ? null : parent;
        return new Categorie(
                rs.getLong("id_categorie"),
                rs.getString("nom"),
                rs.getString("description"),
                rs.getBigDecimal("taux_commission"),
                parentId);
    }
    @Override 
    public Categorie enregistrer(Connection cx, Categorie c) throws SQLException {
        String req = "INSERT INTO categorie (nom, description, taux_commission, id_categorie_parent) VALUES (?,?,?,?)";
        try (PreparedStatement pstmt = cx.prepareStatement(req, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, c.getNom());
            pstmt.setString(2, c.getDescription());
            pstmt.setBigDecimal(3, c.getTauxCommission());
            if (c.getParentId() == null) {
                pstmt.setNull(4, Types.BIGINT);
            } else {
                pstmt.setLong(4, c.getParentId());
            }
            int lignesInserees = pstmt.executeUpdate();
            if (lignesInserees != 1) {
                throw new SQLException("l'ajout de la categorie a échoué");

            }
            try (ResultSet cles = pstmt.getGeneratedKeys()) {
                if (cles.next()) {
                    c.setId(cles.getLong(1));
                    return c;
                }

                throw new SQLException("La base n'a pas renvoyé l'identifiant généré.");
            }
        }
    }
    @Override 
    public void modifier(Connection cx, Categorie c) throws SQLException{
        String req = "UPDATE categorie SET nom = ?, description = ?, taux_commission = ?, id_categorie_parent = ? WHERE id_categorie = ?";
        try(PreparedStatement pstmt = cx.prepareStatement(req)){
            pstmt.setString(1, c.getNom());
            pstmt.setString(2, c.getDescription());
            pstmt.setBigDecimal(3, c.getTauxCommission());
            if (c.getParentId() == null) {
                pstmt.setNull(4, Types.BIGINT);
            } else {
                pstmt.setLong(4, c.getParentId());
            }
            pstmt.setLong(5, c.getId());
            int lignesAffectees = pstmt.executeUpdate();
            if (lignesAffectees == 0 && trouverParId(cx, c.getId()).isEmpty()) {
                throw new SQLException("Aucune catégorie trouvée avec cet identifiant.");
            }
        }
    }
    @Override 
    public void supprimer(Connection cx, Long id) throws SQLException{
        String req = "DELETE FROM categorie WHERE id_categorie = ?";
        try(PreparedStatement pstmt = cx.prepareStatement(req)){
            pstmt.setLong(1, id);
            int lignesAffectees = pstmt.executeUpdate();
            if (lignesAffectees != 1) {
                throw new SQLException("la suppression de la categorie a échoué");

            }
        }
    }
    @Override 
    public Optional<Categorie> trouverParId(Connection cx , Long id) throws SQLException{
        String req = "SELECT id_categorie, nom, description, taux_commission, id_categorie_parent FROM categorie WHERE id_categorie = ?";
        try(PreparedStatement pstmt = cx.prepareStatement(req)){
            pstmt.setLong(1,id);
            try (ResultSet rs = pstmt.executeQuery()){
                if(rs.next()){
                    return Optional.of(construireCategorie(rs)) ;
                }
                return Optional.empty();
            }
        }
    }
   @Override 
   public List<Categorie> listerRacines(Connection cx) throws SQLException{
        List<Categorie> categoriesRacines = new  ArrayList<>();
        String req = "SELECT id_categorie, nom, description, taux_commission, id_categorie_parent FROM categorie WHERE id_categorie_parent IS NULL ORDER BY nom";
        try(Statement stmt = cx.createStatement();
            ResultSet rs = stmt.executeQuery(req)){
                while(rs.next()){
                    categoriesRacines.add(construireCategorie(rs));
                }
                return categoriesRacines;
            }
   }
   @Override 
   public List<Categorie> listerEnfants(Connection cx, Long parentId) throws SQLException{
        List<Categorie> categoriesEnfants = new  ArrayList<>();
        String req = "SELECT id_categorie, nom, description, taux_commission, id_categorie_parent FROM categorie WHERE id_categorie_parent = ? ORDER BY nom";
        try(PreparedStatement pstmt = cx.prepareStatement(req)){
            pstmt.setLong(1, parentId);
            try(ResultSet rs = pstmt.executeQuery()){
                while(rs.next()){
                    categoriesEnfants.add(construireCategorie(rs));
                }
                return  categoriesEnfants;
            }
        }
   }
   @Override 
   public List<Categorie> listerToutes(Connection cx) throws SQLException{
        List<Categorie> categories = new  ArrayList<>();
        String req = "SELECT id_categorie, nom, description, taux_commission, id_categorie_parent FROM categorie ORDER BY nom";
        try(Statement stmt = cx.createStatement();
            ResultSet rs = stmt.executeQuery(req)){
                while(rs.next()){
                    categories.add(construireCategorie(rs));
                }
                return categories;
            }
   }
   @Override 
   public boolean existeParNom(Connection cx, String nom) throws SQLException{
        String req = "SELECT 1 FROM categorie WHERE nom = ? LIMIT 1";
        try(PreparedStatement pstmt = cx.prepareStatement(req)){
            pstmt.setString(1,nom);
            try (ResultSet rs = pstmt.executeQuery()){
                return rs.next();
            }
        }
   }
   @Override
   public boolean existeAutreParNom(Connection cx, String nom, Long idCategorie) throws SQLException {
        String req = "SELECT 1 FROM categorie WHERE nom = ? AND id_categorie <> ? LIMIT 1";
        try (PreparedStatement pstmt = cx.prepareStatement(req)) {
            pstmt.setString(1, nom);
            pstmt.setLong(2, idCategorie);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        }
   }
   @Override 
   public int compterEnfants(Connection cx, Long id) throws SQLException{
    String req = "SELECT count(*) FROM categorie WHERE id_categorie_parent = ?";
    try(PreparedStatement pstmt = cx.prepareStatement(req)){
            pstmt.setLong(1,id);
            try (ResultSet rs = pstmt.executeQuery()){
               return rs.next() ? rs.getInt(1) : 0;
            }
        }
   }
}
