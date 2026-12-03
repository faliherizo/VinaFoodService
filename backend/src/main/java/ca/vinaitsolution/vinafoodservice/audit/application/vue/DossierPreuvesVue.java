package ca.vinaitsolution.vinafoodservice.audit.application.vue;

import java.time.LocalDate;
import java.util.List;

/** Pièces du dossier de preuves d'une période (MT-09 c, règle 3), à assembler en archive. */
public record DossierPreuvesVue(LocalDate debut, LocalDate fin, FichierJournalVue journal, List<ConsultationVue> consultations,
                                AttestationIsolementVue isolement) {

    public DossierPreuvesVue {
        consultations = List.copyOf(consultations);
    }
}
