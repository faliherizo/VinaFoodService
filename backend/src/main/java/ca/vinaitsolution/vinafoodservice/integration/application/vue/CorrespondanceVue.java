package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.UUID;

/** Correspondance du tenant (VF-27) : nature, code comptable et identifiant interne désigné. */
public record CorrespondanceVue(String type, String code, UUID interne) {
}
