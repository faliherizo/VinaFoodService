package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PlafondLicences;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ModifierUtilisateurProvisionneCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.service.DepotsProvisionnement;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.CompteProvisionneIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.politique.PolitiqueLicences;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomAffiche;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomUtilisateurScim;

import java.util.Optional;

/**
 * Modifie un compte provisionné (ENF-08) : nom d'utilisateur SCIM, nom affiché, état. Désactivé, il n'a plus aucune permission dès la
 * requête suivante ; réactivé, il reprend une licence (MT-10 b). Un état inchangé n'est pas une erreur : SCIM rejoue ses envois.
 */
public class ModifierUtilisateurProvisionneGestionnaire {

    private final DepotsProvisionnement depots;
    private final PlafondLicences plafond;

    public ModifierUtilisateurProvisionneGestionnaire(DepotsProvisionnement depots, PlafondLicences plafond) {
        this.depots = depots;
        this.plafond = plafond;
    }

    @ModificationConfiguration(domaine = "identite.compte-provisionne.modifier", objet = "utilisateur")
    public void traiter(ModifierUtilisateurProvisionneCommande commande) {
        CompteProvisionne compte = depots.comptes().charger(commande.locataire(), commande.utilisateur())
                .orElseThrow(CompteProvisionneIntrouvable::new);
        Utilisateur utilisateur = depots.utilisateurs().charger(commande.locataire(), commande.utilisateur())
                .orElseThrow(CompteProvisionneIntrouvable::new);
        ModifierUtilisateurProvisionneCommande.Changements changements = commande.changements();
        ErreursValidation erreurs = new ErreursValidation();
        Optional<NomUtilisateurScim> nom = Optional.ofNullable(changements.nomUtilisateur())
                .flatMap(valeur -> erreurs.champ(() -> new NomUtilisateurScim(valeur)));
        Optional<NomAffiche> affiche = Optional.ofNullable(changements.nomAffiche())
                .flatMap(valeur -> erreurs.champ(() -> new NomAffiche(valeur)));
        erreurs.verifier();
        affiche.ifPresent(utilisateur::renommer);
        changerEtat(utilisateur, changements.actif());
        depots.utilisateurs().mettreAJour(utilisateur);
        nom.filter(nouveau -> !nouveau.equals(compte.nomUtilisateur()))
                .ifPresent(nouveau -> depots.comptes().mettreAJour(compte.renomme(nouveau)));
    }

    private void changerEtat(Utilisateur utilisateur, Boolean actif) {
        if (actif == null || actif == utilisateur.estActif()) {
            return;
        }
        if (actif) {
            utilisateur.reactiver();
            PolitiqueLicences.verifierPlace(plafond.plafond(utilisateur.locataire()),
                    depots.utilisateurs().compterActifs(utilisateur.locataire()));
        } else {
            utilisateur.desactiver();
        }
    }
}
