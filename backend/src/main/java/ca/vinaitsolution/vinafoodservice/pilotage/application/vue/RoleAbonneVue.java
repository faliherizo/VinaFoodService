package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import ca.vinaitsolution.vinafoodservice.commun.application.vue.RoleTenantVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.CibleAbonnement;

import java.util.List;
import java.util.Objects;

/** Rôle du tenant et ses cibles d'abonnement (VF-50). */
public record RoleAbonneVue(RoleTenantVue role, List<CibleAbonnement> cibles) {

    public RoleAbonneVue {
        Objects.requireNonNull(role, "role");
        cibles = List.copyOf(cibles);
    }
}
