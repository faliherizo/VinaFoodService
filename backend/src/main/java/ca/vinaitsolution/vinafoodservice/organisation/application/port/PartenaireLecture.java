package ca.vinaitsolution.vinafoodservice.organisation.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.AffectationVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PartenaireVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Projections des organisations partenaires du tenant et de leurs affectations (référentiels bornés à 200). */
public interface PartenaireLecture {

    /** Triés par code. */
    @ReferentielBorne
    List<PartenaireVue> partenaires(LocataireId locataire);

    Optional<PartenaireVue> partenaire(LocataireId locataire, PartenaireId partenaire);

    /** Les plus récentes d'abord, chacune avec son état au jour {@code aujourdhui} ; vide pour un partenaire inconnu. */
    @ReferentielBorne
    List<AffectationVue> affectations(LocataireId locataire, PartenaireId partenaire, LocalDate aujourdhui);

    /** Sites où le partenaire a une affectation en cours le jour {@code aujourdhui} ; vide pour un partenaire inconnu. */
    @ReferentielBorne
    Set<UUID> sitesDesservis(LocataireId locataire, PartenaireId partenaire, LocalDate aujourdhui);
}
