package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ValorisationInventairePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ValeurPeriode;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Faits du rapport de la valeur d'inventaire (VF-51, EF-31) : valeur théorique de chaque site à la fin du jour de référence de chaque
 * période — son dernier jour, ramené à aujourd'hui pour la période en cours —, somme des valeurs figées au coût moyen pondéré
 * (ADR 0124). La comparaison de deux périodes en donne la variation. Un site sans mouvement n'a pas de ligne. La valeur est un stock
 * au jour de référence : seule la tranche qui contient ce jour la lit (VF-98).
 */
public record CalculValeurInventaire(ValorisationInventairePilotage valorisation, BornesJournee journees) implements CalculFaits {

    public CalculValeurInventaire {
        Objects.requireNonNull(valorisation, "valorisation");
        Objects.requireNonNull(journees, "journees");
    }

    @Override
    public CalculRapport.Faits lire(LocataireId locataire, LectureTranche lecture) {
        if (lecture.sites().isEmpty() || !lecture.contientLaReference()) {
            return new CalculRapport.Faits(List.of(), 0);
        }
        return new CalculRapport.Faits(valorisation.valeurs(locataire, lecture.sites(), journees.finDu(lecture.reference())).entrySet()
                .stream().map(valeur -> fait(valeur.getKey(), valeur.getValue(), lecture.enB())).toList(), 0);
    }

    private static FaitRapport fait(UUID site, BigDecimal valeur, boolean enB) {
        return new FaitRapport(new FaitRapport.Origine(site, Optional.empty(), site), "", ValeurPeriode.montant(valeur).contribution(enB));
    }
}
