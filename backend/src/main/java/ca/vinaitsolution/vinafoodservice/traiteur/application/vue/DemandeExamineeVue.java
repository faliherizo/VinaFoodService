package ca.vinaitsolution.vinafoodservice.traiteur.application.vue;

import java.util.Optional;

/** Demande examinée par le chef : détail (coût masqué sans {@code cout.lire} sur le site) et nom affiché du demandeur. */
public record DemandeExamineeVue(DemandeDetailVue detail, Optional<String> demandeur) {
}
