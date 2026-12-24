package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.UUID;

/** Composante substituable servie (VF-89) : rang d'ingrédient et denrée servie. */
public record SubstitutionReponse(int rang, UUID denreeId) {
}
