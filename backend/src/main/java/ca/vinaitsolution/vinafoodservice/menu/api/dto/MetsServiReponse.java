package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.UUID;

/** Mets servi ; {@code estActif = false} (nom et type de plat nuls) s'il n'a plus de version active au bottin. */
public record MetsServiReponse(UUID id, String nom, UUID typePlatId, boolean estActif) {
}
