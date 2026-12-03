package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.FournisseursIdentite;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RattacherIdentiteCommande;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.IdentiteExterne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.FournisseurNonConfigure;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.UtilisateurIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.IdentiteExterneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentiteExterneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.ReferenceExterne;

/** Rattache une identité externe à un compte (MT-12, CA-8), toujours chez le fournisseur du tenant lui-même. */
public class RattacherIdentiteGestionnaire {

    private final UtilisateurRepository utilisateurs;
    private final IdentiteExterneRepository identites;
    private final FournisseursIdentite fournisseurs;
    private final GenerateurIdentifiant generateur;

    public RattacherIdentiteGestionnaire(UtilisateurRepository utilisateurs, IdentiteExterneRepository identites,
                                         FournisseursIdentite fournisseurs, GenerateurIdentifiant generateur) {
        this.utilisateurs = utilisateurs;
        this.identites = identites;
        this.fournisseurs = fournisseurs;
        this.generateur = generateur;
    }

    @ModificationConfiguration(domaine = "identite.externe.rattacher")
    public IdentiteExterneId traiter(RattacherIdentiteCommande commande) {
        Utilisateur utilisateur = utilisateurs.charger(commande.locataire(), commande.utilisateur())
                .orElseThrow(UtilisateurIntrouvable::new);
        String emetteur = fournisseurs.actifDuLocataire(commande.locataire()).orElseThrow(FournisseurNonConfigure::new).emetteur();
        IdentiteExterne identite = new IdentiteExterne(new IdentiteExterneId(generateur.nouveau()), commande.locataire(),
                utilisateur.id(), new ReferenceExterne(emetteur, commande.sujetExterne()));
        identites.ajouter(identite);
        return identite.id();
    }
}
