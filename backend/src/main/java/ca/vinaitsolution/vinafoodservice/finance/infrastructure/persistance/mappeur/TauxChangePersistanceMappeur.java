package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TauxChangeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TauxChange;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceTaux;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TauxChangeId;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Tuples HQL des taux de change (VF-44 ; ADR 0172) → taux du domaine et vue de liste. Colonnes (id, devise, date d'effet, taux,
 * source, saisi par, le) : celles de la projection de {@code TauxChangeAdaptateur}.
 */
public final class TauxChangePersistanceMappeur {

    private TauxChangePersistanceMappeur() {
    }

    public static TauxChange taux(LocataireId locataire, Object[] colonnes) {
        return new TauxChange(new TauxChangeId((UUID) colonnes[0]), locataire, new Devise(((String) colonnes[1]).strip()),
                (LocalDate) colonnes[2], (BigDecimal) colonnes[3], new TauxChange.Origine(SourceTaux.valueOf((String) colonnes[4]),
                new Acte(new Acteur((String) colonnes[5]), (Instant) colonnes[6])));
    }

    public static TauxChangeVue vue(Object[] colonnes) {
        return new TauxChangeVue((UUID) colonnes[0], ((String) colonnes[1]).strip(), (LocalDate) colonnes[2],
                sansZerosInutiles((BigDecimal) colonnes[3]), (String) colonnes[4], (String) colonnes[5], (Instant) colonnes[6]);
    }

    /** Taux sans les zéros de remplissage de la colonne (1.3500000000 → 1.35), jamais en notation exponentielle (10, pas 1E+1). */
    public static BigDecimal sansZerosInutiles(BigDecimal taux) {
        BigDecimal reduit = taux.stripTrailingZeros();
        return reduit.scale() < 0 ? reduit.setScale(0) : reduit;
    }
}
