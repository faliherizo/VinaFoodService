package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.diffusion.DiffusionEntreInstancesMemoire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AvisAlertesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.FluxAvisNonLus;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.AvisAlertesMemoire;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.FluxAvisNonLusContrat;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.RecepteurFluxMemoire;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.flux.adaptateur.FluxAvisNonLusAdaptateur;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Flux du compteur tenus par une instance (VF-77, ADR 0194) : contrat du port, puis la poussée sur signal (de cette instance ou d'une
 * autre), le rattrapage à la reprise de l'écoute, le battement (fin, tenant inactif) et les échecs du récepteur.
 */
class FluxAvisNonLusAdaptateurTest implements FluxAvisNonLusContrat {

    private static final LocataireId AUTRE = new LocataireId(UUID.randomUUID());

    private final AvisAlertesMemoire avis = new AvisAlertesMemoire();
    private final HorlogeReglable horloge = new HorlogeReglable(FIN.minus(Duration.ofMinutes(15)));
    private final Set<LocataireId> inactifs = new HashSet<>();
    private final AtomicInteger releves = new AtomicInteger();
    private final AtomicInteger comptes = new AtomicInteger();
    private final DiffusionEntreInstancesMemoire.Support support = new DiffusionEntreInstancesMemoire.Support();
    private final DiffusionEntreInstancesMemoire diffusion = new DiffusionEntreInstancesMemoire(support);
    private final FluxAvisNonLusAdaptateur instance = instance(diffusion, 5, 10);

    @Override
    public FluxAvisNonLus flux(int parPersonne, int parInstance) {
        return instance(new DiffusionEntreInstancesMemoire(support), parPersonne, parInstance);
    }

    @Override
    public void emettre(LocataireId locataire, String destinataire, int nombre) {
        avis.emettre(locataire, IntStream.range(0, nombre).mapToObj(rang -> new AvisAlerte(UUID.randomUUID(), destinataire,
                new AvisAlerte.Objet(UUID.randomUUID().toString(), TypeAlerte.SURPLUS, UUID.randomUUID()), horloge.maintenant(),
                Optional.empty())).toList());
    }

    @Test
    void doitPousserLeNouveauNombreQuandUnChangementEstSignale() {
        // Arrange
        RecepteurFluxMemoire recepteur = ouvrir(TENANT, "chef");
        emettre(TENANT, "chef", 2);

        // Act
        instance.signaler(TENANT, Set.of("chef"));

        // Assert
        assertThat(recepteur.nombres).containsExactly(0L, 2L);
    }

    @Test
    void doitPousserAChaqueFluxDeLaPersonneEnUnSeulCompte() {
        // Arrange
        RecepteurFluxMemoire premier = ouvrir(TENANT, "chef");
        RecepteurFluxMemoire second = ouvrir(TENANT, "chef");
        emettre(TENANT, "chef", 1);
        comptes.set(0);

        // Act
        instance.signaler(TENANT, Set.of("chef"));

        // Assert
        assertThat(List.of(premier.nombres, second.nombres)).containsOnly(List.of(0L, 1L));
        assertThat(comptes).hasValue(1);
    }

    @Test
    void doitPousserLeSignalDUneAutreInstance() {
        // Arrange
        FluxAvisNonLusAdaptateur emettrice = instance(new DiffusionEntreInstancesMemoire(support), 5, 10);
        RecepteurFluxMemoire recepteur = ouvrir(TENANT, "chef");
        emettre(TENANT, "chef", 3);

        // Act
        emettrice.signaler(TENANT, Set.of("chef"));

        // Assert
        assertThat(recepteur.nombres).containsExactly(0L, 3L);
    }

    @Test
    void doitNePousserQuALaPersonneSignaleeDansSonTenant() {
        // Arrange
        RecepteurFluxMemoire gerant = ouvrir(TENANT, "gerant");
        RecepteurFluxMemoire chefAilleurs = ouvrir(AUTRE, "chef");
        ouvrir(TENANT, "chef");

        // Act
        instance.signaler(TENANT, Set.of("chef"));

        // Assert
        assertThat(gerant.nombres).containsExactly(0L);
        assertThat(chefAilleurs.nombres).containsExactly(0L);
    }

