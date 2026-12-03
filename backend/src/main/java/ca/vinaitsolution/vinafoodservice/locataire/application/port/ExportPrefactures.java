package ca.vinaitsolution.vinafoodservice.locataire.application.port;

import ca.vinaitsolution.vinafoodservice.locataire.application.vue.PrefactureVue;

import java.util.List;

/** Format d'export des préfactures vers le logiciel comptable (MT-10 c, règle 5) ; un adaptateur par format. */
public interface ExportPrefactures {

    /** Code du format, en minuscules (ex. {@code csv}, {@code xlsx}). */
    String format();

    byte[] produire(List<PrefactureVue> prefactures);
}
