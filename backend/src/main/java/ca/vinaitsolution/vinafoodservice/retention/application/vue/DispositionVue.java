package ca.vinaitsolution.vinafoodservice.retention.application.vue;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Demande de disposition (MT-08 c) : catégorie et famille, demandeur, approbateur et volume détruit une fois approuvée. */
public record DispositionVue(UUID id, String categorie, String famille, Demande demande, Optional<Approbation> approbation) {

    public record Demande(String par, Instant le) {
    }

    public record Approbation(String par, Instant le, int volume) {
    }
}
