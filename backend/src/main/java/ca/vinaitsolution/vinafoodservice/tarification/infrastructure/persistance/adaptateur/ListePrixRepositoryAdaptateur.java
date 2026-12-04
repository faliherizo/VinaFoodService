package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.LignePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ListePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ListePrixIntrouvable;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ListePrixRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ListePrixId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.StatutLigne;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot.ErreurLignePrixDepot;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot.LignePrixDepot;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot.ListePrixDepot;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.ErreurLignePrixJpa;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.LignePrixJpa;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.ListePrixJpa;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.PrixJpa;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.mappeur.ListePrixPersistanceMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Listes de prix en Spring Data JPA / Hibernate (ADR 0009), dans la portée du tenant. Les prix sont en ajout seul (ADR 0112) : ils
 * s'insèrent dans la transaction qui applique leur ligne — au chargement pour une ligne appliquée, à l'examen pour une ligne
 * acceptée — et ne sont jamais modifiés. La mise à jour est conditionnelle (ADR 0040) : la liste est relue verrouillée
 * ({@code SELECT … FOR UPDATE}) et sa version comparée à la version lue. Chaque table est écrite après celle qu'elle référence.
 */
@Repository
public class ListePrixRepositoryAdaptateur implements ListePrixRepository {

    private final Depots depots;
    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final GenerateurIdentifiant identifiants;

    /** Dépôts de la liste, de ses lignes et de leurs erreurs. */
    public record Depots(ListePrixDepot listes, LignePrixDepot lignes, ErreurLignePrixDepot erreurs) {
    }

    public ListePrixRepositoryAdaptateur(Depots depots, EntityManager entites, PorteeLocataire portee,
                                         GenerateurIdentifiant identifiants) {
        this.depots = depots;
        this.entites = entites;
        this.portee = portee;
        this.identifiants = identifiants;
    }

    @Override
    @Transactional
    public void ajouter(ListePrix liste) {
        portee.appliquer(liste.entete().locataire());
        entites.persist(ListePrixPersistanceMappeur.enregistrement(liste));
        entites.flush();
        liste.lignes().forEach(ligne -> entites.persist(ListePrixPersistanceMappeur.ligne(liste, ligne)));
        entites.flush();
        liste.lignes().forEach(ligne -> ListePrixPersistanceMappeur.erreurs(liste, ligne).forEach(entites::persist));
        PrixJpa.Origine origine = new PrixJpa.Origine(liste.entete().id().valeur(), 0, liste.entete().chargement().auteur().sujet(),
                liste.entete().chargement().le());
        liste.lignes().stream().filter(ligne -> ligne.statut() == StatutLigne.APPLIQUEE)
                .forEach(ligne -> ajouterPrix(liste, ligne, origine));
        entites.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ListePrix> charger(LocataireId locataire, ListePrixId liste) {
        portee.appliquer(locataire);
        return depots.listes().findByLocataireIdAndId(locataire.valeur(), liste.valeur()).map(this::reconstituer);
    }

    @Override
    @Transactional
    public void mettreAJour(ListePrix liste, VersionAgregat versionLue) {
        portee.appliquer(liste.entete().locataire());
        ListePrixJpa courante = depots.listes().findByLocataireIdAndId(liste.entete().locataire().valeur(),
                liste.entete().id().valeur()).orElseThrow(ListePrixIntrouvable::new);
        entites.refresh(courante, LockModeType.PESSIMISTIC_WRITE);
        if (courante.suivi().version() != versionLue.numero()) {
            throw reconstituer(courante).revision().concurrente();
        }
        liste.lignes().stream().filter(ligne -> ligne.examen().isPresent()).forEach(ligne -> examiner(liste, ligne));
        courante.examiner(ListePrixPersistanceMappeur.etat(liste), ListePrixPersistanceMappeur.suivi(liste));
        entites.flush();
    }

    /** Écrit la décision d'une ligne examinée depuis la dernière lecture ; une ligne acceptée ajoute alors son prix. */
    private void examiner(ListePrix liste, LignePrix ligne) {
        LignePrixJpa enregistree = entites.find(LignePrixJpa.class, new LignePrixJpa.Cle(liste.entete().locataire().valeur(),
                liste.entete().id().valeur(), ligne.numero()));
        if (enregistree.statut().equals(ligne.statut().name())) {
            return;
        }
        LignePrixJpa.Examen examen = ListePrixPersistanceMappeur.examen(ligne).orElseThrow();
        enregistree.examiner(ligne.statut().name(), examen);
        if (ligne.statut().ajouteSonPrix()) {
            ajouterPrix(liste, ligne, new PrixJpa.Origine(liste.entete().id().valeur(), 0, examen.par(), examen.le()));
        }
    }

    private void ajouterPrix(ListePrix liste, LignePrix ligne, PrixJpa.Origine origine) {
        PrixJpa.Origine deLaLigne = new PrixJpa.Origine(origine.listeId(), ligne.numero(), origine.par(), origine.le());
        entites.persist(ListePrixPersistanceMappeur.prix(liste, ligne, identifiants.nouveau(), deLaLigne));
    }

    private ListePrix reconstituer(ListePrixJpa liste) {
        List<LignePrixJpa> lignes = depots.lignes().findByLocataireIdAndListeIdOrderByNumero(liste.locataireId(), liste.id());
        var erreurs = depots.erreurs().findByLocataireIdAndListeIdOrderByNumeroAscRangAsc(liste.locataireId(), liste.id()).stream()
                .collect(Collectors.groupingBy(ErreurLignePrixJpa::numero));
        return ListePrixPersistanceMappeur.liste(liste, lignes, erreurs);
    }
}
