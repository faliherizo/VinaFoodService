package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.application.mappeur.EchangesComptablesMappeur;
import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurComptableLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ChargementComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ConnecteurComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CorrespondanceVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EnvoiComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FraicheurComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRejeteeVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ChargementComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CorrespondanceEnConflit;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CorrespondancesTropNombreuses;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ChargementComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.CorrespondanceRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AdresseConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CapaciteComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ChargementComptableId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeExterne;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Correspondance;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiComptableId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EtatEnvoi;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FraicheurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.SanteConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TableCorrespondances;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeChargement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeCorrespondance;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/** Doublure en mémoire du connecteur financier, des correspondances, de la boîte d'envoi et des chargements (VF-27). */
public class ComptabiliteMemoire implements ConnecteurComptableRepository, CorrespondanceRepository, EnvoiComptableRepository,
        ChargementComptableRepository, ConnecteurComptableLecture {

    private final Map<LocataireId, ConnecteurComptable> connecteurs = new LinkedHashMap<>();
    private final Map<LocataireId, SanteConnecteur> santes = new LinkedHashMap<>();
    private final Map<LocataireId, Map<TypeChargement, Instant>> prochains = new LinkedHashMap<>();
    private final Map<List<Object>, Correspondance> correspondances = new LinkedHashMap<>();
    private final Map<List<Object>, EnvoiComptable> envois = new LinkedHashMap<>();
    private final List<ChargementComptable> chargements = new ArrayList<>();

    @Override
    public Optional<ConnecteurComptable> charger(LocataireId locataire) {
        return Optional.ofNullable(connecteurs.get(locataire));
    }

    @Override
    public void enregistrer(ConnecteurComptable connecteur, VersionAgregat versionLue) {
        Optional<ConnecteurComptable> courant = charger(connecteur.locataire());
        if (courant.isEmpty() && versionLue.numero() == 0) {
            connecteurs.put(connecteur.locataire(), connecteur);
            return;
        }
        ConnecteurComptable lu = courant.orElseThrow(() -> new ModificationConcurrente(Optional.empty(), Instant.EPOCH));
        if (!lu.revision().version().equals(versionLue)) {
            throw new ModificationConcurrente(lu.revision().auteur().map(Acteur::sujet), lu.revision().le());
        }
        connecteurs.put(connecteur.locataire(), connecteur);
    }

    @Override
    public SanteConnecteur sante(LocataireId locataire) {
        return santes.getOrDefault(locataire, SanteConnecteur.NEUVE);
    }

    @Override
    public void noterSante(LocataireId locataire, SanteConnecteur sante) {
        if (connecteurs.containsKey(locataire)) {
            santes.put(locataire, sante);
        }
    }

    @Override
    public List<TypeChargement> reserverChargements(LocataireId locataire, Instant maintenant, Duration bail) {
        Optional<ConnecteurComptable> actif = charger(locataire).filter(connecteur -> connecteur.parametres().actif());
        if (actif.isEmpty()) {
            return List.of();
        }
        ConnecteurComptable connecteur = actif.get();
        Map<TypeChargement, Instant> prevus = prochains.computeIfAbsent(locataire, cle -> new EnumMap<>(TypeChargement.class));
        List<TypeChargement> dus = Arrays.stream(TypeChargement.values()).filter(type -> connecteur.assure(type.capacite())
                && connecteur.parametres().cadences().de(type).heures() > 0
                && Optional.ofNullable(prevus.get(type)).map(prevu -> !prevu.isAfter(maintenant)).orElse(true)).toList();
        dus.forEach(type -> prevus.put(type, maintenant.plus(bail)));
        return dus;
    }

    @Override
    public void programmerChargement(LocataireId locataire, TypeChargement type, Optional<Instant> prochain) {
        if (!connecteurs.containsKey(locataire)) {
            return;
        }
        Map<TypeChargement, Instant> prevus = prochains.computeIfAbsent(locataire, cle -> new EnumMap<>(TypeChargement.class));
        prochain.ifPresentOrElse(instant -> prevus.put(type, instant), () -> prevus.remove(type));
    }

    @Override
    public TableCorrespondances table(LocataireId locataire) {
        return new TableCorrespondances(duTenant(locataire).map(Map.Entry::getValue).toList());
    }

    @Override
    public void definir(LocataireId locataire, Correspondance correspondance) {
        boolean autreCode = duTenant(locataire).map(Map.Entry::getValue).anyMatch(existante -> existante.type() == correspondance.type()
                && existante.interne().equals(correspondance.interne()) && !existante.code().equals(correspondance.code()));
        if (autreCode) {
            throw new CorrespondanceEnConflit();
        }
        List<Object> cle = List.of(locataire, correspondance.type(), correspondance.code());
        if (!correspondances.containsKey(cle) && duTenant(locataire).count() >= TableCorrespondances.MAXIMUM) {
            throw new CorrespondancesTropNombreuses();
        }
        correspondances.put(cle, correspondance);
    }

    @Override
    public boolean retirer(LocataireId locataire, TypeCorrespondance type, CodeExterne code) {
        return correspondances.remove(List.of(locataire, type, code)) != null;
    }

    @Override
    public boolean programmer(EnvoiComptable envoi) {
        boolean dejaProgramme = envois.values().stream().anyMatch(existant -> existant.locataire().equals(envoi.locataire())
                && existant.objet().type() == envoi.objet().type() && existant.objet().fait().equals(envoi.objet().fait()));
        if (dejaProgramme) {
            return false;
        }
        envois.put(List.of(envoi.locataire(), envoi.id()), envoi);
        return true;
    }

    @Override
    public List<EnvoiComptable> reserver(LocataireId locataire, Instant maintenant, Duration bail, int limite) {
        List<EnvoiComptable> dus = envois.values().stream().filter(envoi -> envoi.locataire().equals(locataire) && envoi.estDu(maintenant))
                .sorted(Comparator.comparing((EnvoiComptable envoi) -> envoi.suivi().prochainEssai().orElseThrow())
                        .thenComparing(envoi -> envoi.id().valeur())).limit(limite).map(du -> du.differer(maintenant.plus(bail))).toList();
        dus.forEach(du -> envois.put(List.of(locataire, du.id()), du));
        return dus;
    }

    @Override
    public Optional<EnvoiComptable> charger(LocataireId locataire, EnvoiComptableId envoi) {
        return Optional.ofNullable(envois.get(List.of(locataire, envoi)));
    }

    @Override
    public void enregistrer(EnvoiComptable envoi) {
        envois.put(List.of(envoi.locataire(), envoi.id()), envoi);
    }

    @Override
    public void consigner(ChargementComptable chargement) {
        chargements.add(chargement);
    }

    @Override
    public FraicheurComptable fraicheur(LocataireId locataire) {
        return new FraicheurComptable(fin(locataire, ChargementComptable::estReussi), fin(locataire, chargement -> !chargement.estReussi()));
    }

    @Override
    public Optional<Instant> dernierSucces(LocataireId locataire, TypeChargement type) {
        return chargements.stream().filter(chargement -> chargement.locataire().equals(locataire) && chargement.estReussi()
                && chargement.deroulement().type() == type).map(chargement -> chargement.deroulement().debut()).max(Comparator.naturalOrder());
    }

    @Override
    public Optional<ConnecteurComptableVue> connecteur(LocataireId locataire) {
        return charger(locataire).map(connecteur -> vue(connecteur, sante(locataire), fraicheur(locataire)));
    }

    @Override
    public Page<CorrespondanceVue> correspondances(LocataireId locataire, Optional<TypeCorrespondance> type, Pagination pagination) {
        return page(duTenant(locataire).map(Map.Entry::getValue).filter(correspondance -> type.map(correspondance.type()::equals).orElse(true))
                .map(correspondance -> new CorrespondanceVue(correspondance.type().name(), correspondance.code().valeur(),
                        correspondance.interne()))
                .sorted(Comparator.comparing(CorrespondanceVue::type).thenComparing(CorrespondanceVue::code)).toList(), pagination);
    }

    @Override
    public Page<EnvoiComptableVue> envois(LocataireId locataire, Optional<EtatEnvoi> etat, Pagination pagination) {
        return page(envois.values().stream().filter(envoi -> envoi.locataire().equals(locataire))
                .filter(envoi -> etat.map(envoi.suivi().etat()::equals).orElse(true))
                .sorted(Comparator.comparing((EnvoiComptable envoi) -> envoi.suivi().programmeLe()).reversed()
                        .thenComparing(envoi -> envoi.id().valeur())).map(ComptabiliteMemoire::vue).toList(), pagination);
    }

    @Override
    public Page<ChargementComptableVue> chargements(LocataireId locataire, Pagination pagination) {
        return page(chargements.stream().filter(chargement -> chargement.locataire().equals(locataire))
                .sorted(Comparator.comparing((ChargementComptable chargement) -> chargement.deroulement().fin()).reversed()
                        .thenComparing(chargement -> chargement.id().valeur())).map(EchangesComptablesMappeur::chargement).toList(),
                pagination);
    }

    @Override
    public Optional<Page<LigneRejeteeVue>> rejets(LocataireId locataire, ChargementComptableId chargement, Pagination pagination) {
        return chargements.stream().filter(trouve -> trouve.locataire().equals(locataire) && trouve.id().equals(chargement)).findFirst()
                .map(trouve -> page(trouve.bilan().rejetees().stream().map(ligne -> new LigneRejeteeVue(ligne.rang(), ligne.reference(),
                        ligne.motif())).toList(), pagination));
    }

    private java.util.stream.Stream<Map.Entry<List<Object>, Correspondance>> duTenant(LocataireId locataire) {
        return correspondances.entrySet().stream().filter(entree -> entree.getKey().getFirst().equals(locataire));
    }

    private Optional<Instant> fin(LocataireId locataire, Predicate<ChargementComptable> issue) {
        return chargements.stream().filter(chargement -> chargement.locataire().equals(locataire) && issue.test(chargement))
                .map(chargement -> chargement.deroulement().fin()).max(Comparator.naturalOrder());
    }

    private ConnecteurComptableVue vue(ConnecteurComptable connecteur, SanteConnecteur sante, FraicheurComptable fraicheur) {
        ConnecteurComptable.Parametres parametres = connecteur.parametres();
        Map<TypeChargement, Instant> prevus = prochains.getOrDefault(connecteur.locataire(), Map.of());
        return new ConnecteurComptableVue(new ConnecteurComptableVue.ReglageComptableVue(parametres.protocole().code(),
                parametres.acces().adresse().map(AdresseConnecteur::valeur), parametres.acces().jeton().map(AdresseConnecteur::valeur),
                parametres.acces().secret().map(ReferenceSecret::nom), parametres.capacites().stream().map(CapaciteComptable::name).sorted()
                .toList(), new ConnecteurComptableVue.CadencesVue(parametres.cadences().budgets().heures(),
                parametres.cadences().factures().heures()), parametres.actif()), new ConnecteurComptableVue.SanteComptableVue(
                sante.dernierSucces(), sante.dernierEchec().map(SanteConnecteur.Echec::le), sante.dernierEchec().map(SanteConnecteur.Echec::code),
                sante.echecsConsecutifs(), sante.ouvertJusqua()), new ConnecteurComptableVue.ProchainsChargementsVue(
                Optional.ofNullable(prevus.get(TypeChargement.BUDGETS)), Optional.ofNullable(prevus.get(TypeChargement.FACTURES)),
                Optional.ofNullable(prevus.get(TypeChargement.PAIEMENTS))), new FraicheurComptableVue(parametres.actif(),
                fraicheur.dernierSucces(), fraicheur.dernierEchec(), fraicheur.estEnRetard()), connecteur.revision().version().numero());
    }

    private static EnvoiComptableVue vue(EnvoiComptable envoi) {
        return new EnvoiComptableVue(envoi.id().valeur(), envoi.objet().type().name(), envoi.objet().fait(), envoi.objet().reference(),
                new EnvoiComptableVue.SuiviEnvoiVue(envoi.suivi().etat().name(), envoi.suivi().essais(), envoi.suivi().prochainEssai(),
                        envoi.suivi().dernierCode(), envoi.suivi().programmeLe(), envoi.suivi().envoyeLe()));
    }

    private static <T> Page<T> page(List<T> tous, Pagination pagination) {
        return new Page<>(tous.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(),
                pagination.taille(), tous.size());
    }
}
