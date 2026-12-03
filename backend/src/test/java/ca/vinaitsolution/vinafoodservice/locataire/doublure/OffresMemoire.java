package ca.vinaitsolution.vinafoodservice.locataire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.OffreLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.OffreVue;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.TarifVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Offre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.CodeOffreDejaUtilise;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.OffreRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.DefinitionOffre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.OffreId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TarifOffre;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Doublure du catalogue des offres ; l'attribution est lue dans la doublure du registre (colonne {@code offre_id}). */
public class OffresMemoire implements OffreRepository, OffreLecture {

    private final Map<OffreId, Offre> offres = new HashMap<>();
    private final ModulesLocataireMemoire registre;

    public OffresMemoire(ModulesLocataireMemoire registre) {
        this.registre = registre;
    }

    @Override
    public void ajouter(Offre offre) {
        if (offres.values().stream().anyMatch(existante -> existante.code().equals(offre.code()))) {
            throw new CodeOffreDejaUtilise();
        }
        offres.put(offre.id(), copie(offre));
    }

    @Override
    public void mettreAJour(Offre offre) {
        offres.replace(offre.id(), copie(offre));
    }

    @Override
    public Optional<Offre> charger(OffreId id) {
        return Optional.ofNullable(offres.get(id)).map(OffresMemoire::copie);
    }

    @Override
    public boolean estAttribuee(OffreId id) {
        return registre.aUnTenant(id);
    }

    @Override
    public List<OffreVue> toutes() {
        return offres.values().stream().sorted(Comparator.comparing(offre -> offre.code().valeur())).map(OffresMemoire::vue).toList();
    }

    @Override
    public Optional<OffreVue> souscrite(LocataireId locataire) {
        return registre.offreDe(locataire).map(offres::get).map(OffresMemoire::vue);
    }

    private static Offre copie(Offre offre) {
        return new Offre(offre.id(), offre.code(), offre.definition(), offre.tarif());
    }

    private static OffreVue vue(Offre offre) {
        DefinitionOffre definition = offre.definition();
        return new OffreVue(offre.id().valeur(), offre.code().valeur(), definition.nom().valeur(),
                codes(definition.composition().inclus()), codes(definition.composition().optionnels()), definition.quota().incluses(),
                definition.quota().plafond(), tarif(offre.tarif()));
    }

    private static TarifVue tarif(TarifOffre tarif) {
        return new TarifVue(tarif.abonnement().valeur(), tarif.licenceEnSus().valeur(), tarif.modules().entrySet().stream()
                .collect(Collectors.toMap(prix -> prix.getKey().valeur(), prix -> prix.getValue().valeur())));
    }

    private static List<String> codes(Set<CodeModule> modules) {
        return modules.stream().map(CodeModule::valeur).sorted().toList();
    }
}
