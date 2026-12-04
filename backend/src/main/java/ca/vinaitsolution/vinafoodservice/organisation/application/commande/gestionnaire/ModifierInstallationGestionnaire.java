package ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.ModifierInstallationCommande;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.InstallationIntrouvable;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.RegionRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.FuseauHoraire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NomStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PermissionOrganisation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.RegionId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.ReglageSite;

import java.util.Optional;
import java.util.OptionalInt;

/**
 * Modifie le nom, le fuseau, la région et la capacité d'un site (VF-01d, EF-61) sur la version lue seulement (ADR 0040) ;
 * un site inconnu ou hors portée rend 404, puis toutes les erreurs de saisie sont rendues ensemble, par champ, avant tout
 * conflit de version. Rend la nouvelle version.
 */
public class ModifierInstallationGestionnaire {

    private final InstallationRepository installations;
    private final RegionRepository regions;
    private final Horloge horloge;
    private final PorteeUtilisateur portee;

    public ModifierInstallationGestionnaire(InstallationRepository installations, RegionRepository regions, Horloge horloge,
                                            PorteeUtilisateur portee) {
        this.installations = installations;
        this.regions = regions;
        this.horloge = horloge;
        this.portee = portee;
    }

    @ModificationConfiguration(domaine = "organisation.installation.modifier", objet = "installation")
    public VersionAgregat traiter(ModifierInstallationCommande commande) {
        Installation installation = installations.charger(commande.locataire(), commande.installation())
                .filter(trouvee -> portee.autorise(PermissionOrganisation.ADMINISTRER.code(), trouvee.id().valeur().toString()))
                .orElseThrow(InstallationIntrouvable::new);
        ReglageSite reglage = reglage(commande);
        installation.modifier(reglage, new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        installations.mettreAJour(installation, commande.versionLue());
        return installation.revision().version();
    }

    private ReglageSite reglage(ModifierInstallationCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        ModifierInstallationCommande.Reglage recu = commande.reglage();
        Optional<NomStructure> nom = erreurs.champ(() -> new NomStructure(commande.nom()));
        Optional<FuseauHoraire> fuseau = erreurs.champ(() -> new FuseauHoraire(recu.fuseau().orElse(null)));
        Optional<Optional<Capacite>> capacite = erreurs.champ(() -> capacite(recu.capacite()));
        Optional<RegionId> region = recu.regionId().map(RegionId::new);
        region.filter(id -> !regions.existe(commande.locataire(), id))
                .ifPresent(id -> erreurs.ajouter("regionId", RegionId.INCONNUE));
        erreurs.verifier();
        return new ReglageSite(nom.orElseThrow(), fuseau.orElseThrow(), region, capacite.orElseThrow());
    }

    private static Optional<Capacite> capacite(OptionalInt recue) {
        return recue.isPresent() ? Optional.of(new Capacite(recue.getAsInt())) : Optional.empty();
    }
}
