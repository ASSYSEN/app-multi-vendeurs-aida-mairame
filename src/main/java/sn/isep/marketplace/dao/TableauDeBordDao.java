package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.TableauDeBordAdmin;
import sn.isep.marketplace.modele.TableauDeBordVendeur;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Optional;

public interface TableauDeBordDao {
    Optional<TableauDeBordVendeur> chargerVendeur(Connection cx, Long idVendeur,
                                                  LocalDateTime debutMois,
                                                  LocalDateTime debutMoisSuivant) throws SQLException;

    TableauDeBordAdmin chargerAdmin(Connection cx, LocalDateTime debutMois,
                                    LocalDateTime debutMoisSuivant) throws SQLException;
}
