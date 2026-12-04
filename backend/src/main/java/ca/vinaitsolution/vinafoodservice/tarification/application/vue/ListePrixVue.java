package ca.vinaitsolution.vinafoodservice.tarification.application.vue;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Liste de prix telle que listée : fournisseur, période (fin : la veille de la liste suivante non rejetée du même fournisseur), source, compteurs, état, chargement et version. */
public record ListePrixVue(UUID id, UUID fournisseurId, LocalDate enVigueurLe, Optional<LocalDate> finVigueur, String source, String etat, int nombreLignes, int enQuarantaine, int enErreur, Instant chargeeLe, long version) {
}
