package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.modules.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.CatalogueModules;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ModulesConnus;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.politique.PolitiqueActivationModules;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.proprietes.ProprietesModules;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Politique d'activation : modules déclarés par le code (catalogue commun), socle et dépendances de la configuration. Un socle ou une
 * dépendance qui nomme un module inconnu refuse le démarrage : une faute de frappe ne doit pas ouvrir ni bloquer un module en silence.
 */
@Component
public class ModulesConnusAdaptateur implements ModulesConnus {

    private final PolitiqueActivationModules politique;

    public ModulesConnusAdaptateur(CatalogueModules catalogue, ProprietesModules proprietes) {
        Set<CodeModule> connus = catalogue.modules().stream().map(CodeModule::new).collect(Collectors.toSet());
        Set<CodeModule> socle = proprietes.socle().stream().map(code -> connu(connus, code)).collect(Collectors.toSet());
        this.politique = new PolitiqueActivationModules(connus, socle, proprietes.dependances().entrySet().stream()
                .collect(Collectors.toMap(entree -> connu(connus, entree.getKey()),
                        entree -> entree.getValue().stream().map(code -> connu(connus, code)).collect(Collectors.toSet()))));
    }

    @Override
    public PolitiqueActivationModules politique() {
        return politique;
    }

    private static CodeModule connu(Set<CodeModule> connus, String code) {
        CodeModule module = new CodeModule(code);
        if (!connus.contains(module)) {
            throw new IllegalStateException("vinafood.modules : module inconnu « " + code + " »");
        }
        return module;
    }
}
