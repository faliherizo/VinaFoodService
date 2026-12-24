package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.UUID;

/** Composante substituable choisie (VF-89) : rang d'ingrédient (à partir de 1) et denrée servie. */
public record SubstitutionDemande(Integer rang, UUID denreeId) {
}
