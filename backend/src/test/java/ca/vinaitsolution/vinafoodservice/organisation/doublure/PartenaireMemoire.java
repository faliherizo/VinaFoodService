package ca.vinaitsolution.vinafoodservice.organisation.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.PartenaireLecture;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.AffectationVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PartenaireVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.AffectationSite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.OrganisationPartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.AffectationRefusee;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.CodeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.AffectationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.PartenaireRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.AffectationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.EtatAffectation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NumeroExterne;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Doublure des partenaires et de leurs affectations : mêmes refus et même isolement par tenant que PostgreSQL. */
public final class PartenaireMemoire implements PartenaireRepository, AffectationRepository, PartenaireLecture {

    private final List<OrganisationPartenaire> partenaires = new ArrayList<>();
    private final List<AffectationSite> affectations = new ArrayList<>();

    @Override
    public void ajouter(OrganisationPartenaire partenaire) {
        if (partenaires.stream().anyMatch(existant -> existant.locataire().equals(partenaire.locataire())
                && existant.description().code().equals(partenaire.description().code()))) {
            throw new CodeDejaUtilise(CodeDejaUtilise.PARTENAIRE);
        }
        partenaires.add(partenaire);
    }

    @Override
    public Optional<OrganisationPartenaire> charger(LocataireId locataire, PartenaireId partenaire) {
        return partenaires.stream().filter(existant -> existant.locataire().equals(locataire) && existant.id().equals(partenaire))
                .findFirst();
    }

    @Override
    public void ajouter(AffectationSite affectation) {
        affectations.add(affectation);
    }

    @Override
    public void terminer(AffectationSite affectation) {
        int rang = affectations.indexOf(charger(affectation.locataire(), affectation.partenaire(), affectation.id())
                .filter(existante -> existante.periode().estOuverte()).orElseThrow(() -> new AffectationRefusee(AffectationRefusee.TERMINEE)));
        affectations.set(rang, affectation);
    }

    @Override
    public Optional<AffectationSite> charger(LocataireId locataire, PartenaireId partenaire, AffectationId affectation) {
        return affectations.stream().filter(existante -> existante.locataire().equals(locataire)
                && existante.partenaire().equals(partenaire) && existante.id().equals(affectation)).findFirst();
    }

    @Override
    public List<AffectationSite> duSite(LocataireId locataire, InstallationId installation) {
        return affectations.stream().filter(existante -> existante.locataire().equals(locataire)
                && existante.installation().equals(installation))
                .sorted(Comparator.comparing((AffectationSite affectation) -> affectation.periode().debut())
                        .thenComparing(affectation -> affectation.id().valeur())).toList();
    }

    @Override
    public List<AffectationSite> duPartenaireAuSite(LocataireId locataire, PartenaireId partenaire, InstallationId installation) {
        return affectations.stream().filter(existante -> existante.locataire().equals(locataire)
                && existante.partenaire().equals(partenaire) && existante.installation().equals(installation)).toList();
    }

    @Override
    public List<PartenaireVue> partenaires(LocataireId locataire) {
        return partenaires.stream().filter(partenaire -> partenaire.locataire().equals(locataire))
                .sorted(Comparator.comparing(partenaire -> partenaire.description().code().valeur()))
                .limit(ReferentielBorne.MAXIMUM).map(PartenaireMemoire::vue).toList();
    }

    @Override
    public Optional<PartenaireVue> partenaire(LocataireId locataire, PartenaireId partenaire) {
        return charger(locataire, partenaire).map(PartenaireMemoire::vue);
    }

    @Override
    public List<AffectationVue> affectations(LocataireId locataire, PartenaireId partenaire, LocalDate aujourdhui) {
        return affectations.stream().filter(affectation -> affectation.locataire().equals(locataire)
                        && affectation.partenaire().equals(partenaire))
                .sorted(Comparator.comparing((AffectationSite affectation) -> affectation.periode().debut()).reversed()
                        .thenComparing(affectation -> affectation.id().valeur()))
                .limit(ReferentielBorne.MAXIMUM)
                .map(affectation -> new AffectationVue(affectation.id().valeur(), affectation.installation().valeur(),
                        affectation.periode().debut(), affectation.periode().fin(), affectation.periode().etatLe(aujourdhui))).toList();
    }

    @Override
    public Set<UUID> sitesDesservis(LocataireId locataire, PartenaireId partenaire, LocalDate aujourdhui) {
        return affectations.stream().filter(affectation -> affectation.locataire().equals(locataire)
                        && affectation.partenaire().equals(partenaire)
                        && affectation.periode().etatLe(aujourdhui) == EtatAffectation.EN_COURS)
                .map(affectation -> affectation.installation().valeur()).limit(ReferentielBorne.MAXIMUM).collect(Collectors.toSet());
    }

    private static PartenaireVue vue(OrganisationPartenaire partenaire) {
        return new PartenaireVue(partenaire.id().valeur(), partenaire.description().code().valeur(),
                partenaire.description().nom().valeur(), partenaire.nature().name(), partenaire.numeroExterne().map(NumeroExterne::valeur));
    }
}
