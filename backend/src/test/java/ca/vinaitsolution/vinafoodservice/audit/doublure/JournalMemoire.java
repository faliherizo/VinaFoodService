package ca.vinaitsolution.vinafoodservice.audit.doublure;

import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresJournal;
import ca.vinaitsolution.vinafoodservice.audit.application.mappeur.EntreeJournalMappeur;
import ca.vinaitsolution.vinafoodservice.audit.application.port.JournalConfigurationLecture;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.EntreeJournalVue;
import ca.vinaitsolution.vinafoodservice.audit.domaine.entite.EntreeJournalConfiguration;
import ca.vinaitsolution.vinafoodservice.audit.domaine.port.JournalConfigurationRepository;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.TeteChaine;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** Journal en mémoire, même contrat que les adaptateurs PostgreSQL (jours au fuseau UTC). */
public final class JournalMemoire implements JournalConfigurationRepository, JournalConfigurationLecture {

    private final List<EntreeJournalConfiguration> entrees = new ArrayList<>();
    private final Map<LocataireId, TeteChaine> tetes = new HashMap<>();

    /** Remplace une entrée telle quelle (simulation d'une retouche directe en base). */
    public void remplacer(EntreeJournalConfiguration retouchee) {
        entrees.replaceAll(entree -> entree.locataire().equals(retouchee.locataire()) && entree.rang() == retouchee.rang() ? retouchee : entree);
    }

    @Override
    public TeteChaine verrouillerTete(LocataireId locataire) {
        return tetes.getOrDefault(locataire, TeteChaine.INITIALE);
    }

    @Override
    public int derniereVersion(LocataireId locataire, String famille, String objet) {
        return du(locataire).filter(entree -> entree.modification().domaine().famille().equals(famille)
                && entree.modification().objet().equals(objet)).mapToInt(EntreeJournalConfiguration::version).max().orElse(0);
    }

    @Override
    public void ajouter(EntreeJournalConfiguration entree) {
        entrees.add(entree);
        tetes.put(entree.locataire(), new TeteChaine(entree.rang(), entree.chainage().empreinte()));
    }

    @Override
    public Page<EntreeJournalVue> lister(LocataireId locataire, CriteresJournal criteres, Pagination pagination) {
        Predicate<EntreeJournalConfiguration> filtre = entree -> criteres.famille().map(famille -> {
            String sienne = entree.modification().domaine().famille();
            return sienne.equals(famille) || sienne.startsWith(famille + ".");
        }).orElse(true) && criteres.objet().map(entree.modification().objet()::equals).orElse(true)
                && criteres.acteur().map(entree.modification().acteur()::equals).orElse(true)
                && criteres.debut().map(debut -> !jour(entree).isBefore(debut)).orElse(true)
                && criteres.fin().map(fin -> !jour(entree).isAfter(fin)).orElse(true);
        return page(du(locataire).filter(filtre).sorted(Comparator.comparingLong(EntreeJournalConfiguration::rang).reversed()), pagination);
    }

    @Override
    public Page<EntreeJournalVue> versions(LocataireId locataire, String famille, String objet, Pagination pagination) {
        return page(duObjet(locataire, famille, objet).sorted(Comparator.comparingInt(EntreeJournalConfiguration::version).reversed()),
                pagination);
    }

    @Override
    public Optional<EntreeJournalVue> version(LocataireId locataire, String famille, String objet, int version) {
        return duObjet(locataire, famille, objet).filter(entree -> entree.version() == version).findFirst().map(EntreeJournalMappeur::vue);
    }

    @Override
    public Page<EntreeJournalVue> chaine(LocataireId locataire, Pagination pagination) {
        return page(du(locataire).sorted(Comparator.comparingLong(EntreeJournalConfiguration::rang)), pagination);
    }

    private Stream<EntreeJournalConfiguration> du(LocataireId locataire) {
        return entrees.stream().filter(entree -> entree.locataire().equals(locataire));
    }

    private Stream<EntreeJournalConfiguration> duObjet(LocataireId locataire, String famille, String objet) {
        return du(locataire).filter(entree -> entree.modification().domaine().famille().equals(famille)
                && entree.modification().objet().equals(objet));
    }

    private static LocalDate jour(EntreeJournalConfiguration entree) {
        return entree.horodatage().atZone(ZoneOffset.UTC).toLocalDate();
    }

    private static Page<EntreeJournalVue> page(Stream<EntreeJournalConfiguration> flux, Pagination pagination) {
        List<EntreeJournalVue> toutes = flux.map(EntreeJournalMappeur::vue).toList();
        return new Page<>(toutes.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(),
                pagination.taille(), toutes.size());
    }
}
