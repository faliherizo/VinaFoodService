package ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ModulesConnus;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.ListerModulesConnusRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.ModuleConnuVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.politique.PolitiqueActivationModules;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;

import java.util.List;

/** Modules déclarés par le code, triés par code, avec le socle et les dépendances de la configuration (MT-10 b). */
public class ListerModulesConnusGestionnaire {

    private final ModulesConnus connus;

    public ListerModulesConnusGestionnaire(ModulesConnus connus) {
        this.connus = connus;
    }

    @ReferentielBorne
    public List<ModuleConnuVue> traiter(ListerModulesConnusRequete requete) {
        PolitiqueActivationModules politique = connus.politique();
        return politique.connus().stream().sorted().map(module -> new ModuleConnuVue(module.valeur(), politique.estSocle(module),
                politique.dependancesDe(module).stream().sorted().map(CodeModule::valeur).toList())).toList();
    }
}
