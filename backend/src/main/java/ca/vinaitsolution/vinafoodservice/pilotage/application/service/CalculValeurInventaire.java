package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ValorisationInventairePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ValeurPeriode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Faits du rapport de la valeur d'inventaire (VF-51, EF-31) : valeur théorique de chaque site à la fin du jour de référence de chaque
 * période — son dernier jour, ramené à aujourd'hui pour la période en cours —, somme des valeurs figées au coût moyen pondéré
 * (ADR 0124). La comparaison de deux périodes en donne la variation. Un site sans mouvement n'a pas de ligne.
 */
public record CalculValeurInventaire(ValorisationInventairePilotage valorisation, BornesJournee journees) implements CalculFaits {

    public CalculValeurInventaire {
        Objects.requireNonNull(valorisation, "valorisation");
        Objects.requireNonNull(journees, "journees");
    }

    @Override
    public CalculRapport.Faits expliques(LocataireId locataire, ParametresRapport parametres, Set<UUID> sites, LocalDate aujourdhui) {
        CalculRapport.Jours jours = CalculRapport.Jours.de(parametres, aujourdhui);
        Stream<FaitRapport> a = faits(locataire, sites, jours.a(), false);
        Stream<FaitRapport> b = jours.b().map(jour -> faits(locataire, sites, jour, true)).orElseGet(Stream::empty);
        return new CalculRapport.Faits(Stream.concat(a, b).toList(), 0);
    }

    private Stream<FaitRapport> faits(LocataireId locataire, Set<UUID> sites, LocalDate jour, boolean enB) {
        if (sites.isEmpty()) {
            return Stream.empty();
        }
        return valorisation.valeurs(locataire, sites, journees.finDu(jour)).entrySet().stream()
                .map(valeur -> fait(valeur.getKey(), valeur.getValue(), enB));
    }

    private static FaitRapport fait(UUID site, BigDecimal valeur, boolean enB) {
        return new FaitRapport(new FaitRapport.Origine(site, Optional.empty(), site), "", ValeurPeriode.montant(valeur).contribution(enB));
    }
}
