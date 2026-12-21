package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.enregistrement;

import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.CeduleJpa;

/** Une cédule et l'effectif de son contingent, lus ensemble. */
public record CeduleEffectifEnregistrement(CeduleJpa cedule, int effectif) {
}
