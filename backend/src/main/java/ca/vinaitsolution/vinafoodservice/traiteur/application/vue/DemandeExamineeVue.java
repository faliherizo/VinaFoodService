package ca.vinaitsolution.vinafoodservice.traiteur.application.vue;

import java.util.Optional;

/**
 * Demande examinée par le chef : détail (coût masqué sans {@code cout.lire} sur le site), nom affiché du demandeur et, une fois
 * servie, coût de revient et imputation (montants masqués de même, ADR 0176).
 */
public record DemandeExamineeVue(DemandeDetailVue detail, Optional<String> demandeur, Optional<CoutServiceVue> service) {
}
