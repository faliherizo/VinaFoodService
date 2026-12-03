package ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.CreerInstallationCommande;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.TypesInstallation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CodeStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Description;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NomStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PeriodeActivite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeInstallationId;

import java.util.Optional;

/** Crée une installation (MT-03, CA-1), éventuellement typée (MT-04, CA-7) ; l'unicité du code est garantie par la base. */
public class CreerInstallationGestionnaire {

    static final String TYPE_INCONNU = "organisation.installation.type-inconnu";

    private final InstallationRepository installations;
    private final GenerateurIdentifiant generateur;
    private final Horloge horloge;
    private final TypesInstallation types;

    public CreerInstallationGestionnaire(InstallationRepository installations, GenerateurIdentifiant generateur,
                                         Horloge horloge, TypesInstallation types) {
        this.installations = installations;
        this.generateur = generateur;
        this.horloge = horloge;
        this.types = types;
    }

    @ModificationConfiguration(domaine = "organisation.installation.creer")
    public InstallationId traiter(CreerInstallationCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CodeStructure> code = erreurs.champ(() -> new CodeStructure(commande.code()));
        Optional<NomStructure> nom = erreurs.champ(() -> new NomStructure(commande.nom()));
        commande.type().filter(type -> !estEnVigueur(commande, type))
                .ifPresent(type -> erreurs.ajouter("typeId", TYPE_INCONNU));
        erreurs.verifier();
        Installation installation = new Installation(new InstallationId(generateur.nouveau()), commande.locataire(),
                new Description(code.orElseThrow(), nom.orElseThrow()),
                PeriodeActivite.ouverteLe(commande.activeDu().orElseGet(horloge::aujourdhui)));
        commande.type().ifPresent(installation::classer);
        installations.ajouter(installation);
        return installation.id();
    }

    private boolean estEnVigueur(CreerInstallationCommande commande, TypeInstallationId type) {
        return types.types(commande.locataire()).stream()
                .anyMatch(connu -> connu.estEnVigueur() && connu.id().equals(type.valeur()));
    }
}