    @Test
    void doitIgnorerSansCompterLeSignalDUnePersonneSansFluxIci() {
        // Arrange
        ouvrir(TENANT, "gerant");
        comptes.set(0);

        // Act
        instance.signaler(TENANT, Set.of("chef"));

        // Assert
        assertThat(comptes).hasValue(0);
    }

    @Test
    void doitPublierUnSignalParDestinataireSansNombreNiSujetEnClair() {
        // Arrange
        String attendu = TENANT.valeur() + " " + FluxAvisNonLusAdaptateur.empreinte(TENANT, "chef");

        // Act
        instance.signaler(TENANT, Set.of("chef"));

        // Assert
        assertThat(diffusion.publies).singleElement().satisfies(signal -> assertThat(signal).isEqualTo(attendu).doesNotContain("chef"));
    }

    @Test
    void doitDonnerAuMemeSujetUneEmpreinteDifferenteDansChaqueTenant() {
        // Act
        List<String> empreintes = List.of(FluxAvisNonLusAdaptateur.empreinte(TENANT, "chef"), FluxAvisNonLusAdaptateur.empreinte(AUTRE, "chef"),
                FluxAvisNonLusAdaptateur.empreinte(TENANT, "gerant"));

        // Assert
        assertThat(empreintes).doesNotHaveDuplicates().allSatisfy(empreinte -> assertThat(empreinte).hasSize(43).doesNotContain("chef"));
    }

    @Test
    void doitIgnorerUnSignalDontLEmpreinteNeDesignePersonneIci() {
        // Arrange
        RecepteurFluxMemoire recepteur = ouvrir(TENANT, "chef");

        // Act
        instance.recevoir(TENANT.valeur() + " chef");

        // Assert
        assertThat(recepteur.nombres).containsExactly(0L);
    }

    @Test
    void doitIgnorerUnSignalDontLeTenantEstIllisible() {
        // Arrange
        RecepteurFluxMemoire recepteur = ouvrir(TENANT, "chef");

        // Act
        instance.recevoir("pas-un-tenant chef");

        // Assert
        assertThat(recepteur.nombres).containsExactly(0L);
    }

    @Test
    void doitIgnorerUnSignalSansSeparateur() {
        // Arrange
        RecepteurFluxMemoire recepteur = ouvrir(TENANT, "chef");

        // Act
        instance.recevoir(TENANT.valeur().toString());

        // Assert
        assertThat(recepteur.nombres).containsExactly(0L);
    }

    @Test
    void doitRecompterChaqueFluxALaRepriseDeLEcoute() {
        // Arrange
        RecepteurFluxMemoire chef = ouvrir(TENANT, "chef");
        RecepteurFluxMemoire gerant = ouvrir(TENANT, "gerant");
        emettre(TENANT, "chef", 1);
        emettre(TENANT, "gerant", 2);

        // Act
        diffusion.retablir();

        // Assert
        assertThat(chef.nombres).containsExactly(0L, 1L);
        assertThat(gerant.nombres).containsExactly(0L, 2L);
    }

    @Test
    void doitFaireSigneAuxFluxEnCoursAuBattement() {
        // Arrange
        RecepteurFluxMemoire recepteur = ouvrir(TENANT, "chef");

        // Act
        instance.battre();

        // Assert
        assertThat(recepteur.battements).hasValue(1);
        assertThat(recepteur.termine).isFalse();
    }

    @Test
    void doitTerminerAuBattementLeFluxArriveASaFin() {
        // Arrange
        RecepteurFluxMemoire recepteur = ouvrir(TENANT, "chef");
        horloge.avancer(Duration.ofMinutes(15));

        // Act
        instance.battre();

        // Assert
        assertThat(recepteur.termine).isTrue();
        assertThat(recepteur.battements).hasValue(0);
        assertThat(instance.ouverts()).isZero();
    }

