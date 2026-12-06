package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Envoi de la boîte d'envoi comptable (VF-27) : nature, fait et référence, état, essais, prochain essai, dernier code, dates. */
public record EnvoiComptableVue(UUID id, String type, UUID fait, String reference, SuiviEnvoiVue suivi) {

    /** État, essais faits, prochain essai, dernier code d'échec, programmation et accusé. */
    public record SuiviEnvoiVue(String etat, int essais, Optional<Instant> prochainEssai, Optional<String> dernierCode,
                                Instant programmeLe, Optional<Instant> envoyeLe) {
    }
}
