package sn.isep.marketplace.dao;

import java.sql.SQLException;
import  java.sql.Connection;
import java.util.Optional;
import java.util.List;
import sn.isep.marketplace.modele.Categorie;

public interface CategorieDao {
    Categorie enregistrer(Connection cx ,Categorie c) throws SQLException;
    void modifier(Connection cx, Categorie c) throws SQLException;
    void supprimer(Connection cx, Long id) throws SQLException;
    Optional<Categorie> trouverParId(Connection cx , Long id) throws SQLException;
    List<Categorie> listerRacines(Connection cx) throws SQLException;
    List<Categorie> listerEnfants(Connection cx, Long parentId) throws SQLException;
    List<Categorie> listerToutes(Connection cx) throws SQLException;
    boolean existeParNom(Connection cx, String nom) throws SQLException;
    boolean existeAutreParNom(Connection cx, String nom, Long idCategorie) throws SQLException;
    int compterEnfants(Connection cx, Long id) throws SQLException;

}
