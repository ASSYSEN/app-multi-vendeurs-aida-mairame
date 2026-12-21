package sn.isep.marketplace.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Optional;

public interface ReleveDao {
    Optional<ReleveDonnees> charger(Connection cx, Long idVendeur,
                                    LocalDateTime debutInclus, LocalDateTime finExclusive) throws SQLException;
}
