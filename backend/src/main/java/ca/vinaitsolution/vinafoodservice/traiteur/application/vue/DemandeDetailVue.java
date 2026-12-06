package ca.vinaitsolution.vinafoodservice.traiteur.application.vue;

import java.util.List;
import java.util.Optional;

/** Demande avec sa proposition, son coût estimé figé à l'acceptation et son journal, dans l'ordre. */
public record DemandeDetailVue(DemandeResumeVue demande, List<ArticleProposeVue> proposition, Optional<CoutEstimeVue> cout,
                               List<EtapeDemandeVue> historique) {

    public DemandeDetailVue {
        proposition = List.copyOf(proposition);
        historique = List.copyOf(historique);
    }
}
