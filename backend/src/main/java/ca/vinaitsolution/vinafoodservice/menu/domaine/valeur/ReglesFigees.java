package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Instantané des règles qui ont validé un cycle (VF-90 ; ADR 0205) : les règles actives et applicables au type de son site à
 * l'approbation, chacune à sa version d'alors, et l'instant où elles ont été figées. Les contrôles d'un cycle approuvé les relisent,
 * jamais les règles courantes. Une liste vide dit qu'aucune règle ne s'appliquait.
 */
public record ReglesFigees(Instant le, List<RegleFigee> regles) {

    public ReglesFigees {
        Objects.requireNonNull(le, "le");
        regles = List.copyOf(regles);
    }

    /** Les règles figées, telles que le contrôle les applique. */
    public List<RegleAppliquee> appliquees() {
        return regles.stream().map(RegleFigee::regle).toList();
    }
}
