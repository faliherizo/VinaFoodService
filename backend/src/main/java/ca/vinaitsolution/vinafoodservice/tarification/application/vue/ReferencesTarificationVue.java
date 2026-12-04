package ca.vinaitsolution.vinafoodservice.tarification.application.vue;

import java.util.List;

/** Listes de choix de la tarification : fournisseurs et sites du tenant. */
public record ReferencesTarificationVue(List<ReferenceVue> fournisseurs, List<ReferenceVue> sites) {

    public ReferencesTarificationVue {
        fournisseurs = List.copyOf(fournisseurs);
        sites = List.copyOf(sites);
    }
}
