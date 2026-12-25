package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.application.critere.CriteresAvis;
import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.port.EchangeLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisResumeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ConnecteurVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EchangeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EnvoiBonVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.AvisLivraison;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiBon;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ListeHotesAutorises;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.AvisLivraisonRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EchangeRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiBonRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ListeHotesAutorisesRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AdresseConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AvisLivraisonId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CommandeRattachee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Echange;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiBonId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceBon;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EtatEnvoi;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NumeroAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ResultatEchange;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.SanteConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEchange;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/** Doublure en mémoire des dépôts et lectures des échanges fournisseurs (VF-28), soumise aux mêmes contrats que PostgreSQL. */
public class EchangesMemoire implements ConnecteurRepository, ListeHotesAutorisesRepository, ConnecteurLecture, EnvoiBonRepository,
        AvisLivraisonRepository, EchangeRepository, EchangeLecture {

    private final Map<List<Object>, Connecteur> connecteurs = new LinkedHashMap<>();
    private final Map<List<Object>, SanteConnecteur> santes = new LinkedHashMap<>();
    private final Map<LocataireId, ListeHotesAutorises> hotes = new LinkedHashMap<>();
    private final Map<List<Object>, EnvoiBon> envois = new LinkedHashMap<>();
    private final Map<List<Object>, AvisLivraison> avis = new LinkedHashMap<>();
    private final List<Consigne> journal = new ArrayList<>();

    private record Consigne(UUID id, LocataireId locataire, Echange echange) {
    }

    @Override
    public Optional<Connecteur> charger(LocataireId locataire, FournisseurId fournisseur) {
        return Optional.ofNullable(connecteurs.get(List.of(locataire, fournisseur)));
    }

    @Override
    public void enregistrer(Connecteur connecteur, VersionAgregat versionLue) {
        List<Object> cle = List.of(connecteur.locataire(), connecteur.fournisseur());
        exigerVersion(Optional.ofNullable(connecteurs.get(cle)).map(Connecteur::revision), versionLue);
        connecteurs.put(cle, connecteur);
    }

    @Override
    public SanteConnecteur sante(LocataireId locataire, FournisseurId fournisseur) {
        return santes.getOrDefault(List.of(locataire, fournisseur), SanteConnecteur.NEUVE);
    }

    @Override
    public void noterSante(LocataireId locataire, FournisseurId fournisseur, SanteConnecteur sante) {
        santes.put(List.of(locataire, fournisseur), sante);
    }

    @Override
    public List<Connecteur> reserverTirages(LocataireId locataire, Instant maintenant, Duration bail, int limite) {
        List<Connecteur> dus = connecteurs.values().stream().filter(connecteur -> connecteur.locataire().equals(locataire))
                .filter(connecteur -> connecteur.assure(Capacite.PRIX) && connecteur.parametres().frequence().heures() > 0)
                .filter(connecteur -> sante(locataire, connecteur.fournisseur()).prochainTirage()
                        .filter(tirage -> tirage.isAfter(maintenant)).isEmpty())
                .sorted(Comparator.comparing(connecteur -> connecteur.fournisseur().valeur())).limit(limite).toList();
        dus.forEach(du -> noterSante(locataire, du.fournisseur(), sante(locataire, du.fournisseur())
                .programmer(Optional.of(maintenant.plus(bail)))));
        return dus;
    }

    @Override
    public ListeHotesAutorises charger(LocataireId locataire) {
        return hotes.getOrDefault(locataire, ListeHotesAutorises.vide(locataire));
    }

    @Override
    public void enregistrer(ListeHotesAutorises liste, VersionAgregat versionLue) {
        exigerVersion(Optional.ofNullable(hotes.get(liste.locataire())).map(ListeHotesAutorises::revision), versionLue);
        hotes.put(liste.locataire(), liste);
    }

    @Override
    public Page<ConnecteurVue> connecteurs(LocataireId locataire, Pagination pagination) {
        return page(connecteurs.values().stream().filter(connecteur -> connecteur.locataire().equals(locataire))
                .sorted(Comparator.comparing((Connecteur connecteur) -> connecteur.revision().le()).reversed()
                        .thenComparing(connecteur -> connecteur.fournisseur().valeur())).map(this::vue).toList(), pagination);
    }

    @Override
    public Optional<ConnecteurVue> connecteur(LocataireId locataire, FournisseurId fournisseur) {
        return charger(locataire, fournisseur).map(this::vue);
    }

    @Override
    public boolean programmer(EnvoiBon envoi) {
        if (charger(envoi.locataire(), new ReferenceBon(envoi.destination().commande(), envoi.destination().avenant())).isPresent()) {
            return false;
        }
        envois.put(List.of(envoi.locataire(), envoi.id()), envoi);
        return true;
    }

    @Override
    public List<EnvoiBon> reserver(LocataireId locataire, Instant maintenant, Duration bail, int limite) {
        List<EnvoiBon> dus = envois.values().stream().filter(envoi -> envoi.locataire().equals(locataire) && envoi.estDu(maintenant))
                .sorted(Comparator.comparing((EnvoiBon envoi) -> envoi.suivi().prochainEssai().orElseThrow())
                        .thenComparing(envoi -> envoi.id().valeur())).limit(limite).map(du -> du.differer(maintenant.plus(bail))).toList();
        dus.forEach(du -> envois.put(List.of(locataire, du.id()), du));
        return dus;
    }

    @Override
    public Optional<EnvoiBon> charger(LocataireId locataire, EnvoiBonId envoi) {
        return Optional.ofNullable(envois.get(List.of(locataire, envoi)));
    }

    @Override
    public Optional<EnvoiBon> charger(LocataireId locataire, ReferenceBon bon) {
        return envois.values().stream().filter(envoi -> envoi.locataire().equals(locataire)
                && envoi.destination().commande().equals(bon.commande()) && envoi.destination().avenant() == bon.avenant()).findFirst();
    }

    @Override
    public void enregistrer(EnvoiBon envoi) {
        envois.put(List.of(envoi.locataire(), envoi.id()), envoi);
    }

    @Override
    public boolean ajouter(AvisLivraison nouveau) {
        if (parNumero(nouveau.locataire(), nouveau.rattachement().fournisseur(), nouveau.contenu().numero()).isPresent()) {
            return false;
        }
        avis.put(List.of(nouveau.locataire(), nouveau.id()), nouveau);
        return true;
    }

    @Override
    public Optional<AvisLivraison> charger(LocataireId locataire, AvisLivraisonId id) {
        return Optional.ofNullable(avis.get(List.of(locataire, id)));
    }

    @Override
    public Optional<AvisLivraison> dernierPourCommande(LocataireId locataire, CommandeRattachee commande) {
        return avis.values().stream().filter(existant -> existant.locataire().equals(locataire)
                        && existant.rattachement().commande().equals(commande.valeur()))
                .max(Comparator.comparing(AvisLivraison::recuLe).thenComparing(existant -> existant.id().valeur()));
    }

    @Override
    public Optional<AvisLivraison> parNumero(LocataireId locataire, FournisseurId fournisseur, NumeroAvis numero) {
        return avis.values().stream().filter(existant -> existant.locataire().equals(locataire)
                && existant.rattachement().fournisseur().equals(fournisseur) && existant.contenu().numero().equals(numero)).findFirst();
    }

    @Override
    public void consigner(LocataireId locataire, Echange echange) {
        journal.add(new Consigne(UUID.randomUUID(), locataire, echange));
    }

    @Override
    public Page<EchangeVue> echanges(LocataireId locataire, Optional<FournisseurId> fournisseur, Pagination pagination) {
        return page(journal.stream().filter(consigne -> consigne.locataire().equals(locataire))
                .filter(consigne -> fournisseur.map(consigne.echange().fournisseur()::equals).orElse(true))
                .sorted(Comparator.comparing((Consigne consigne) -> consigne.echange().nature().le()).reversed()
                        .thenComparing(Consigne::id)).map(EchangesMemoire::vue).toList(), pagination);
    }

    @Override
    public Page<EnvoiBonVue> envois(LocataireId locataire, Optional<EtatEnvoi> etat, Pagination pagination) {
        return page(envois.values().stream().filter(envoi -> envoi.locataire().equals(locataire))
                .filter(envoi -> etat.map(envoi.suivi().etat()::equals).orElse(true))
                .sorted(Comparator.comparing((EnvoiBon envoi) -> envoi.suivi().programmeLe()).reversed()
                        .thenComparing(envoi -> envoi.id().valeur())).map(EchangesMemoire::vue).toList(), pagination);
    }

    @Override
    public Page<AvisResumeVue> avis(LocataireId locataire, CriteresAvis criteres, Pagination pagination) {
        Predicate<AvisLivraison> filtre = existant -> existant.locataire().equals(locataire)
                && criteres.numeroCommande().map(existant.contenu().numeroCommande()::equals).orElse(true)
                && criteres.sites().map(sites -> sites.contains(existant.rattachement().site())).orElse(true);
        return page(avis.values().stream().filter(filtre).sorted(Comparator.comparing(AvisLivraison::recuLe).reversed()
                .thenComparing(existant -> existant.id().valeur())).map(EchangesMemoire::vue).toList(), pagination);
    }

    public List<Echange> journal() {
        return journal.stream().map(Consigne::echange).toList();
    }

    private ConnecteurVue vue(Connecteur connecteur) {
        SanteConnecteur sante = sante(connecteur.locataire(), connecteur.fournisseur());
        int quarantaine = journal.stream().filter(consigne -> consigne.locataire().equals(connecteur.locataire()))
                .map(Consigne::echange).filter(echange -> echange.fournisseur().equals(connecteur.fournisseur())
                        && echange.nature().type() == TypeEchange.PRIX && echange.nature().resultat() == ResultatEchange.SUCCES)
                .max(Comparator.comparing(echange -> echange.nature().le())).map(echange -> echange.resume().quarantaine()).orElse(0);
        Connecteur.Parametres parametres = connecteur.parametres();
        return new ConnecteurVue(connecteur.fournisseur().valeur(), new ConnecteurVue.Reglage(parametres.protocole().code(),
                parametres.adresse().map(AdresseConnecteur::valeur), parametres.secret().map(ReferenceSecret::nom),
                parametres.capacites().stream().map(Capacite::name).sorted().toList(), parametres.frequence().heures(),
                parametres.actif()), new ConnecteurVue.Sante(sante.dernierSucces(), sante.dernierEchec().map(SanteConnecteur.Echec::le),
                sante.dernierEchec().map(SanteConnecteur.Echec::code), sante.echecsConsecutifs(), sante.ouvertJusqua(),
                sante.prochainTirage(), quarantaine), connecteur.revision().version().numero());
    }

    private static EchangeVue vue(Consigne consigne) {
        Echange echange = consigne.echange();
        return new EchangeVue(consigne.id(), echange.fournisseur().valeur(), echange.nature().type().name(),
                echange.nature().resultat().name(), echange.nature().le(), echange.nature().duree().toMillis(), echange.resume().volume(),
                echange.resume().quarantaine(), echange.resume().code(), echange.resume().reference());
    }

    private static EnvoiBonVue vue(EnvoiBon envoi) {
        EnvoiBon.Suivi suivi = envoi.suivi();
        return new EnvoiBonVue(envoi.id().valeur(), envoi.destination().fournisseur().valeur(), envoi.destination().commande(),
                envoi.destination().numeroCommande(), new EnvoiBonVue.Suivi(suivi.etat().name(), suivi.essais(), suivi.prochainEssai(),
                suivi.dernierCode(), suivi.programmeLe(), suivi.envoyeLe()));
    }

    private static AvisResumeVue vue(AvisLivraison existant) {
        AvisLivraison.Rattachement rattachement = existant.rattachement();
        return new AvisResumeVue(existant.id().valeur(), existant.contenu().numero().valeur(), rattachement.fournisseur().valeur(),
                new AvisResumeVue.Commande(rattachement.commande(), existant.contenu().numeroCommande(), rattachement.site()),
                existant.recuLe(), existant.contenu().lignes().size());
    }

    private static <T> Page<T> page(List<T> tous, Pagination pagination) {
        return new Page<>(tous.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(),
                pagination.taille(), tous.size());
    }

    private static void exigerVersion(Optional<Revision> courante, VersionAgregat versionLue) {
        if (courante.isEmpty() && versionLue.numero() == 0) {
            return;
        }
        Revision revision = courante.orElseThrow(() -> new ModificationConcurrente(Optional.empty(), Instant.EPOCH));
        if (!revision.version().equals(versionLue)) {
            throw new ModificationConcurrente(revision.auteur().map(Acteur::sujet), revision.le());
        }
    }
}
