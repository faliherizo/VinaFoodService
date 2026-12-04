package ca.vinaitsolution.vinafoodservice.tarification.application.vue;

import java.util.List;

/**
 * Listes de choix de la tarification : fournisseurs et sites visibles, et la nature du périmètre de l'utilisateur ({@code TENANT},
 * {@code FOURNISSEUR}, {@code SITES} : ADR 0139), qui adapte l'écran sans décider de l'accès.
 */
public record ReferencesTarificationVue(List<ReferenceVue> fournisseurs, List<ReferenceVue> sites, String perimetre) {

    public ReferencesTarificationVue {
        fournisseurs = List.copyOf(fournisseurs);
        sites = List.copyOf(sites);
    }
}
