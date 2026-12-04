package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.FournisseursIdentite;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PlafondLicences;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ProvisionnerUtilisateurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.service.DepotsProvisionnement;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.IdentiteExterne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.FournisseurNonConfigure;
import ca.vinaitsolution.vinafoodservice.identite.domaine.politique.PolitiqueLicences;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.IdentiteExterneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentifiantExterneScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentiteExterneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentiteUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomAffiche;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomUtilisateurScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.ReferenceExterne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Objects;

/**
 * Crée un compte à la demande du répertoire du client (ENF-08, ADR 0111) : son sujet est le nom d'utilisateur SCIM, il est rattaché
 * à l'identifiant externe chez le fournisseur <b>actif</b> du tenant (aucun rattachement par le courriel, ADR 0036). Un compte actif
 * prend une licence (MT-10 b) ; aucun rôle : ils viennent des groupes provisionnés.
 */
public class ProvisionnerUtilisateurGestionnaire {

    private final DepotsProvisionnement depots;
    private final IdentiteExterneRepository identites;
    private final FournisseursIdentite fournisseurs;
    private final Ressources ressources;

    /** Identifiants et plafond de licences, regroupés pour le câblage. */
    public record Ressources(GenerateurIdentifiant identifiants, PlafondLicences plafond) {

        public Ressources {
            Objects.requireNonNull(identifiants, "identifiants");
            Objects.requireNonNull(plafond, "plafond");
        }
    }

    public ProvisionnerUtilisateurGestionnaire(DepotsProvisionnement depots, IdentiteExterneRepository identites,
                                               FournisseursIdentite fournisseurs, Ressources ressources) {
        this.depots = depots;
        this.identites = identites;
        this.fournisseurs = fournisseurs;
        this.ressources = ressources;
    }

    @ModificationConfiguration(domaine = "identite.compte-provisionne.creer")
    public UtilisateurId traiter(ProvisionnerUtilisateurCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        NomUtilisateurScim nom = erreurs.champ(() -> new NomUtilisateurScim(commande.nomUtilisateur())).orElse(null);
        NomAffiche affiche = erreurs.champ(() -> new NomAffiche(commande.nomAffiche())).orElse(null);
        IdentifiantExterneScim externe = erreurs.champ(() -> new IdentifiantExterneScim(commande.identifiantExterne())).orElse(null);
        erreurs.verifier();
        String emetteur = fournisseurs.actifDuLocataire(commande.locataire()).orElseThrow(FournisseurNonConfigure::new).emetteur();
        UtilisateurId id = new UtilisateurId(ressources.identifiants().nouveau());
        Utilisateur utilisateur = inscrire(commande, id, new IdentiteUtilisateur(sujetOpaque(id), affiche));
        depots.comptes().ajouter(new CompteProvisionne(utilisateur.id(), commande.locataire(), nom, externe));
        identites.ajouter(new IdentiteExterne(new IdentiteExterneId(ressources.identifiants().nouveau()), commande.locataire(),
                utilisateur.id(), new ReferenceExterne(emetteur, externe.valeur())));
        return utilisateur.id();
    }

    /**
     * Le sujet du compte est son identifiant, opaque : le {@code userName} (souvent une adresse de courriel) est un renseignement
     * personnel, et le sujet finit au contexte des journaux. Le nom reste dans {@code compte_provisionne} seulement.
     */
    private static SujetUtilisateur sujetOpaque(UtilisateurId id) {
        return new SujetUtilisateur(id.valeur().toString());
    }

    private Utilisateur inscrire(ProvisionnerUtilisateurCommande commande, UtilisateurId id, IdentiteUtilisateur identite) {
        if (commande.actif()) {
            PolitiqueLicences.verifierPlace(ressources.plafond().plafond(commande.locataire()),
                    depots.utilisateurs().compterActifs(commande.locataire()));
        }
        Utilisateur utilisateur = Utilisateur.inscrire(id, commande.locataire(), identite);
        if (!commande.actif()) {
            utilisateur.desactiver();
        }
        depots.utilisateurs().ajouter(utilisateur);
        return utilisateur;
    }
}
