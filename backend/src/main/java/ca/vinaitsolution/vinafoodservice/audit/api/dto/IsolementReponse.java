package ca.vinaitsolution.vinafoodservice.audit.api.dto;

import java.time.Instant;
import java.util.List;

/** Attestation d'isolement : verdict, rôle sans contournement de la RLS, détail par table, moment de l'inspection. */
public record IsolementReponse(boolean estConforme, boolean roleSansContournement, List<TableReponse> tables, Instant inspecteLe) {

    /** Table : RLS activée, forcée, politique présente, DELETE accordé au rôle applicatif. */
    public record TableReponse(String table, boolean rlsActive, boolean rlsForcee, boolean politique, boolean suppression) {
    }
}
