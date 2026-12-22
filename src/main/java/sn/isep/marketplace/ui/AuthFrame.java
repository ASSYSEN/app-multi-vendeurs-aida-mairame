package sn.isep.marketplace.ui;

import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.service.UtilisateurService;
import sn.isep.marketplace.service.CategorieService;
import sn.isep.marketplace.service.OffreService;
import sn.isep.marketplace.service.BoutiqueServiceTemporaire;
import sn.isep.marketplace.service.ProduitService;
import sn.isep.marketplace.service.PanierService;
import sn.isep.marketplace.service.CommandeService;
import sn.isep.marketplace.service.AdresseLivraisonService;
import sn.isep.marketplace.service.PaiementService;
import sn.isep.marketplace.service.ExpeditionService;
import sn.isep.marketplace.service.ReleveService;
import sn.isep.marketplace.service.TableauDeBordService;
import sn.isep.marketplace.service.AdministrationService;
import sn.isep.marketplace.service.RechercheService;
import sn.isep.marketplace.service.UtilisateurSession;
import sn.isep.marketplace.modele.Role;
import javax.swing.*;
import java.awt.*;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import sn.isep.marketplace.service.exception.AccesDonneesException;
import sn.isep.marketplace.ui.client.ClientFrame;
import sn.isep.marketplace.ui.admin.AdminFrame;
import sn.isep.marketplace.ui.vendeur.VendeurFrame;

public class AuthFrame extends JFrame {
    private final UtilisateurService service;
    private final CategorieService categorieService;
    private final OffreService offreService;
    private final BoutiqueServiceTemporaire boutiqueService;
    private final ProduitService produitService;
    private final PanierService panierService;
    private final CommandeService commandeService;
    private final AdresseLivraisonService adresseLivraisonService;
    private final PaiementService paiementService;
    private final ExpeditionService expeditionService;
    private final ReleveService releveService;
    private final TableauDeBordService tableauDeBordService;
    private final AdministrationService administrationService;
    private final RechercheService rechercheService;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cartes = new JPanel(cardLayout);

    private JTextField emailConnexion;
    private JPasswordField motDePasseConnexion;
    private JLabel messageConnexion;

    private JTextField nomInscription;
    private JTextField emailInscription;
    private JPasswordField motDePasseInscription;
    private JPasswordField confirmationInscription;
    private JTextField telephoneInscription;
    private JLabel messageInscription;

    private JButton boutonConnexion;
    private JButton boutonInscription;

    public AuthFrame(UtilisateurService service, CategorieService categorieService,
                     OffreService offreService, BoutiqueServiceTemporaire boutiqueService,
                     ProduitService produitService, PanierService panierService,
                     CommandeService commandeService, AdresseLivraisonService adresseLivraisonService,
                     PaiementService paiementService, ExpeditionService expeditionService,
                     ReleveService releveService, TableauDeBordService tableauDeBordService,
                     AdministrationService administrationService, RechercheService rechercheService) {
        this.service = service;
        this.categorieService = categorieService;
        this.offreService = offreService;
        this.boutiqueService = boutiqueService;
        this.produitService = produitService;
        this.panierService = panierService;
        this.commandeService = commandeService;
        this.adresseLivraisonService = adresseLivraisonService;
        this.paiementService = paiementService;
        this.expeditionService = expeditionService;
        this.releveService = releveService;
        this.tableauDeBordService = tableauDeBordService;
        this.administrationService = administrationService;
        this.rechercheService = rechercheService;
        
        setTitle("LoumaBi — Connexion");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(420, 430);
        setLocationRelativeTo(null);

        cartes.add(creerEcranConnexion(), "connexion");
        cartes.add(creerEcranInscription(), "inscription");
        add(cartes);
        Theme.appliquer(cartes);

        afficherConnexion();
    }

    private JPanel creerEcranConnexion() {
        JPanel panneau = nouveauFormulaire("Connexion");

        emailConnexion = new JTextField(20);
        motDePasseConnexion = new JPasswordField(20);
        messageConnexion = creerLabelMessage();
        boutonConnexion = new JButton("Se connecter");

        ajouterChamp(panneau, "E-mail :", emailConnexion);
        ajouterChamp(panneau, "Mot de passe :", motDePasseConnexion);
        panneau.add(boutonConnexion);
        panneau.add(messageConnexion);

        JButton versInscription = new JButton("Créer un compte");
        versInscription.addActionListener(e -> afficherInscription());
        panneau.add(versInscription);

        boutonConnexion.addActionListener(e -> connecter());

        return panneau;
    }

    private JPanel creerEcranInscription() {
        JPanel panneau = nouveauFormulaire("Créer un compte");

        nomInscription = new JTextField(20);
        emailInscription = new JTextField(20);
        telephoneInscription = new JTextField(20);
        motDePasseInscription = new JPasswordField(20);
        confirmationInscription = new JPasswordField(20);
        messageInscription = creerLabelMessage();
        boutonInscription = new JButton("S’inscrire");

        ajouterChamp(panneau, "Nom :", nomInscription);
        ajouterChamp(panneau, "E-mail :", emailInscription);
        ajouterChamp(panneau, "Téléphone :", telephoneInscription);
        ajouterChamp(panneau, "Mot de passe :", motDePasseInscription);
        ajouterChamp(panneau, "Confirmer :", confirmationInscription);

        panneau.add(boutonInscription);
        panneau.add(messageInscription);

        JButton versConnexion = new JButton("J’ai déjà un compte");
        versConnexion.addActionListener(e -> afficherConnexion());
        panneau.add(versConnexion);

        boutonInscription.addActionListener(e -> inscrire());

        return panneau;
    }

