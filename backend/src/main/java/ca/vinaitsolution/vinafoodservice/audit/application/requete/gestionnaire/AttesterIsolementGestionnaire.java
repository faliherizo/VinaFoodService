package ca.vinaitsolution.vinafoodservice.audit.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.audit.application.port.InspectionIsolement;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.AttesterIsolementRequete;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.AttestationIsolementVue;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.TableIsolementVue;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;

import java.util.List;
import java.util.Optional;

/** Attestation d'isolement (MT-09 c, règle 2, CA-2) : conforme si chaque table est isolée et si le rôle ne contourne pas la RLS. */
public class AttesterIsolementGestionnaire {

    private final InspectionIsolement inspection;
    private final Horloge horloge;

    public AttesterIsolementGestionnaire(InspectionIsolement inspection, Horloge horloge) {
        this.inspection = inspection;
        this.horloge = horloge;
    }

    public Optional<AttestationIsolementVue> traiter(AttesterIsolementRequete requete) {
        List<TableIsolementVue> tables = inspection.tables();
        boolean roleSansContournement = !inspection.roleContourneLaRls();
        boolean estConforme = roleSansContournement && !tables.isEmpty() && tables.stream().allMatch(TableIsolementVue::estIsolee);
        return Optional.of(new AttestationIsolementVue(estConforme, roleSansContournement, tables, horloge.maintenant()));
    }
}
