package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PlafondLicences;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.InscrireUtilisateurCommande;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.politique.PolitiqueLicences;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentiteUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomAffiche;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Optional;

/**
 * Inscrit un utilisateur actif, sans aucun rôle (MT-07) ; l'unicité du sujet est garantie par la base ; refusé au plafond de
 * licences de l'offre du tenant (MT-10 b, règle 5).
 */
public class InscrireUtilisateurGestionnaire {

    private final UtilisateurRepository utilisateurs;
    private final GenerateurIdentifiant generateur;
    private final PlafondLicences plafond;

    public InscrireUtilisateurGestionnaire(UtilisateurRepository utilisateurs, GenerateurIdentifiant generateur,
                                           PlafondLicences plafond) {
        this.utilisateurs = utilisateurs;
        this.generateur = generateur;
        this.plafond = plafond;
    }

    @ModificationConfiguration(domaine = "identite.utilisateur.inscrire")
    public UtilisateurId traiter(InscrireUtilisateurCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<SujetUtilisateur> sujet = erreurs.champ(() -> new SujetUtilisateur(commande.sujet()));
        Optional<NomAffiche> nom = erreurs.champ(() -> new NomAffiche(commande.nomAffiche()));
        erreurs.verifier();
        PolitiqueLicences.verifierPlace(plafond.plafond(commande.locataire()), utilisateurs.compterActifs(commande.locataire()));
        Utilisateur utilisateur = Utilisateur.inscrire(new UtilisateurId(generateur.nouveau()), commande.locataire(),
                new IdentiteUtilisateur(sujet.orElseThrow(), nom.orElseThrow()));
        utilisateurs.ajouter(utilisateur);
        return utilisateur.id();
    }
}
