package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.CodesLocataires;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ConclureAuthentificationCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.OuvrirSessionAnnuaireCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AuthentificationAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.application.port.HachageMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.application.port.JournalAcces;
import ca.vinaitsolution.vinafoodservice.identite.application.port.UniteDeTravail;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.IssueConnexionVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.PersonneAnnuaireVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.DefiSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.ConnexionRefusee;
import ca.vinaitsolution.vinafoodservice.identite.domaine.politique.PolitiqueRolesParGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AttributionAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CorrespondanceGroupeRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EvenementAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MethodeAuthentification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Connexion par l'annuaire Active Directory de l'organisme (DV-4.3, DV-4.4, EF-30, EF-31, ADR 0045), sur la chaîne de la connexion
 * locale : même refus unique, même délai progressif par compte, même conclusion (session ou second facteur). Tenant, annuaire,
 * utilisateur inscrit et délai sont vérifiés AVANT toute liaison à son nom : sinon, l'annuaire du tenant est seulement sondé par le
 * compte de service (aucun verrouillage AD d'un tiers), puis vérification factice et refus. La panne se décide ainsi avant de savoir si
 * l'identifiant désigne quelqu'un : inconnu ou inscrit, la même 503 (anti-énumération, ADR 0045).
 * La liaison (bornée par ses propres permis) se fait hors transaction ; l'unité de travail relit le compte verrouillé et consigne
 * l'issue. Les groupes sont lus à chaque connexion : les attributions « annuaire » sont remplacées par les rôles des groupes présents ;
 * aucun groupe correspondant, aucun accès. Une panne de l'annuaire (503) n'est jamais comptée comme un échec de la personne.
 */
public class OuvrirSessionAnnuaireGestionnaire {

    static final String ROLES_RETIRES = "rôles retirés : ";

    private final Donnees donnees;
    private final Services services;

    /** Paramètres d'annuaire, utilisateurs, comptes d'annuaire, correspondances et attributions du tenant. */
    public record Donnees(ParametresAnnuaireRepository parametres, UtilisateurRepository utilisateurs, CompteAnnuaireRepository comptes,
                          CorrespondanceGroupeRepository correspondances, AttributionAnnuaireRepository attributions) {
    }

    /** Codes d'organisation, liaison LDAPS, hachage factice, conclusion commune, journal, unité de travail et horloge. */
    public record Services(CodesLocataires codes, AuthentificationAnnuaire annuaire, HachageMotDePasse hachage,
                           ConclureAuthentificationGestionnaire conclusion, JournalAcces journal, UniteDeTravail unite, Horloge horloge) {
    }

    /** Ce que l'unité de travail a consigné : le compte si l'accès est accordé, et les rôles retirés par l'annuaire. */
    private record Issue(Optional<CompteAnnuaire> compte, Set<RoleId> retires) {
    }

    /** Ce qui a été vérifié avant la liaison. */
    private record Candidat(LocataireId locataire, Utilisateur utilisateur, ParametresAnnuaire.Configuration configuration) {
    }

    /** Annuaire actif d'un tenant connu. */
    private record AnnuaireActif(LocataireId locataire, ParametresAnnuaire.Configuration configuration) {
    }

    public OuvrirSessionAnnuaireGestionnaire(Donnees donnees, Services services) {
        this.donnees = donnees;
        this.services = services;
    }

    public IssueConnexionVue traiter(OuvrirSessionAnnuaireCommande commande) {
        Instant maintenant = services.horloge().maintenant();
        Optional<LocataireId> locataire = services.codes().actifParCode(commande.organisation().valeur());
        Optional<AnnuaireActif> annuaire = locataire.flatMap(tenant -> donnees.parametres().charger(tenant).active()
                .map(configuration -> new AnnuaireActif(tenant, configuration)));
        Optional<Candidat> candidat = annuaire.flatMap(actif -> candidat(actif, commande, maintenant));
        if (candidat.isEmpty()) {
            annuaire.ifPresent(actif -> services.annuaire().verifierDisponibilite(actif.locataire(), actif.configuration()));
            services.hachage().verifierFactice(commande.motDePasse());
            locataire.ifPresent(tenant -> refuser(tenant, commande, false));
            throw new ConnexionRefusee();
        }
        Candidat verifie = candidat.get();
        Optional<PersonneAnnuaireVue> personne = services.annuaire().authentifier(verifie.locataire(), verifie.configuration(),
                commande.identifiant(), commande.motDePasse());
        Optional<Set<RoleId>> roles = personne.map(trouvee -> PolitiqueRolesParGroupe.roles(
                donnees.correspondances().correspondances(verifie.locataire()), trouvee.groupes()));
        Issue issue = services.unite().executer(() -> consigner(verifie, roles));
        if (!issue.retires().isEmpty()) {
            journaliserRetrait(verifie.locataire(), commande, issue.retires());
        }
        CompteAnnuaire compte = issue.compte().orElseThrow(() -> {
            refuser(verifie.locataire(), commande, true);
            return new ConnexionRefusee();
        });
        return services.conclusion().traiter(new ConclureAuthentificationCommande(compte.locataire(), commande.identifiant(),
                new DefiSecondFacteur.Porteur(compte.utilisateur(), MethodeAuthentification.ANNUAIRE, compte.etat().generation()),
                commande.origine()));
    }

    /** Utilisateur actif de cet identifiant, compte hors délai d'attente ; sinon rien (aucune liaison à son nom). */
    private Optional<Candidat> candidat(AnnuaireActif annuaire, OuvrirSessionAnnuaireCommande commande, Instant maintenant) {
        LocataireId locataire = annuaire.locataire();
        return donnees.utilisateurs().parSujet(locataire, commande.identifiant()).filter(Utilisateur::estActif)
                .filter(utilisateur -> donnees.comptes().charger(locataire, utilisateur.id())
                        .filter(compte -> compte.estEnAttente(maintenant)).isEmpty())
                .map(utilisateur -> new Candidat(locataire, utilisateur, annuaire.configuration()));
    }

    /**
     * Sous le verrou du compte : mot de passe refusé = échec compté ; accepté = rôles « annuaire » remplacés, puis accès seulement si au
     * moins un groupe correspond. Un délai imposé entre-temps par un essai concurrent l'emporte (refus non compté).
     */
    private Issue consigner(Candidat candidat, Optional<Set<RoleId>> roles) {
        Instant maintenant = services.horloge().maintenant();
        Optional<CompteAnnuaire> existant = donnees.comptes().chargerPourModification(candidat.locataire(), candidat.utilisateur().id());
        if (existant.filter(compte -> compte.estEnAttente(maintenant)).isPresent()) {
            return new Issue(Optional.empty(), Set.of());
        }
        CompteAnnuaire compte = existant.orElseGet(() -> CompteAnnuaire.ouvrir(candidat.utilisateur()));
        if (roles.isEmpty()) {
            compte.enregistrerEchec(maintenant);
            donnees.comptes().enregistrer(compte);
            return new Issue(Optional.empty(), Set.of());
        }
        Set<RoleId> retires = donnees.attributions().remplacer(candidat.locataire(), candidat.utilisateur().id(), roles.get());
        if (roles.get().isEmpty()) {
            return new Issue(Optional.empty(), retires);
        }
        compte.enregistrerSucces(maintenant);
        donnees.comptes().enregistrer(compte);
        return new Issue(Optional.of(compte), retires);
    }

    private void journaliserRetrait(LocataireId locataire, OuvrirSessionAnnuaireCommande commande, Set<RoleId> retires) {
        String roles = retires.stream().map(role -> role.valeur().toString()).sorted().collect(Collectors.joining(", "));
        services.journal().consigner(new EvenementAcces(locataire, EvenementAcces.Nature.ROLES_RETIRES_PAR_ANNUAIRE,
                Optional.of(commande.identifiant()), Optional.of(MethodeAuthentification.ANNUAIRE), commande.origine(),
                ROLES_RETIRES + roles));
    }

    private void refuser(LocataireId locataire, OuvrirSessionAnnuaireCommande commande, boolean estCompteConnu) {
        services.journal().consigner(new EvenementAcces(locataire, EvenementAcces.Nature.CONNEXION_REFUSEE,
                Optional.of(commande.identifiant()).filter(identifiant -> estCompteConnu), Optional.of(MethodeAuthentification.ANNUAIRE),
                commande.origine(), ""));
    }
}
