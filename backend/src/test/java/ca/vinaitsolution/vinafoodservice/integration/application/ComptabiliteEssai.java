package ca.vinaitsolution.vinafoodservice.integration.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.application.port.DenreesComptables;
import ca.vinaitsolution.vinafoodservice.integration.application.port.FournisseursConnectables;
import ca.vinaitsolution.vinafoodservice.integration.application.port.SitesComptables;
import ca.vinaitsolution.vinafoodservice.integration.application.service.ExpeditionComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.service.ImportComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PasserellesComptables;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.service.SuiviComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FournisseurConnectableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ObjetInterneVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ListeHotesAutorises;
import ca.vinaitsolution.vinafoodservice.integration.domaine.politique.PolitiqueResilience;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CapaciteComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeExterne;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Correspondance;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeCorrespondance;
import ca.vinaitsolution.vinafoodservice.integration.doublure.CibleComptableEssai;
import ca.vinaitsolution.vinafoodservice.integration.doublure.ComptabiliteFabrique;
import ca.vinaitsolution.vinafoodservice.integration.doublure.ComptabiliteMemoire;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesFabrique;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesMemoire;
import ca.vinaitsolution.vinafoodservice.integration.doublure.PasserelleComptableEssai;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Assemblage d'essai des échanges comptables (VF-27) : doublures en mémoire, stratégie programmable, cible qui consigne, portée
 * réglable, un site et un fournisseur connus du tenant.
 */
final class ComptabiliteEssai {

    static final Pagination PREMIERE = new Pagination(1, 20);
    static final String PROTOCOLE = "sap-btp-odata";

    final ComptabiliteMemoire memoire = new ComptabiliteMemoire();
    final EchangesMemoire hotes = new EchangesMemoire();
    final HorlogeReglable horloge = new HorlogeReglable(EchangesFabrique.LE);
    final PasserelleComptableEssai strategie = new PasserelleComptableEssai(PROTOCOLE, true);
    final PasserelleComptableEssai fictive = new PasserelleComptableEssai("demonstration", false);
    final PasserellesComptables passerelles = new PasserellesComptables(List.of(strategie, fictive));
    final CibleComptableEssai cible = new CibleComptableEssai();
    final LocataireId locataire = EchangesFabrique.locataire();
    final UUID site = UUID.randomUUID();
    final UUID fournisseur = UUID.randomUUID();
    final UUID denree = UUID.randomUUID();
    private final Map<String, Optional<Set<UUID>>> restrictions = new HashMap<>();

    /** La permission ne vaut que pour ces sites. */
    void restreindre(String permission, UUID... sites) {
        restrictions.put(permission, Optional.of(Set.of(sites)));
    }

    PorteeEchanges portee() {
        PorteeUtilisateur portee = permission -> restrictions.getOrDefault(permission, Optional.empty());
        return new PorteeEchanges(portee);
    }

    GenerateurIdentifiant identifiants() {
        return UUID::randomUUID;
    }

    /** Seule la denrée {@link #denree} est connue du catalogue du tenant. */
    DenreesComptables denrees() {
        return (tenant, interne) -> tenant.equals(locataire) && interne.id().equals(denree);
    }

    SitesComptables sites() {
        return tenant -> List.of(new ObjetInterneVue(site, "S-01", "Site fictif"));
    }

    FournisseursConnectables fournisseurs() {
        FournisseurConnectableVue vue = new FournisseurConnectableVue(fournisseur, "FRN-01", "Fournisseur fictif");
        return new FournisseursConnectables() {
            @Override
            public List<FournisseurConnectableVue> fournisseurs(LocataireId tenant) {
                return List.of(vue);
            }

            @Override
            public Optional<FournisseurConnectableVue> fournisseur(LocataireId tenant, FournisseurId id) {
                return Optional.of(vue).filter(trouve -> trouve.id().equals(id.valeur()));
            }
        };
    }

    void autoriserHote() {
        hotes.enregistrer(ListeHotesAutorises.vide(locataire).remplacer(ComptabiliteFabrique.hotes(), EchangesFabrique.modification(0)),
                VersionAgregat.INITIALE);
    }

    ConnecteurComptable regler(Set<CapaciteComptable> capacites, boolean actif) {
        ConnecteurComptable connecteur = ComptabiliteFabrique.connecteur(locataire, PROTOCOLE, capacites, actif);
        memoire.enregistrer(connecteur, VersionAgregat.INITIALE);
        return connecteur;
    }

    void correspondre(TypeCorrespondance type, String code, UUID interne) {
        memoire.definir(locataire, new Correspondance(type, new CodeExterne(code), interne));
    }

    SuiviComptable suivi() {
        return new SuiviComptable(memoire, horloge, PolitiqueResilience.PAR_DEFAUT);
    }

    ImportComptable importation() {
        return new ImportComptable(new ImportComptable.Sources(passerelles, memoire), cible, suivi(),
                new ImportComptable.Journal(memoire, identifiants(), horloge));
    }

    ExpeditionComptable expedition() {
        return new ExpeditionComptable(memoire, memoire, new ExpeditionComptable.Sources(passerelles, memoire),
                new ExpeditionComptable.Suivi(suivi(), horloge));
    }
}
