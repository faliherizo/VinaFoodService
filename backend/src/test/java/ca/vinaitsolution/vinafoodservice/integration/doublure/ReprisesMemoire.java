package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.application.port.LotRepriseLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CompteursLotVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ErreurLigneLotVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneLotVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LotRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.RapportLotVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.LotReprise;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.LotRepriseRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LotRepriseId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.StatutLigneReprise;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Trace;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.VerdictLigne;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Doublure en mémoire des lots de reprise : écriture et projections, soumise aux mêmes suites de contrat que PostgreSQL. */
public class ReprisesMemoire implements LotRepriseRepository, LotRepriseLecture {

    private final Map<List<Object>, LotReprise> lots = new LinkedHashMap<>();

    @Override
    public int prochainNumero(LocataireId locataire) {
        return du(locataire).stream().mapToInt(lot -> lot.identite().numero()).max().orElse(0) + 1;
    }

    @Override
    public void ajouter(LotReprise lot) {
        lots.put(cle(lot.locataire(), lot.id()), lot);
    }

    @Override
    public Optional<LotReprise> verrouiller(LocataireId locataire, LotRepriseId lot) {
        return Optional.ofNullable(lots.get(cle(locataire, lot)));
    }

    @Override
    public void mettreAJour(LotReprise lot, VersionAgregat versionLue) {
        LotReprise courant = lots.get(cle(lot.locataire(), lot.id()));
        if (!courant.suivi().version().equals(versionLue)) {
            Trace derniere = courant.suivi().application().orElse(courant.depot());
            throw new ModificationConcurrente(Optional.of(derniere.par().sujet()), derniere.le());
        }
        lots.put(cle(lot.locataire(), lot.id()), lot);
    }

    @Override
    public Page<LotRepriseVue> lots(LocataireId locataire, Pagination pagination) {
        List<LotReprise> tries = du(locataire).stream().sorted(Comparator.comparingInt((LotReprise lot) -> lot.identite().numero())
                .reversed()).toList();
        return page(tries.stream().map(ReprisesMemoire::vue).toList(), pagination);
    }

    @Override
    public Optional<LotRepriseVue> lot(LocataireId locataire, LotRepriseId lot) {
        return verrouiller(locataire, lot).map(ReprisesMemoire::vue);
    }

    @Override
    public Page<LigneLotVue> lignes(LocataireId locataire, LotRepriseId lot, Optional<StatutLigneReprise> statut,
                                    Pagination pagination) {
        List<LigneLotVue> lignes = verrouiller(locataire, lot).map(LotReprise::verdicts).orElse(List.of()).stream()
                .filter(verdict -> statut.map(attendu -> attendu == verdict.statut()).orElse(true)).map(ReprisesMemoire::ligne).toList();
        return page(lignes, pagination);
    }

    @Override
    public Optional<RapportLotVue> rapport(LocataireId locataire, LotRepriseId lot) {
        return verrouiller(locataire, lot).map(trouve -> new RapportLotVue(trouve.identite().numero(), trouve.contenu().type().code(),
                trouve.verdicts().stream().map(ReprisesMemoire::ligne).toList()));
    }

    private List<LotReprise> du(LocataireId locataire) {
        return lots.values().stream().filter(lot -> lot.locataire().equals(locataire)).toList();
    }

    private static <T> Page<T> page(List<T> tous, Pagination pagination) {
        List<T> elements = tous.stream().skip(pagination.decalage()).limit(pagination.taille()).toList();
        return new Page<>(elements, pagination.page(), pagination.taille(), tous.size());
    }

    private static LigneLotVue ligne(VerdictLigne verdict) {
        return new LigneLotVue(verdict.numero(), verdict.statut().name(), verdict.cle(), verdict.erreurs().stream()
                .map(erreur -> new ErreurLigneLotVue(erreur.colonne(), erreur.code())).toList());
    }

    private static LotRepriseVue vue(LotReprise lot) {
        return new LotRepriseVue(lot.id().valeur(), lot.identite().numero(), lot.contenu().type().code(), lot.contenu().activer(),
                lot.contenu().dateOuverture(),
                lot.etat().name(), new CompteursLotVue(lot.verdicts().size(), lot.nombre(StatutLigneReprise.A_APPLIQUER),
                lot.nombre(StatutLigneReprise.INCHANGEE), lot.nombre(StatutLigneReprise.APPLIQUEE), lot.nombre(StatutLigneReprise.REJETEE)),
                new LotRepriseVue.Instants(lot.depot().le(), lot.suivi().application().map(Trace::le), lot.suivi().applications()),
                lot.suivi().version().numero());
    }

    private static List<Object> cle(LocataireId locataire, LotRepriseId lot) {
        return List.of(locataire, lot);
    }
}
