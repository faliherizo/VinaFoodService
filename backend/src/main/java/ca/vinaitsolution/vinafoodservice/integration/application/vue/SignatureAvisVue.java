package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.Optional;

/** En-têtes d'authentification d'un avis, tels que reçus : fournisseur, horodatage (secondes epoch) et signature HMAC. */
public record SignatureAvisVue(Optional<String> fournisseur, Optional<String> horodatage, Optional<String> signature) {
}
