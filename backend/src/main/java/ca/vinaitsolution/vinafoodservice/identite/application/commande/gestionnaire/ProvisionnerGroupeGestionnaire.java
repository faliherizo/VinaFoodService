package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ProvisionnerGroupeCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.service.MembresProvisionnes;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.GroupeProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.GroupeProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.GroupeProvisionneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentifiantExterneScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Optional;
import java.util.Set;

/**
 * Crée un groupe à la demande du répertoire (ENF-09, ADR 0111) avec ses membres, comptes provisionnés du tenant ; sans rôle tant que
 * l'administration n'en lie pas : aucune attribution ne change à la création.
 */
public class ProvisionnerGroupeGestionnaire {

    private final GroupeProvisionneRepository groupes;
    private final MembresProvisionnes membres;
    private final GenerateurIdentifiant identifiants;

    public ProvisionnerGroupeGestionnaire(GroupeProvisionneRepository groupes, MembresProvisionnes membres,
                                          GenerateurIdentifiant identifiants) {
        this.groupes = groupes;
        this.membres = membres;
        this.identifiants = identifiants;
    }

    @ModificationConfiguration(domaine = "identite.groupe-provisionne.creer")
    public GroupeProvisionneId traiter(ProvisionnerGroupeCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<NomGroupe> nom = erreurs.champ(() -> new NomGroupe(commande.nom()));
        Optional<IdentifiantExterneScim> externe = Optional.ofNullable(commande.identifiantExterne())
                .flatMap(valeur -> erreurs.champ(() -> new IdentifiantExterneScim(valeur)));
        erreurs.verifier();
        Set<UtilisateurId> verifies = membres.verifier(commande.locataire(), commande.membres());
        GroupeProvisionne groupe = GroupeProvisionne.creer(new GroupeProvisionneId(identifiants.nouveau()), commande.locataire(),
                new GroupeProvisionne.Description(nom.orElseThrow(), externe), verifies);
        groupes.ajouter(groupe);
        return groupe.id();
    }
}
