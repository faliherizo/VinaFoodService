package ca.vinaitsolution.vinafoodservice.locataire.api.dto;

import java.time.Instant;
import java.util.Map;

/** Demande de destruction ; attestation nulle tant que la destruction n'est pas exécutée. */
public record DestructionReponse(String demandeur, String motif, Instant demandeeLe, AttestationReponse attestation) {

    /** Approbateur, moment, décompte par table, total, expiration des sauvegardes, empreinte SHA-256. */
    public record AttestationReponse(String approbateur, Instant executeeLe, Map<String, Long> decompte, long total,
                                     Instant sauvegardesExpirentLe, String empreinte) {
    }
}
