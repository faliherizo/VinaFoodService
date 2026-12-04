package ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.AffecterPartenaireCommande;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.AffectationSite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.OrganisationPartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.InstallationIntrouvable;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.PartenaireIntrouvable;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.AffectationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.PartenaireRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.AffectationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PeriodeAffectation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PermissionOrganisation;

import java.util.Optional;

/**
 * Affecte un prestataire à un site (VF-01b, CA-2, CA-3) : champs validés ensemble, puis partenaire et site chargés dans le tenant
 * (un site hors de la portée de l'administratrice répond 404), puis règles du domaine.
 */
public class AffecterPartenaireGestionnaire {

    static final String SITE_REQUIS = "organisation.affectation.site-requis";
    static final String DEBUT_REQUIS = "organisation.affectation.debut-requis";

    private final Depots depots;
    private final GenerateurIdentifiant generateur;
    private final PorteeUtilisateur portee;

    public AffecterPartenaireGestionnaire(Depots depots, GenerateurIdentifiant generateur, PorteeUtilisateur portee) {
        this.depots = depots;
        this.generateur = generateur;
        this.portee = portee;
    }

    @ModificationConfiguration(domaine = "organisation.affectation.creer")
    public AffectationId traiter(AffecterPartenaireCommande commande) {
        PeriodeAffectation periode = valider(commande);
        OrganisationPartenaire partenaire = depots.partenaires().charger(commande.locataire(), commande.partenaire())
                .orElseThrow(PartenaireIntrouvable::new);
        InstallationId installation = commande.installation().orElseThrow();
        Installation site = depots.installations().charger(commande.locataire(), installation)
                .filter(trouve -> portee.autorise(PermissionOrganisation.ADMINISTRER.code(), trouve.id().valeur().toString()))
                .orElseThrow(InstallationIntrouvable::new);
        AffectationSite affectation = partenaire.affecter(new AffectationId(generateur.nouveau()), site, periode,
                depots.affectations().duPartenaireAuSite(commande.locataire(), partenaire.id(), installation));
        depots.affectations().ajouter(affectation);
        return affectation.id();
    }

    private static PeriodeAffectation valider(AffecterPartenaireCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        if (commande.installation().isEmpty()) {
            erreurs.ajouter("installationId", SITE_REQUIS);
        }
        if (commande.periode().debut().isEmpty()) {
            erreurs.ajouter("debut", DEBUT_REQUIS);
        }
        Optional<PeriodeAffectation> periode = commande.periode().debut()
                .flatMap(debut -> erreurs.champ(() -> new PeriodeAffectation(debut, commande.periode().fin())));
        erreurs.verifier();
        return periode.orElseThrow();
    }

    /** Dépôts lus et écrits par l'affectation. */
    public record Depots(PartenaireRepository partenaires, InstallationRepository installations, AffectationRepository affectations) {
    }
}
