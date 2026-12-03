package ca.vinaitsolution.vinafoodservice.locataire.application.vue;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

/** Demande de destruction et, une fois exécutée, son attestation. */
public record DestructionVue(String demandeur, String motif, Instant demandeeLe, Optional<AttestationVue> attestation) {

    /** Approbateur, moment, décompte par table, total, expiration des sauvegardes et empreinte. */
    public record AttestationVue(String approbateur, Instant executeeLe, Map<String, Long> decompte, long total,
                                 Instant sauvegardesExpirentLe, String empreinte) {
    }
}
