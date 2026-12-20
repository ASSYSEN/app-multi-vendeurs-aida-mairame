package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.LigneReleve;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public interface ReleveDao {
    List<LigneReleve> listerLignes(Connection cx, Long idVendeur,
                                   LocalDateTime debutInclus, LocalDateTime finExclusive)
            throws SQLException;
}
