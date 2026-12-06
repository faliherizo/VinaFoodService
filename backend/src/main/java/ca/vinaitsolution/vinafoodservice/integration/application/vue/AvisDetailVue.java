package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Avis de livraison, sa date de livraison prévue et sa comparaison à la commande : conforme ou non, constats expliqués. */
public record AvisDetailVue(AvisResumeVue avis, Optional<LocalDate> livraisonPrevue, boolean conforme, List<EcartVue> ecarts) {

    public AvisDetailVue {
        Objects.requireNonNull(avis, "avis");
        Objects.requireNonNull(livraisonPrevue, "livraisonPrevue");
        ecarts = List.copyOf(ecarts);
    }
}