    @Test
    void doitTerminerAuBattementLesFluxDUnTenantQuiNEstPlusActif() {
        // Arrange
        RecepteurFluxMemoire suspendu = ouvrir(TENANT, "chef");
        RecepteurFluxMemoire actif = ouvrir(AUTRE, "chef");
        inactifs.add(TENANT);

        // Act
        instance.battre();

        // Assert
        assertThat(suspendu.termine).isTrue();
        assertThat(actif.termine).isFalse();
        assertThat(instance.ouverts()).isEqualTo(1);
    }

    @Test
    void doitReleverLeRegistreUneFoisParTenantEtParBattement() {
        // Arrange
        ouvrir(TENANT, "chef");
        ouvrir(TENANT, "gerant");
        ouvrir(AUTRE, "chef");

        // Act
        instance.battre();

        // Assert
        assertThat(releves).hasValue(2);
    }

    @Test
    void doitFermerSansBruitLeFluxDontLeClientEstPartiAvantLaFin() {
        // Arrange
        instance.ouvrir(TENANT, "chef", FIN, new RecepteurFluxMemoire(RecepteurFluxMemoire.Echec.FIN));
        horloge.avancer(Duration.ofMinutes(15));

        // Act
        instance.battre();

        // Assert
        assertThat(instance.ouverts()).isZero();
    }

    @Test
    void doitFermerLeFluxDontLeBattementEchoue() {
        // Arrange
        instance.ouvrir(TENANT, "chef", FIN, new RecepteurFluxMemoire(RecepteurFluxMemoire.Echec.BATTEMENT));

        // Act
        instance.battre();

        // Assert
        assertThat(instance.ouverts()).isZero();
    }

    @Test
    void doitFermerLeFluxDontLeClientNeRecoitPlusRien() {
        // Act
        instance.ouvrir(TENANT, "chef", FIN, new RecepteurFluxMemoire(RecepteurFluxMemoire.Echec.NOMBRE));

        // Assert
        assertThat(instance.ouverts()).isZero();
    }

    @Test
    void doitNeRienEnvoyerAUnFluxFerme() {
        // Arrange
        RecepteurFluxMemoire recepteur = new RecepteurFluxMemoire();
        instance.ouvrir(TENANT, "chef", FIN, recepteur).orElseThrow().fermer();
        emettre(TENANT, "chef", 1);

        // Act
        instance.signaler(TENANT, Set.of("chef"));

        // Assert
        assertThat(recepteur.nombres).containsExactly(0L);
    }

    @Test
    void doitNeRetirerQuUneFoisUnFluxFermeDeuxFois() {
        // Arrange
        ouvrir(TENANT, "chef");
        FluxAvisNonLus.Abonnement abonnement = instance.ouvrir(TENANT, "chef", FIN, new RecepteurFluxMemoire()).orElseThrow();
        abonnement.fermer();

        // Act
        abonnement.fermer();

        // Assert
        assertThat(instance.ouverts()).isEqualTo(1);
    }

    @Test
    void doitNeRienPousserAuFluxFermePendantLaPoussee() {
        // Arrange
        RecepteurFluxMemoire second = new RecepteurFluxMemoire();
        FermeLAutre premier = new FermeLAutre();
        instance.ouvrir(TENANT, "chef", FIN, premier);
        premier.autre = instance.ouvrir(TENANT, "chef", FIN, second).orElseThrow();
        emettre(TENANT, "chef", 1);

        // Act
        instance.signaler(TENANT, Set.of("chef"));

        // Assert
        assertThat(second.nombres).containsExactly(0L);
    }

    /** Récepteur qui ferme un autre flux de la même personne quand il reçoit un nombre : le client de cet autre onglet est parti. */
    private static final class FermeLAutre implements FluxAvisNonLus.Recepteur {

        private FluxAvisNonLus.Abonnement autre;

        @Override
        public void nonLus(long nombre) {
            Optional.ofNullable(autre).ifPresent(FluxAvisNonLus.Abonnement::fermer);
        }

