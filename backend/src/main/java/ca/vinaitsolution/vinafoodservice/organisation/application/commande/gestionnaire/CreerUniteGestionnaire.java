package ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.CreerUniteCommande;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Unite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.InstallationIntrouvable;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.UniteRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CodeStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Description;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NomStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PermissionOrganisation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UniteId;

import java.util.Optional;

/** Ouvre une unité dans une installation ouverte du tenant (MT-03, CA-3, CA-4). */
public class CreerUniteGestionnaire {

    private final InstallationRepository installations;
    private final UniteRepository unites;
    private final GenerateurIdentifiant generateur;
    private final PorteeUtilisateur portee;

    public CreerUniteGestionnaire(InstallationRepository installations, UniteRepository unites,
                                  GenerateurIdentifiant generateur, PorteeUtilisateur portee) {
        this.installations = installations;
        this.unites = unites;
        this.generateur = generateur;
        this.portee = portee;
    }

    @ModificationConfiguration(domaine = "organisation.unite.creer")
    public UniteId traiter(CreerUniteCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CodeStructure> code = erreurs.champ(() -> new CodeStructure(commande.code()));
        Optional<NomStructure> nom = erreurs.champ(() -> new NomStructure(commande.nom()));
        erreurs.verifier();
        Installation installation = installations.charger(commande.locataire(), commande.installation())
                .filter(trouvee -> portee.autorise(PermissionOrganisation.ADMINISTRER.code(), trouvee.id().valeur().toString()))
                .orElseThrow(InstallationIntrouvable::new);
        Unite unite = installation.ouvrirUnite(new UniteId(generateur.nouveau()),
                new Description(code.orElseThrow(), nom.orElseThrow()));
        unites.ajouter(unite);
        return unite.id();
    }
}
