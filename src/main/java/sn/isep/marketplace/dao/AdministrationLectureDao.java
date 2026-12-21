package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.BoutiqueAdminResume;
import sn.isep.marketplace.modele.CommandeAdminResume;
import sn.isep.marketplace.modele.PaiementAdminResume;
import sn.isep.marketplace.modele.StatutBoutique;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public interface AdministrationLectureDao {
    List<CommandeAdminResume> listerCommandes(Connection cx, int limite) throws SQLException;
    List<PaiementAdminResume> listerPaiements(Connection cx, int limite) throws SQLException;
    List<BoutiqueAdminResume> listerBoutiques(Connection cx, StatutBoutique statut) throws SQLException;
}
