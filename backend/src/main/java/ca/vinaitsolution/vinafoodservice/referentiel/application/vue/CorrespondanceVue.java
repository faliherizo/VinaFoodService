package ca.vinaitsolution.vinafoodservice.referentiel.application.vue;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public record CorrespondanceVue(UUID id, UUID catalogueId, String systemeSource, String codeSource, UUID valeurId,
                                String codeValeur, LocalDate effetDu, Optional<LocalDate> effetAu,
                                boolean estEnVigueur) {
}
