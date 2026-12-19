package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.UUID;

/** Contingent présent sur la période simulée (VF-42) : celui dont une variation des présences peut porter sur lui seul. */
public record ContingentSimuleReponse(UUID id, String nom) {
}
