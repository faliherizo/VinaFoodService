package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.critere.CriteresScim;
import ca.vinaitsolution.vinafoodservice.identite.application.port.FederationLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.port.ProvisionnementLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.EtatJetonScimVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.GroupeProvisionneVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.GroupeRolesVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.ProtectionAdministrationVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.UtilisateurProvisionneVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.GroupeProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ProtectionAdministrationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.GroupeProvisionneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentifiantExterneScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomUtilisateurScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Doublure des lectures de la fédération et du provisionnement (ADR 0111), sur les doublures d'écriture ; mêmes garanties que les
 * adaptateurs JdbcClient (suites de contrat) : tri sans égard à la casse, filtre d'égalité, tranche et total.
 */
public final class LecturesProvisionnementMemoire implements FederationLecture, ProvisionnementLecture {

    private final ProvisionnementMemoire provisionnement;
    private final ProtectionAdministrationRepository protections;
    private final UtilisateurRepository utilisateurs;

    public LecturesProvisionnementMemoire(ProvisionnementMemoire provisionnement, ProtectionAdministrationRepository protections,
                                         UtilisateurRepository utilisateurs) {
        this.provisionnement = provisionnement;
        this.protections = protections;
        this.utilisateurs = utilisateurs;
    }

    @Override
    public Optional<EtatJetonScimVue> jeton(LocataireId locataire) {
        return provisionnement.charger(locataire).map(jeton -> new EtatJetonScimVue(jeton.emisLe()));
    }

    @Override
    public Page<GroupeRolesVue> groupes(LocataireId locataire, Pagination pagination) {
        List<GroupeProvisionne> tries = groupesTries(locataire).toList();
        return new Page<>(tries.stream().skip(pagination.decalage()).limit(pagination.taille())
                .map(groupe -> new GroupeRolesVue(groupe.id().valeur(), groupe.description().nom().valeur(), groupe.membres().size(),
                        groupe.roles().stream().map(RoleId::valeur).sorted().toList())).toList(),
                pagination.page(), pagination.taille(), tries.size());
    }

    @Override
    public Optional<ProtectionAdministrationVue> protection(LocataireId locataire) {
        return protections.charger(locataire).map(protection -> new ProtectionAdministrationVue(protection.secondFacteurExige(),
                protection.preuve().valeur()));
    }

    @Override
    public Optional<UtilisateurProvisionneVue> utilisateur(LocataireId locataire, UtilisateurId utilisateur) {
        return provisionnement.comptesDu(locataire).stream().filter(compte -> compte.utilisateur().equals(utilisateur)).findFirst()
                .flatMap(compte -> vue(locataire, compte));
    }

    @Override
    public Page<UtilisateurProvisionneVue> utilisateurs(LocataireId locataire, CriteresScim criteres) {
        List<CompteProvisionne> retenus = provisionnement.comptesDu(locataire).stream()
                .filter(compte -> retenu(criteres, NomUtilisateurScim.CHAMP, compte.nomUtilisateur().valeur(),
                        Optional.of(compte.identifiantExterne().valeur())))
                .sorted(Comparator.comparing(compte -> compte.nomUtilisateur().valeur().toLowerCase(Locale.ROOT))).toList();
        return tranche(retenus, criteres, compte -> vue(locataire, compte).stream());
    }

    @Override
    public Optional<GroupeProvisionneVue> groupe(LocataireId locataire, GroupeProvisionneId groupe) {
        return provisionnement.groupesDu(locataire).stream().filter(trouve -> trouve.id().equals(groupe)).findFirst()
                .map(LecturesProvisionnementMemoire::vue);
    }

    @Override
    public Page<GroupeProvisionneVue> groupes(LocataireId locataire, CriteresScim criteres) {
        List<GroupeProvisionne> retenus = groupesTries(locataire).filter(groupe -> retenu(criteres, NomGroupe.CHAMP,
                groupe.description().nom().valeur(), groupe.description().identifiantExterne().map(IdentifiantExterneScim::valeur)))
                .toList();
        return tranche(retenus, criteres, groupe -> Stream.of(vue(groupe)));
    }

    private Stream<GroupeProvisionne> groupesTries(LocataireId locataire) {
        return provisionnement.groupesDu(locataire).stream()
                .sorted(Comparator.comparing(groupe -> groupe.description().nom().valeur().toLowerCase(Locale.ROOT)));
    }

    private static boolean retenu(CriteresScim criteres, String attributNom, String nom, Optional<String> externe) {
        return criteres.filtre().map(egalite -> egalite.attribut().equals(attributNom) ? egalite.valeur().equalsIgnoreCase(nom)
                : externe.filter(egalite.valeur()::equals).isPresent()).orElse(true);
    }

    private static <T, V> Page<V> tranche(List<T> retenus, CriteresScim criteres, Function<T, Stream<V>> vue) {
        return new Page<>(retenus.stream().skip(criteres.decalage()).limit(criteres.nombre()).flatMap(vue).toList(), criteres.debut(),
                criteres.nombre(), retenus.size());
    }

    private Optional<UtilisateurProvisionneVue> vue(LocataireId locataire, CompteProvisionne compte) {
        return utilisateurs.charger(locataire, compte.utilisateur()).map(utilisateur -> new UtilisateurProvisionneVue(
                compte.utilisateur().valeur(), compte.nomUtilisateur().valeur(), utilisateur.identite().nom().valeur(),
                compte.identifiantExterne().valeur(), utilisateur.estActif()));
    }

    private static GroupeProvisionneVue vue(GroupeProvisionne groupe) {
        return new GroupeProvisionneVue(groupe.id().valeur(), groupe.description().nom().valeur(),
                groupe.description().identifiantExterne().map(IdentifiantExterneScim::valeur),
                groupe.membres().stream().map(UtilisateurId::valeur).sorted().toList());
    }
}
