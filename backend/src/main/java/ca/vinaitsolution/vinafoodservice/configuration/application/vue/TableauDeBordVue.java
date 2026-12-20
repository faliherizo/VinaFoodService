package ca.vinaitsolution.vinafoodservice.configuration.application.vue;

import ca.vinaitsolution.vinafoodservice.commun.application.vue.RoleTenantVue;

import java.util.List;

/**
 * Composition par défaut du tableau de bord (indicateurs retenus, dans l'ordre), indicateurs disponibles, provenance ; profils du
 * tenant dans l'ordre de choix et rôles du tenant qu'on peut leur rattacher (VF-52).
 */
public record TableauDeBordVue(List<String> indicateurs, List<String> disponibles, boolean estParDefaut, Profils profils) {

    /** Profils du tenant et rôles du tenant. */
    public record Profils(List<ProfilCompositionVue> profils, List<RoleTenantVue> roles) {

        public Profils {
            profils = List.copyOf(profils);
            roles = List.copyOf(roles);
        }
    }

    public TableauDeBordVue {
        indicateurs = List.copyOf(indicateurs);
        disponibles = List.copyOf(disponibles);
    }
}
