package ca.vinaitsolution.vinafoodservice.audit.application.port;

import ca.vinaitsolution.vinafoodservice.audit.application.vue.EntreeJournalVue;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.VerificationChaineVue;

import java.util.List;

/** Format d'export du journal (MT-05, règle 5) : une stratégie par format (CSV, JSON). */
public interface FormatJournal {

    /** Code du format, en majuscules (« CSV », « JSON ») ; il sert aussi d'extension du fichier. */
    String format();

    byte[] produire(List<EntreeJournalVue> entrees, VerificationChaineVue verification);
}
