package ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ModulesConnus;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ModulesLocataireLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.LireModulesLocataireRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.ModuleLocataireVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireIntrouvable;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.politique.PolitiqueActivationModules;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;

import java.util.List;
import java.util.Set;

/** Modules d'un tenant triés par code, bornés par le catalogue du code (MT-10 a, CA-1). */
public class LireModulesLocataireGestionnaire {

    private final ModulesConnus connus;
    private final ModulesLocataireLecture lecture;

    public LireModulesLocataireGestionnaire(ModulesConnus connus, ModulesLocataireLecture lecture) {
        this.connus = connus;
        this.lecture = lecture;
    }

    @ReferentielBorne
    public List<ModuleLocataireVue> traiter(LireModulesLocataireRequete requete) {
        Set<String> inactifs = lecture.inactifs(requete.locataire()).orElseThrow(LocataireIntrouvable::new);
        PolitiqueActivationModules politique = connus.politique();
        return politique.connus().stream().sorted().map(module -> new ModuleLocataireVue(module.valeur(), politique.estSocle(module),
                !inactifs.contains(module.valeur()), politique.dependancesDe(module).stream().sorted().map(CodeModule::valeur).toList()))
                .toList();
    }
}
