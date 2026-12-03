package ca.vinaitsolution.vinafoodservice.locataire.application.vue;

import java.util.List;

/** Module déclaré par le code (MT-10 b) : appartenance au socle et modules requis, pour composer une offre. */
public record ModuleConnuVue(String code, boolean estSocle, List<String> dependances) {

    public ModuleConnuVue {
        dependances = List.copyOf(dependances);
    }
}
