package ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.locataire.application.commande.DefinirModulesLocataireCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ModulesConnus;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.ModulesLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireIntrouvable;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.OffreIntrouvable;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.politique.PolitiqueActivationModules;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.ModulesLocataireRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.OffreRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Désactive les modules désignés d'un tenant et réactive tous les autres (MT-10 a) : la demande est validée avant tout accès au
 * registre ; un tenant doté d'une offre n'active que ce qu'elle permet (MT-10 b, règle 4). L'effet vaut dès la requête suivante
 * de ses utilisateurs (permissions retirées à la résolution, ADR 0019).
 */
public class DefinirModulesLocataireGestionnaire {

    private final ModulesConnus connus;
    private final ModulesLocataireRepository modules;
    private final OffreRepository offres;

    public DefinirModulesLocataireGestionnaire(ModulesConnus connus, ModulesLocataireRepository modules, OffreRepository offres) {
        this.connus = connus;
        this.modules = modules;
        this.offres = offres;
    }

    public void traiter(DefinirModulesLocataireCommande commande) {
        Set<CodeModule> inactifs = commande.inactifs().stream().map(String::strip).map(CodeModule::new).collect(Collectors.toSet());
        PolitiqueActivationModules politique = connus.politique();
        politique.verifier(inactifs);
        ModulesLocataire actuels = modules.charger(commande.locataire()).orElseThrow(LocataireIntrouvable::new);
        actuels.offre().map(offre -> offres.charger(offre).orElseThrow(OffreIntrouvable::new))
                .ifPresent(offre -> politique.verifierAbonnement(inactifs, offre.definition().composition()));
        modules.enregistrer(actuels.avecInactifs(inactifs));
    }
}
