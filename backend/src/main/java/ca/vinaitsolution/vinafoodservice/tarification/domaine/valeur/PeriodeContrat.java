package ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.util.Objects;

/** Période d'un contrat, du premier au dernier jour inclus ; la fin ne précède pas le début. */
public record PeriodeContrat(LocalDate debut, LocalDate fin) {

    static final String INVALIDE = "tarification.contrat.periode-invalide";

    public PeriodeContrat {
        Objects.requireNonNull(debut, "debut");
        Objects.requireNonNull(fin, "fin");
        if (fin.isBefore(debut)) {
            throw ValidationEchouee.surLeChamp("fin", INVALIDE);
        }
    }

    public EtatContrat etat(LocalDate jour) {
        if (jour.isBefore(debut)) {
            return EtatContrat.A_VENIR;
        }
        return jour.isAfter(fin) ? EtatContrat.ECHU : EtatContrat.EN_VIGUEUR;
    }
}
