package ca.vinaitsolution.vinafoodservice.menu.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.DefinirRegleCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReferencesMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.RegleComposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueComposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.RegistreStrategies;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Accord;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamilleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Parametre;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ParametresRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeSiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Valide une règle saisie et la rend en définition du domaine (VF-08, CA-5) : stratégie offerte par le logiciel, sévérité, paramètres
 * exigés par la stratégie, références en vigueur du tenant et portée (un type de site en vigueur du tenant, VF-90) ; toutes les
 * erreurs sont rendues ensemble, par champ.
 */
public final class RegleValidation {

    public static final String SEVERITE_INVALIDE = "menu.regle.severite-invalide";
    public static final String REFERENCE_INCONNUE = "menu.regle.reference-inconnue";

    private final RegistreStrategies registre;
    private final ReferencesMenu references;

    public RegleValidation(RegistreStrategies registre, ReferencesMenu references) {
        this.registre = registre;
        this.references = references;
    }

    /** @throws ValidationEchouee avec toutes les erreurs de champ */
    public RegleComposition.Definition valider(LocataireId locataire, DefinirRegleCommande.Saisie saisie) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<PolitiqueComposition> politique = erreurs.champ(() -> new CodeStrategie(saisie.strategie()))
                .flatMap(code -> registre.strategie(code).or(() -> inconnue(erreurs)));
        Optional<Severite> severite = severite(saisie.severite());
        if (severite.isEmpty()) {
            erreurs.ajouter("severite", SEVERITE_INVALIDE);
        }
        Set<Parametre> incomplets = saisie.parametres().incomplets();
        incomplets.forEach(parametre -> erreurs.ajouter(parametre.champ(), REFERENCE_INCONNUE));
        Optional<ParametresRegle> parametres = (incomplets.isEmpty() ? erreurs.champ(() -> parametres(saisie.parametres()))
                : Optional.<ParametresRegle>empty()).map(saisis -> politique.map(choisie -> saisis.restreintsA(choisie.parametresAdmis())).orElse(saisis));
        parametres.ifPresent(retenus -> verifierReferences(locataire, retenus, erreurs));
        politique.ifPresent(choisie -> parametres.ifPresent(retenus -> registre.erreurs(choisie, retenus)
                .forEach(erreur -> erreurs.ajouter(erreur.champ(), erreur.code()))));
        Optional<TypeSiteId> portee = saisie.typeSiteId().map(TypeSiteId::new);
        if (portee.isPresent() && !references.enVigueur(locataire, ReferencesMenu.Usage.TYPES_SITE).contains(portee.get().valeur())) {
            erreurs.ajouter("typeSiteId", REFERENCE_INCONNUE);
        }
        erreurs.verifier();
        return new RegleComposition.Definition(politique.orElseThrow().code(), parametres.orElseThrow(), severite.orElseThrow(),
                saisie.estActive(), portee);
    }

    private static Optional<PolitiqueComposition> inconnue(ErreursValidation erreurs) {
        erreurs.ajouter("strategie", CodeStrategie.INCONNUE);
        return Optional.empty();
    }

    private static Optional<Severite> severite(String saisie) {
        return Arrays.stream(Severite.values()).filter(severite -> severite.name().equals(saisie)).findFirst();
    }

    private static ParametresRegle parametres(DefinirRegleCommande.Parametres saisis) {
        List<Accord> accords = saisis.accords().stream()
                .map(accord -> new Accord(new FamilleId(accord.premiere()), new FamilleId(accord.seconde()))).toList();
        return new ParametresRegle(convertir(saisis.familles(), FamilleId::new), accords, saisis.seuil(),
                convertir(saisis.typesRepas(), TypeRepasId::new), convertir(saisis.typesPlat(), TypePlatId::new));
    }

    private static <T> Set<T> convertir(Set<UUID> identifiants, Function<UUID, T> type) {
        return identifiants.stream().map(type).collect(Collectors.toSet());
    }

    private void verifierReferences(LocataireId locataire, ParametresRegle parametres, ErreursValidation erreurs) {
        Set<UUID> familles = references.enVigueur(locataire, ReferencesMenu.Usage.FAMILLES);
        Stream<UUID> familleAccords = parametres.accords().stream()
                .flatMap(accord -> Stream.of(accord.premiere().valeur(), accord.seconde().valeur()));
        signaler(erreurs, Parametre.FAMILLES, parametres.familles().stream().map(FamilleId::valeur).toList(), familles);
        signaler(erreurs, Parametre.ACCORDS, familleAccords.toList(), familles);
        signaler(erreurs, Parametre.TYPES_REPAS, parametres.typesRepas().stream().map(TypeRepasId::valeur).toList(),
                references.enVigueur(locataire, ReferencesMenu.Usage.TYPES_REPAS));
        signaler(erreurs, Parametre.TYPES_PLAT, parametres.typesPlat().stream().map(TypePlatId::valeur).toList(),
                references.enVigueur(locataire, ReferencesMenu.Usage.TYPES_PLAT));
    }

    private static void signaler(ErreursValidation erreurs, Parametre parametre, Collection<UUID> saisis, Set<UUID> enVigueur) {
        if (!enVigueur.containsAll(saisis)) {
            erreurs.ajouter(parametre.champ(), REFERENCE_INCONNUE);
        }
    }
}