    private JPanel nouveauFormulaire(String titre) {
        JPanel panneau = new JPanel();
        panneau.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));
        panneau.setLayout(new BoxLayout(panneau, BoxLayout.Y_AXIS));

        JLabel titreLabel = new JLabel(titre);
        titreLabel.setFont(titreLabel.getFont().deriveFont(Font.BOLD, 22f));
        titreLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        panneau.add(titreLabel);
        panneau.add(Box.createVerticalStrut(20));

        return panneau;
    }

    private void ajouterChamp(JPanel panneau, String titre, JComponent champ) {
        JLabel label = new JLabel(titre);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        champ.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        champ.setAlignmentX(Component.LEFT_ALIGNMENT);

        panneau.add(label);
        panneau.add(champ);
        panneau.add(Box.createVerticalStrut(8));
    }

    private JLabel creerLabelMessage() {
        JLabel label = new JLabel(" ");
        label.setForeground(new Color(180, 30, 30));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private void afficherConnexion() {
        cardLayout.show(cartes, "connexion");
        setTitle("LoumaBi — Connexion");
    }

    private void afficherInscription() {
        cardLayout.show(cartes, "inscription");
        setTitle("LoumaBi — Inscription");
    }

    private void connecter() {
        String email = emailConnexion.getText();
        char[] motDePasse = motDePasseConnexion.getPassword();

        messageConnexion.setText("Connexion en cours…");
        boutonConnexion.setEnabled(false);

        new SwingWorker<Utilisateur, Void>() {
            @Override
            protected Utilisateur doInBackground() throws Exception {
                try {
                    return service.seConnecter(email, motDePasse);
                } finally {
                    Arrays.fill(motDePasse, '\0');
                }
            }

            @Override
            protected void done() {
                boutonConnexion.setEnabled(true);
                motDePasseConnexion.setText("");

                try {
                    Utilisateur utilisateur = get();
                    UtilisateurSession.ouvrir(utilisateur);
                    if (utilisateur.getRole() == Role.CLIENT) {
                        ClientFrame fenetreClient = new ClientFrame(
                                service, categorieService, offreService, boutiqueService, produitService,
                                panierService, commandeService, adresseLivraisonService, paiementService,
                                expeditionService, releveService, tableauDeBordService, administrationService,
                                rechercheService);
                        fenetreClient.setVisible(true);
                        dispose();
                    } else if (utilisateur.getRole() == Role.ADMIN) {
                        AdminFrame fenetreAdmin = new AdminFrame(
                                service, categorieService, offreService, boutiqueService, produitService,
                                panierService, commandeService, adresseLivraisonService, paiementService,
                                expeditionService, releveService, tableauDeBordService, administrationService,
                                rechercheService);
                        fenetreAdmin.setVisible(true);
                        dispose();
                    } else if (utilisateur.getRole() == Role.VENDEUR) {
                        VendeurFrame fenetreVendeur = new VendeurFrame(
                                service, categorieService, offreService, boutiqueService, produitService,
                                panierService, commandeService, adresseLivraisonService, paiementService,
                                expeditionService, releveService, tableauDeBordService, administrationService,
                                rechercheService);
                        fenetreVendeur.setVisible(true);
                        dispose();
                    } else {
                        UtilisateurSession.fermer();
                        messageConnexion.setText(
                                "L'interface " + utilisateur.getRole() + " n'est pas encore disponible.");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    messageConnexion.setText("La connexion a été interrompue.");
                } catch (ExecutionException e) {
                    afficherErreur(messageConnexion, e.getCause());
                }
            }
        }.execute();
    }

    private void inscrire() {
        String nom = nomInscription.getText();
        String email = emailInscription.getText();
        String telephone = telephoneInscription.getText();
        char[] motDePasse = motDePasseInscription.getPassword();
        char[] confirmation = confirmationInscription.getPassword();

        if (!Arrays.equals(motDePasse, confirmation)) {
            messageInscription.setText("Les mots de passe ne correspondent pas.");
            Arrays.fill(motDePasse, '\0');
            Arrays.fill(confirmation, '\0');
            return;
        }

        messageInscription.setText("Inscription en cours…");
        boutonInscription.setEnabled(false);

        new SwingWorker<Utilisateur, Void>() {
            @Override
            protected Utilisateur doInBackground() throws Exception {
                try {
                    return service.inscrire(nom, email, motDePasse, telephone);
                } finally {
                    Arrays.fill(motDePasse, '\0');
                    Arrays.fill(confirmation, '\0');
                }
            }

            @Override
            protected void done() {
                boutonInscription.setEnabled(true);
                motDePasseInscription.setText("");
                confirmationInscription.setText("");

                try {
                    Utilisateur utilisateur = get();
                    messageInscription.setForeground(new Color(20, 120, 40));
                    messageInscription.setText(
                            "Compte créé pour " + utilisateur.getNom() + ". Vous pouvez vous connecter."
                    );
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    afficherErreur(messageInscription, e);
                } catch (ExecutionException e) {
                    afficherErreur(messageInscription, e.getCause());
                }
            }
        }.execute();
    }

    private void afficherErreur(JLabel label, Throwable erreur) {
        String message = erreur.getMessage();

        if (erreur instanceof AccesDonneesException) {
            message = "Impossible de communiquer avec la base de données.";
        } else if (message == null || message.isBlank()) {
            message = "Une erreur est survenue.";
        }

        label.setForeground(new Color(180, 30, 30));
        label.setText(message);
    }
}
