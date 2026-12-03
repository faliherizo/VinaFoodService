package ca.vinaitsolution.vinafoodservice.audit.application.vue;

/** État d'isolement d'une table portant {@code locataire_id} : RLS activée, forcée, politique présente, DELETE du rôle applicatif. */
public record TableIsolementVue(String table, boolean rlsActive, boolean rlsForcee, boolean politique, boolean suppression) {

    public boolean estIsolee() {
        return rlsActive && rlsForcee && politique;
    }
}
