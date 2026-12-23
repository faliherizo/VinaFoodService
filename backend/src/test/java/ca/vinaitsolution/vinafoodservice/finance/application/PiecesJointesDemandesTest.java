package ca.vinaitsolution.vinafoodservice.finance.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresDemandes;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ControlePrixLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PiecesJointesDemandes;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PorteeControle;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.DemandeDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.DemandeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.FournisseurFactureVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.LigneDemandeeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresControleVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.DemandeIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionControlePrix;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Demande résolue pour ses pièces jointes (VF-41, ADR 0139) : un fournisseur rattaché ne voit pas un brouillon qui lui est destiné. */
class PiecesJointesDemandesTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final UUID FOURNISSEUR = UUID.randomUUID();
    private static final UUID SITE = UUID.randomUUID();

    private static PorteeUtilisateur fournisseurRattache() {
        return new PorteeUtilisateur() {
            @Override
            public Optional<Set<UUID>> installationsAutorisees(String permission) {
                return Optional.of(Set.of());
            }

            @Override
            public Optional<String> fournisseurRattache() {
                return Optional.of(FOURNISSEUR.toString());
            }

            @Override
            public boolean detient(String permission) {
                return true;
            }
        };
    }

    private static DemandeVue demande(EtatAjustement etat) {
        return new DemandeVue(UUID.randomUUID(), "AJ-1", NatureAjustement.CREDIT, etat,
                new DemandeVue.Destinataire(FOURNISSEUR, "Fournisseur", SITE), new DemandeVue.Facture(UUID.randomUUID(), "F-1"),
                new DemandeVue.Montant(BigDecimal.TEN, "CAD"), new DemandeVue.Preparation("acheteur-1", Instant.EPOCH), 0);
    }

    private static PiecesJointesDemandes contexte(DemandeVue demande) {
        ControlePrixLecture lecture = new ControlePrixLecture() {
            @Override
            public List<LigneDemandeeVue> lignesDemandees(LocataireId locataire, Set<FactureId> factures) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Page<DemandeVue> demandes(LocataireId locataire, CriteresDemandes criteres, Pagination pagination) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Optional<DemandeDetailVue> demande(LocataireId locataire, DemandeId id) {
                return Optional.of(new DemandeDetailVue(demande, "Écart de prix", List.of(),
                        new DemandeDetailVue.Actes(Optional.empty(), Optional.empty(), Optional.empty())));
            }

            @Override
            public Optional<ParametresControleVue> parametres(LocataireId locataire) {
                throw new UnsupportedOperationException();
            }

            @Override
            public List<FournisseurFactureVue> fournisseurs(LocataireId locataire) {
                throw new UnsupportedOperationException();
            }
        };
        return new PiecesJointesDemandes(lecture, null, null,
                new PiecesJointesDemandes.Services(new PorteeControle(fournisseurRattache()), null, null));
    }

    @Test
    void doitCacherAuFournisseurUnBrouillonQuiLuiEstDestine() {
        // Arrange
        DemandeVue brouillon = demande(EtatAjustement.BROUILLON);
        PiecesJointesDemandes contexte = contexte(brouillon);

        // Act & Assert
        assertThatExceptionOfType(DemandeIntrouvable.class)
                .isThrownBy(() -> contexte.demande(LOCATAIRE, brouillon.id(), PermissionControlePrix.LIRE));
    }

    @Test
    void doitMontrerAuFournisseurUneDemandeEmiseQuiLuiEstDestinee() {
        // Arrange
        DemandeVue emise = demande(EtatAjustement.EMISE);

        // Act
        DemandeVue lue = contexte(emise).demande(LOCATAIRE, emise.id(), PermissionControlePrix.LIRE);

        // Assert
        assertThat(lue).isEqualTo(emise);
    }
}
