package ca.vinaitsolution.vinafoodservice.audit.application.vue;

import java.time.Instant;
import java.util.List;

/** Attestation d'isolement calculée sur le catalogue (MT-09 c, règle 2) : verdict, rôle sans contournement, détail par table. */
public record AttestationIsolementVue(boolean estConforme, boolean roleSansContournement, List<TableIsolementVue> tables, Instant inspecteLe) {

    public AttestationIsolementVue {
        tables = List.copyOf(tables);
    }
}
