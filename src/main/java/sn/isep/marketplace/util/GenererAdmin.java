package sn.isep.marketplace.util;

public class GenererAdmin {
    public static void main(String[] args) throws Exception {
        String motDePasse = "Admin@2026";   // à changer, et à noter dans le README
        String sel = HachageMotDePasse.genererSel();
        String hash = HachageMotDePasse.hacher(motDePasse.toCharArray(), sel);

        System.out.println("sel  = " + sel);
        System.out.println("hash = " + hash);
    }
}  