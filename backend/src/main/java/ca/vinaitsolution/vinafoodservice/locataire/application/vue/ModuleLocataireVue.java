package ca.vinaitsolution.vinafoodservice.locataire.application.vue;

import java.util.List;

/** Module d'un tenant dans la console : code, appartenance au socle, état, modules dont il dépend. */
public record ModuleLocataireVue(String code, boolean estSocle, boolean estActif, List<String> dependances) {

    public ModuleLocataireVue {
        dependances = List.copyOf(dependances);
    }
}
