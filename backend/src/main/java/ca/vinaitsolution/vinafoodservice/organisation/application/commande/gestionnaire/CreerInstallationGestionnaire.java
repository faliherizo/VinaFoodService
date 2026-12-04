package ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.CreerInstallationCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.TypesStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.RegionRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CleInstallation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CodeStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Description;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.FuseauHoraire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Implantation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NomStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PeriodeActivite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.RegionId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeInstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UsageCatalogue;

import java.time.LocalDate;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Crée un site (VF-01a, CA-2) : type en vigueur du catalogue désigné, région du tenant, fuseau IANA (par défaut celui de la
 * plateforme), capacité positive ; toutes les erreurs sont rendues ensemble, par champ. L'unicité du code est garantie par la base.
 */
public class CreerInstallationGestionnaire {

    static final String TYPE_INCONNU = "organisation.installation.type-inconnu";

    private final Depots depots;
    private final Services services;
    private final TypesStructure types;

    /** Agrégats écrits ou consultés. */
    public record Depots(InstallationRepository installations, RegionRepository regions) {
    }

    /** Horloge, identifiants et fuseau par défaut de la plateforme, injectés. */
    public record Services(GenerateurIdentifiant generateur, Horloge horloge, FuseauHoraire fuseauParDefaut) {
    }

    public CreerInstallationGestionnaire(Depots depots, Services services, TypesStructure types) {
        this.depots = depots;
        this.services = services;
        this.types = types;
    }

    @ModificationConfiguration(domaine = "organisation.installation.creer")
    public InstallationId traiter(CreerInstallationCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CodeStructure> code = erreurs.champ(() -> new CodeStructure(commande.code()));
        Optional<NomStructure> nom = erreurs.champ(() -> new NomStructure(commande.nom()));
        Optional<Implantation> implantation = implantation(commande, erreurs);
        commande.type().filter(type -> !estEnVigueur(commande, type))
                .ifPresent(type -> erreurs.ajouter("typeId", TYPE_INCONNU));
        erreurs.verifier();
        Installation installation = new Installation(
                new CleInstallation(commande.locataire(), new InstallationId(services.generateur().nouveau())),
                new Description(code.orElseThrow(), nom.orElseThrow()), implantation.orElseThrow(),
                Revision.initiale(commande.auteur(), services.horloge().maintenant()));
        commande.type().ifPresent(installation::classer);
        depots.installations().ajouter(installation);
        return installation.id();
    }

    private Optional<Implantation> implantation(CreerInstallationCommande commande, ErreursValidation erreurs) {
        CreerInstallationCommande.Implantation recue = commande.implantation();
        Optional<FuseauHoraire> fuseau = erreurs.champ(() -> recue.fuseau().map(FuseauHoraire::new)
                .orElse(services.fuseauParDefaut()));
        Optional<Optional<Capacite>> capacite = erreurs.champ(() -> capacite(recue.capacite()));
        Optional<RegionId> region = recue.regionId().map(RegionId::new);
        region.filter(id -> !depots.regions().existe(commande.locataire(), id))
                .ifPresent(id -> erreurs.ajouter("regionId", RegionId.INCONNUE));
        LocalDate debut = commande.activeDu().orElseGet(services.horloge()::aujourdhui);
        return fuseau.flatMap(retenu -> capacite.map(retenue ->
                new Implantation(PeriodeActivite.ouverteLe(debut), retenu, region, retenue)));
    }

    private static Optional<Capacite> capacite(OptionalInt recue) {
        return recue.isPresent() ? Optional.of(new Capacite(recue.getAsInt())) : Optional.empty();
    }

    private boolean estEnVigueur(CreerInstallationCommande commande, TypeInstallationId type) {
        return types.types(commande.locataire(), UsageCatalogue.TYPES_SITE).stream()
                .anyMatch(connu -> connu.estEnVigueur() && connu.id().equals(type.valeur()));
    }
}
