package ca.vinaitsolution.vinafoodservice.tarification.application.vue;

import java.util.List;

/** Fiche d'un contrat : son résumé et ses prix convenus, dans l'ordre de leur ajout. */
public record ContratDetailVue(ContratVue contrat, List<PrixConvenuVue> prixConvenus) {

    public ContratDetailVue {
        prixConvenus = List.copyOf(prixConvenus);
    }
}
