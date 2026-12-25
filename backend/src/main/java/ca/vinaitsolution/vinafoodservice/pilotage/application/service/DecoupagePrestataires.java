package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PartBudgetUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PrestatairesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AffectationPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.RapportTropVaste;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AffectationPrestataire;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AffectationsPrestataires;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AxeConsolidation;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Tranche;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Découpage des périodes d'un rapport en tranches de prestataire (VF-98, ADR 0207). L'attribution n'a lieu que si le rapport se
 * consolide par prestataire ou si la personne n'a pas la part du site entier (ADR 0195, 0201) : un prestataire ne lit que les jours où
 * il dessert le site, une personne sans part ne lit rien. Sinon, chaque période est une seule tranche, sans lecture des affectations.
 * Les affectations des deux périodes sont lues une fois.
 */
public record DecoupagePrestataires(PrestatairesPilotage prestataires, PartBudgetUtilisateur parts) {

    public DecoupagePrestataires {
        Objects.requireNonNull(prestataires, "prestataires");
        Objects.requireNonNull(parts, "parts");
    }

    /** Tranches de A et de B, noms des prestataires attribués et présence d'une attribution. */
    public record Decoupage(List<Tranche> a, List<Tranche> b, Map<UUID, String> noms, boolean attribue) {

        public Decoupage {
            a = List.copyOf(a);
            b = List.copyOf(b);
            noms = Map.copyOf(noms);
        }

        /** Tranches lues avec attribution (facteur publié) ; 0 sans attribution. */
        public int tranches() {
            return attribue ? a.size() + b.size() : 0;
        }
    }

    /**
     * Tranches des périodes du rapport, lues une fois pour A et B quand l'axe est le prestataire ou que la part n'est pas le site entier.
     *
     * @throws RapportTropVaste si la lecture des affectations atteint sa borne ({@value ReferentielBorne#MAXIMUM}) : jamais tronquée
     */
    public Decoupage decouper(LocataireId locataire, ParametresRapport parametres, Set<UUID> sites) {
        PartBudget part = parts.partBudget();
        Optional<Periode> b = parametres.b();
        if (parametres.axe() != AxeConsolidation.PRESTATAIRE && part instanceof PartBudget.SiteEntier) {
            return new Decoupage(List.of(Tranche.entiere(parametres.a(), sites)),
                    b.map(periode -> List.of(Tranche.entiere(periode, sites))).orElse(List.of()), Map.of(), false);
        }
        List<AffectationPilotageVue> lues = sites.isEmpty() || part instanceof PartBudget.Aucune ? List.of()
                : prestataires.affectations(locataire, debut(parametres), fin(parametres));
        if (lues.size() >= ReferentielBorne.MAXIMUM) {
            throw new RapportTropVaste();
        }
        AffectationsPrestataires affectations = new AffectationsPrestataires(lues.stream().map(vue -> new AffectationPrestataire(
                vue.siteId(), vue.prestataireId(), vue.debut(), vue.fin())).toList());
        List<Tranche> a = affectations.tranches(parametres.a(), sites, part);
        List<Tranche> lesB = b.map(periode -> affectations.tranches(periode, sites, part)).orElse(List.of());
        Set<UUID> retenus = Stream.concat(a.stream(), lesB.stream()).flatMap(tranche -> tranche.prestataires().values().stream())
                .collect(Collectors.toSet());
        return new Decoupage(a, lesB, lues.stream().filter(vue -> retenus.contains(vue.prestataireId()))
                .collect(Collectors.toMap(AffectationPilotageVue::prestataireId, AffectationPilotageVue::nom,
                        (premier, second) -> premier)), true);
    }

    private static LocalDate debut(ParametresRapport parametres) {
        return Stream.concat(Stream.of(parametres.a()), parametres.b().stream()).map(Periode::debut).min(LocalDate::compareTo)
                .orElseThrow();
    }

    private static LocalDate fin(ParametresRapport parametres) {
        return Stream.concat(Stream.of(parametres.a()), parametres.b().stream()).map(Periode::fin).max(LocalDate::compareTo)
                .orElseThrow();
    }
}
