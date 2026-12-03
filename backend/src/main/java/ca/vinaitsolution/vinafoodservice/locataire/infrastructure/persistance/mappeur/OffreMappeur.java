package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.locataire.application.vue.OffreVue;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.TarifVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Offre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeOffre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CompositionOffre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.DefinitionOffre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Montant;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.NomOffre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.OffreId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.QuotaLicences;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TarifOffre;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.jpa.OffreJpa;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Offre ↔ enregistrement JPA ↔ vue ; codes de modules triés à l'écriture. */
public final class OffreMappeur {

    private OffreMappeur() {
    }

    public static OffreJpa enregistrement(Offre offre) {
        DefinitionOffre definition = offre.definition();
        QuotaLicences quota = definition.quota();
        return new OffreJpa(offre.id().valeur(), new OffreJpa.Designation(offre.code().valeur(), definition.nom().valeur()),
                new OffreJpa.Modules(codes(definition.composition().inclus()), codes(definition.composition().optionnels())),
                new OffreJpa.Licences(quota.incluses(), quota.plafond().orElse(null))).tarifer(tarif(offre.tarif()));
    }

    public static Offre offre(OffreJpa jpa) {
        OffreJpa.Modules modules = jpa.modules();
        OffreJpa.Licences licences = jpa.licences();
        return new Offre(new OffreId(jpa.offreId()), new CodeOffre(jpa.code()), new DefinitionOffre(new NomOffre(jpa.nom()),
                new CompositionOffre(modules(modules.inclus()), modules(modules.optionnels())),
                new QuotaLicences(licences.incluses(), Optional.ofNullable(licences.plafond()))), tarif(jpa.tarif()));
    }

    public static OffreVue vue(OffreJpa jpa) {
        OffreJpa.Modules modules = jpa.modules();
        OffreJpa.Licences licences = jpa.licences();
        OffreJpa.Tarif tarif = jpa.tarif();
        return new OffreVue(jpa.offreId(), jpa.code(), jpa.nom(), List.of(modules.inclus()), List.of(modules.optionnels()),
                licences.incluses(), Optional.ofNullable(licences.plafond()), new TarifVue(tarif.abonnement(), tarif.licenceEnSus(),
                prixModules(tarif)));
    }

    private static OffreJpa.Tarif tarif(TarifOffre tarif) {
        List<Map.Entry<CodeModule, Montant>> prix = tarif.modules().entrySet().stream().sorted(Map.Entry.comparingByKey()).toList();
        return new OffreJpa.Tarif(tarif.abonnement().valeur(), tarif.licenceEnSus().valeur(),
                prix.stream().map(entree -> entree.getKey().valeur()).toArray(String[]::new),
                prix.stream().map(entree -> entree.getValue().valeur()).toArray(BigDecimal[]::new));
    }

    private static TarifOffre tarif(OffreJpa.Tarif colonnes) {
        return new TarifOffre(new Montant(colonnes.abonnement()), new Montant(colonnes.licenceEnSus()), prixModules(colonnes).entrySet()
                .stream().collect(Collectors.toMap(entree -> new CodeModule(entree.getKey()), entree -> new Montant(entree.getValue()))));
    }

    private static Map<String, BigDecimal> prixModules(OffreJpa.Tarif colonnes) {
        return IntStream.range(0, colonnes.codes().length).boxed()
                .collect(Collectors.toMap(rang -> colonnes.codes()[rang], rang -> colonnes.montants()[rang]));
    }

    private static String[] codes(Set<CodeModule> modules) {
        return modules.stream().map(CodeModule::valeur).sorted().toArray(String[]::new);
    }

    private static Set<CodeModule> modules(String[] codes) {
        return Arrays.stream(codes).map(CodeModule::new).collect(Collectors.toSet());
    }
}