        @Override
        public void battement() {
            // rien à faire
        }

        @Override
        public void terminer() {
            // rien à faire
        }
    }

    @Test
    void doitGarderLesAutresFluxDeLaPersonneQuandLUnSeFerme() {
        // Arrange
        RecepteurFluxMemoire restant = ouvrir(TENANT, "chef");
        instance.ouvrir(TENANT, "chef", FIN, new RecepteurFluxMemoire()).orElseThrow().fermer();
        emettre(TENANT, "chef", 1);

        // Act
        instance.signaler(TENANT, Set.of("chef"));

        // Assert
        assertThat(restant.nombres).containsExactly(0L, 1L);
        assertThat(instance.ouverts()).isEqualTo(1);
    }

    @Test
    void doitFermerLeFluxQuandLeCompteEchoueALOuverture() {
        // Arrange
        FluxAvisNonLusAdaptateur enPanne = new FluxAvisNonLusAdaptateur(new FluxAvisNonLusAdaptateur.Sources(new Comptes(avis) {
            @Override
            public long nonLus(LocataireId locataire, String destinataire) {
                throw new IllegalStateException("base indisponible");
            }
        }, registre(), horloge), diffusion, new FluxAvisNonLusAdaptateur.Limites(5, 10));

        // Act
        Throwable echec = catchThrowable(() -> enPanne.ouvrir(TENANT, "chef", FIN, new RecepteurFluxMemoire()));

        // Assert
        assertThat(echec).isInstanceOf(IllegalStateException.class);
        assertThat(enPanne.ouverts()).isZero();
    }

    @Test
    void doitRefuserUneLimiteParPersonneNonPositive() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new FluxAvisNonLusAdaptateur.Limites(0, 10));
    }

    @Test
    void doitRefuserUneLimiteParInstanceNonPositive() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new FluxAvisNonLusAdaptateur.Limites(5, 0));
    }

    private RecepteurFluxMemoire ouvrir(LocataireId locataire, String destinataire) {
        RecepteurFluxMemoire recepteur = new RecepteurFluxMemoire();
        instance.ouvrir(locataire, destinataire, FIN, recepteur).orElseThrow();
        return recepteur;
    }

    private FluxAvisNonLusAdaptateur instance(DiffusionEntreInstancesMemoire sa, int parPersonne, int parInstance) {
        FluxAvisNonLusAdaptateur flux = new FluxAvisNonLusAdaptateur(new FluxAvisNonLusAdaptateur.Sources(new Comptes(avis) {
            @Override
            public long nonLus(LocataireId locataire, String destinataire) {
                comptes.incrementAndGet();
                return super.nonLus(locataire, destinataire);
            }
        }, registre(), horloge), sa, new FluxAvisNonLusAdaptateur.Limites(parPersonne, parInstance));
        flux.ecouter();
        return flux;
    }

    /** Lecture des avis en mémoire, que chaque essai peut surcharger (compte des lectures, panne). */
    private static class Comptes implements AvisAlertesLecture {

        private final AvisAlertesMemoire avis;

        Comptes(AvisAlertesMemoire avis) {
            this.avis = avis;
        }

        @Override
        public Page<AvisAlerte> avis(LocataireId locataire, String destinataire, Pagination pagination) {
            return avis.avis(locataire, destinataire, pagination);
        }

        @Override
        public long nonLus(LocataireId locataire, String destinataire) {
            return avis.nonLus(locataire, destinataire);
        }

        @Override
        public Set<String> avisees(LocataireId locataire, String destinataire, Set<String> cles) {
            return avis.avisees(locataire, destinataire, cles);
        }
    }

    private RegistreLocataires registre() {
        return new RegistreLocataires() {
            @Override
            public boolean estActif(LocataireId locataire) {
                releves.incrementAndGet();
                return !inactifs.contains(locataire);
            }

            @Override
            public boolean estAdministrateurInitial(LocataireId locataire, String sujet) {
                return false;
            }
        };
    }
}
