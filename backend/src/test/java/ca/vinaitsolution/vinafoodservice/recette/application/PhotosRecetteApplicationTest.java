package ca.vinaitsolution.vinafoodservice.recette.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.AjouterPhotoCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.ModifierTextePhotoCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.PurgerPhotosTenantCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.RetirerPhotoCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.AjouterPhotoGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.EditionRecetteGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.ModifierTextePhotoGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.PurgerPhotosTenantGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.RetirerPhotoGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.port.TraitementImage;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.LirePhotoRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.ListerPhotosRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.LirePhotoGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.ListerPhotosGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.validator.PhotoValidation;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.ContenuPhotoVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.PhotoVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.PhotoRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.PhotoIntrouvable;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.PlafondPhotosAtteint;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.RecetteHorsPortee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.RecetteIntrouvable;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DimensionsImage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.FormatImage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ImageNormalisee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ReferencePhoto;
import ca.vinaitsolution.vinafoodservice.recette.doublure.AlbumPhotosMemoire;
import ca.vinaitsolution.vinafoodservice.recette.doublure.ImagesEssai;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.recette.doublure.StockagePhotosMemoire;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Photographies d'une recette (EF-07, ADR 0117) : admission, plafond, binaire retiré si la ligne échoue, portée, lectures. */
class PhotosRecetteApplicationTest {

    private static final LocataireId LOCATAIRE = RecetteFabrique.locataire();
    private static final Acteur CHEFFE = RecetteFabrique.AUTEUR;
    private static final DimensionsImage NORMALISEES = new DimensionsImage(64, 48);

    private final RecetteRepositoryMemoire recettes = new RecetteRepositoryMemoire();
    private final AlbumPhotosMemoire albums = new AlbumPhotosMemoire();
    private final StockagePhotosMemoire stockage = new StockagePhotosMemoire();
    private final HorlogeReglable horloge = new HorlogeReglable(RecetteFabrique.INSTANT);
    private final AtomicInteger normalisations = new AtomicInteger();
    private final List<UUID> identifiants = new ArrayList<>();
    private final TraitementImage traitement = (octets, format) -> {
        normalisations.incrementAndGet();
        return new ImageNormalisee(format, new byte[]{9, 9, (byte) octets.length}, NORMALISEES);
    };
    private final RecetteId recette = recetteConnue("Pâté chinois");

    private RecetteId recetteConnue(String nom) {
        RecetteId id = new RecetteId(UUID.randomUUID());
        recettes.ajouter(RecetteFabrique.nouvelle(LOCATAIRE, id, nom));
        albums.connaitre(LOCATAIRE, id);
        return id;
    }

    private EditionRecetteGestionnaire.Services services(Set<PermissionRecette> ouvertes) {
        return new EditionRecetteGestionnaire.Services(recettes, new RecetteDoublures.Portee(ouvertes), horloge);
    }

    private AjouterPhotoGestionnaire ajout(Set<PermissionRecette> ouvertes, AlbumPhotosMemoire album) {
        return new AjouterPhotoGestionnaire(services(ouvertes), new AjouterPhotoGestionnaire.Photos(album, stockage, traitement, () -> {
            UUID id = UUID.randomUUID();
            identifiants.add(id);
            return id;
        }), new PhotoValidation());
    }

    private PhotoVue ajoutee(String texte) {
        return ajout(Set.of(PermissionRecette.ECRIRE), albums).traiter(new AjouterPhotoCommande(LOCATAIRE, recette, Optional.of(texte),
                ImagesEssai.jpeg(16, 16), CHEFFE));
    }

    private static ReferencePhoto reference(RecetteId recette, PhotoVue photo) {
        return new ReferencePhoto(recette, new PhotoId(photo.id()));
    }

    @Test
    void doitAjouterLaPhotographieNormaliseeAuRangSuivant() {
        // Arrange
        ajoutee("Vue de dessus");
        byte[] depose = ImagesEssai.png(16, 16);

        // Act
        PhotoVue vue = ajout(Set.of(PermissionRecette.ECRIRE), albums).traiter(new AjouterPhotoCommande(LOCATAIRE, recette,
                Optional.of("  Portion servie  "), depose, CHEFFE));

        // Assert
        assertThat(vue).isEqualTo(new PhotoVue(identifiants.get(1), 2, "Portion servie", "image/png", new PhotoVue.Dimensions(64, 48),
                3, 0));
        assertThat(stockage.lire(LOCATAIRE, reference(recette, vue))).hasValueSatisfying(octets -> assertThat(octets)
                .containsExactly(9, 9, (byte) depose.length));
        assertThat(albums.album(LOCATAIRE, recette).photo(new PhotoId(vue.id())).revision().le()).isEqualTo(RecetteFabrique.INSTANT);
    }

    @Test
    void doitRefuserLAjoutHorsPorteeSansRienDeposer() {
        // Arrange
        AjouterPhotoCommande commande = new AjouterPhotoCommande(LOCATAIRE, recette, Optional.of("Assiette"), ImagesEssai.jpeg(8, 8),
                CHEFFE);

        // Act
        Throwable refus = catchThrowable(() -> ajout(Set.of(PermissionRecette.LIRE), albums).traiter(commande));

        // Assert
        assertThat(refus).isInstanceOf(RecetteHorsPortee.class);
        assertThat(stockage.nombre()).isZero();
    }

    @Test
    void doitRefuserLAjoutAUneRecetteInconnue() {
        // Arrange
        AjouterPhotoCommande commande = new AjouterPhotoCommande(LOCATAIRE, new RecetteId(UUID.randomUUID()), Optional.of("Assiette"),
                ImagesEssai.jpeg(8, 8), CHEFFE);

        // Act & Assert
        assertThatExceptionOfType(RecetteIntrouvable.class).isThrownBy(() -> ajout(Set.of(PermissionRecette.ECRIRE), albums)
                .traiter(commande));
    }

    @Test
    void doitRendreEnUneFoisLesRefusDuTexteEtDuFichierSansDecoder() {
        // Arrange
        AjouterPhotoCommande commande = new AjouterPhotoCommande(LOCATAIRE, recette, Optional.empty(), "GIF89a".getBytes(
                java.nio.charset.StandardCharsets.US_ASCII), CHEFFE);

        // Act
        Throwable refus = catchThrowable(() -> ajout(Set.of(PermissionRecette.ECRIRE), albums).traiter(commande));

        // Assert
        assertThat(refus).asInstanceOf(InstanceOfAssertFactories.type(ValidationEchouee.class)).extracting(ValidationEchouee::erreurs)
                .asInstanceOf(InstanceOfAssertFactories.LIST).containsExactlyInAnyOrder(
                        new ErreurChamp("texteRemplacement", "recette.photo.texte-invalide"),
                        new ErreurChamp("photo", "recette.photo.format-invalide"));
        assertThat(normalisations).hasValue(0);
    }

    @Test
    void doitRefuserUneOnziemePhotographieAvantDeDecoder() {
        // Arrange
        IntStream.rangeClosed(1, 10).forEach(rang -> ajoutee("Photographie " + rang));
        AjouterPhotoCommande onzieme = new AjouterPhotoCommande(LOCATAIRE, recette, Optional.of("De trop"), ImagesEssai.jpeg(8, 8),
                CHEFFE);

        // Act
        Throwable refus = catchThrowable(() -> ajout(Set.of(PermissionRecette.ECRIRE), albums).traiter(onzieme));

        // Assert
        assertThat(refus).isInstanceOf(PlafondPhotosAtteint.class);
        assertThat(normalisations).hasValue(10);
        assertThat(stockage.nombre()).isEqualTo(10);
    }

    @Test
    void doitRetirerLeBinaireDeposeQuandUnAjoutConcurrentPrendLeRang() {
        // Arrange
        AlbumPhotosMemoire concurrent = new AlbumPhotosMemoire() {
            @Override
            public void ajouter(PhotoRecette photo) {
                super.ajouter(photo);
                throw photo.revision().concurrente();
            }
        };
        AjouterPhotoCommande commande = new AjouterPhotoCommande(LOCATAIRE, recette, Optional.of("Assiette"), ImagesEssai.jpeg(8, 8),
                CHEFFE);

        // Act
        Throwable refus = catchThrowable(() -> ajout(Set.of(PermissionRecette.ECRIRE), concurrent).traiter(commande));

        // Assert
        assertThat(refus).isInstanceOf(ModificationConcurrente.class);
        assertThat(stockage.nombre()).isZero();
    }

    @Test
    void doitModifierLeTexteSurLaVersionLue() {
        // Arrange
        PhotoVue photo = ajoutee("Avant");
        horloge.avancer(java.time.Duration.ofMinutes(5));

        // Act
        VersionAgregat version = new ModifierTextePhotoGestionnaire(services(Set.of(PermissionRecette.ECRIRE)), albums).traiter(
                new ModifierTextePhotoCommande(LOCATAIRE, recette, new PhotoId(photo.id()), Optional.of("Après"), VersionAgregat.INITIALE,
                        new Acteur("chef-essai")));

        // Assert
        PhotoRecette relue = albums.album(LOCATAIRE, recette).photo(new PhotoId(photo.id()));
        assertThat(version).isEqualTo(new VersionAgregat(1));
        assertThat(relue.texte().valeur()).isEqualTo("Après");
        assertThat(relue.revision().auteur()).contains(new Acteur("chef-essai"));
        assertThat(relue.revision().le()).isEqualTo(RecetteFabrique.INSTANT.plusSeconds(300));
    }

    @Test
    void doitRefuserUnTexteVide() {
        // Arrange
        ModifierTextePhotoCommande commande = new ModifierTextePhotoCommande(LOCATAIRE, recette, new PhotoId(ajoutee("Avant").id()),
                Optional.of(" "), VersionAgregat.INITIALE, CHEFFE);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> modificationTexte(PermissionRecette.ECRIRE).traiter(commande));
    }

    @Test
    void doitRefuserUnTexteEcritSurUneVersionDepassee() {
        // Arrange
        ModifierTextePhotoCommande commande = new ModifierTextePhotoCommande(LOCATAIRE, recette, new PhotoId(ajoutee("Avant").id()),
                Optional.of("Après"), new VersionAgregat(4), CHEFFE);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> modificationTexte(PermissionRecette.ECRIRE)
                .traiter(commande));
    }

    @Test
    void doitRendreIntrouvableUnePhotographieDUneAutreRecette() {
        // Arrange
        ModifierTextePhotoCommande commande = new ModifierTextePhotoCommande(LOCATAIRE, recetteConnue("Autre"),
                new PhotoId(ajoutee("Avant").id()), Optional.of("Après"), VersionAgregat.INITIALE, CHEFFE);

        // Act & Assert
        assertThatExceptionOfType(PhotoIntrouvable.class).isThrownBy(() -> modificationTexte(PermissionRecette.ECRIRE).traiter(commande));
    }

    @Test
    void doitRefuserDeModifierLeTexteHorsPortee() {
        // Arrange
        ModifierTextePhotoCommande commande = new ModifierTextePhotoCommande(LOCATAIRE, recette, new PhotoId(ajoutee("Avant").id()),
                Optional.of("Après"), VersionAgregat.INITIALE, CHEFFE);

        // Act & Assert
        assertThatExceptionOfType(RecetteHorsPortee.class).isThrownBy(() -> modificationTexte(PermissionRecette.LIRE).traiter(commande));
    }

    private ModifierTextePhotoGestionnaire modificationTexte(PermissionRecette ouverte) {
        return new ModifierTextePhotoGestionnaire(services(Set.of(ouverte)), albums);
    }

    @Test
    void doitRetirerLaLigneEtLeBinaireDeLaSeulePhotographieDesignee() {
        // Arrange
        PhotoVue retiree = ajoutee("Première");
        PhotoVue gardee = ajoutee("Seconde");

        // Act
        retrait(PermissionRecette.ECRIRE).traiter(new RetirerPhotoCommande(LOCATAIRE, recette, new PhotoId(retiree.id()), CHEFFE));

        // Assert
        assertThat(albums.album(LOCATAIRE, recette).photos()).extracting(photo -> photo.id().valeur()).containsExactly(gardee.id());
        assertThat(stockage.lire(LOCATAIRE, reference(recette, retiree))).isEmpty();
        assertThat(stockage.lire(LOCATAIRE, reference(recette, gardee))).isPresent();
    }

    @Test
    void doitRendreIntrouvableLeRetraitDUnePhotographieInconnue() {
        // Arrange
        ajoutee("Assiette");
        RetirerPhotoCommande inconnue = new RetirerPhotoCommande(LOCATAIRE, recette, new PhotoId(UUID.randomUUID()), CHEFFE);

        // Act
        Throwable refus = catchThrowable(() -> retrait(PermissionRecette.ECRIRE).traiter(inconnue));

        // Assert
        assertThat(refus).isInstanceOf(PhotoIntrouvable.class);
        assertThat(stockage.nombre()).isEqualTo(1);
    }

    @Test
    void doitRefuserLeRetraitHorsPortee() {
        // Arrange
        RetirerPhotoCommande designee = new RetirerPhotoCommande(LOCATAIRE, recette, new PhotoId(ajoutee("Assiette").id()), CHEFFE);

        // Act
        Throwable refus = catchThrowable(() -> retrait(PermissionRecette.LIRE).traiter(designee));

        // Assert
        assertThat(refus).isInstanceOf(RecetteHorsPortee.class);
        assertThat(stockage.nombre()).isEqualTo(1);
    }

    @Test
    void doitDiffererLeRetraitDuBinaireALaValidationDeLaTransaction() {
        // Arrange
        PhotoVue retiree = ajoutee("Assiette");
        List<Runnable> differees = new ArrayList<>();
        RetirerPhotoGestionnaire retrait = new RetirerPhotoGestionnaire(services(Set.of(PermissionRecette.ECRIRE)), albums, stockage,
                differees::add);

        // Act
        retrait.traiter(new RetirerPhotoCommande(LOCATAIRE, recette, new PhotoId(retiree.id()), CHEFFE));

        // Assert
        assertThat(albums.album(LOCATAIRE, recette).photos()).isEmpty();
        assertThat(stockage.lire(LOCATAIRE, reference(recette, retiree))).isPresent();
        assertThat(differees).hasSize(1);
    }

    private RetirerPhotoGestionnaire retrait(PermissionRecette ouverte) {
        return new RetirerPhotoGestionnaire(services(Set.of(ouverte)), albums, stockage, Runnable::run);
    }

    @Test
    void doitPurgerLesBinairesDuSeulTenantEfface() {
        // Arrange
        ajoutee("Assiette");
        LocataireId voisin = new LocataireId(UUID.randomUUID());
        stockage.deposer(voisin, new ReferencePhoto(recette, new PhotoId(UUID.randomUUID())), new ImageNormalisee(FormatImage.PNG,
                new byte[]{1}, NORMALISEES));

        // Act
        new PurgerPhotosTenantGestionnaire(stockage).traiter(new PurgerPhotosTenantCommande(LOCATAIRE));

        // Assert
        assertThat(stockage.nombre()).isEqualTo(1);
    }

    @Test
    void doitListerLesPhotographiesParRangDansLaPortee() {
        // Arrange
        ajoutee("Première");
        ajoutee("Seconde");
        ListerPhotosGestionnaire liste = new ListerPhotosGestionnaire(albums, new RecetteDoublures.Portee(Set.of(PermissionRecette.LIRE)));

        // Act
        List<PhotoVue> photos = liste.traiter(new ListerPhotosRequete(LOCATAIRE, recette));

        // Assert
        assertThat(photos).extracting(PhotoVue::rang, PhotoVue::texteRemplacement).containsExactly(
                org.assertj.core.groups.Tuple.tuple(1, "Première"), org.assertj.core.groups.Tuple.tuple(2, "Seconde"));
    }

    @Test
    void doitRendreIntrouvableLaListeDUneRecetteInconnue() {
        // Arrange
        ListerPhotosRequete inconnue = new ListerPhotosRequete(LOCATAIRE, new RecetteId(UUID.randomUUID()));

        // Act & Assert
        assertThatExceptionOfType(RecetteIntrouvable.class).isThrownBy(() -> new ListerPhotosGestionnaire(albums,
                RecetteDoublures.Portee.complete()).traiter(inconnue));
    }

    @Test
    void doitRefuserDeListerHorsPortee() {
        // Arrange
        ListerPhotosRequete requete = new ListerPhotosRequete(LOCATAIRE, recette);

        // Act & Assert
        assertThatExceptionOfType(RecetteHorsPortee.class).isThrownBy(() -> new ListerPhotosGestionnaire(albums,
                RecetteDoublures.Portee.fermee()).traiter(requete));
    }

    @Test
    void doitListerUnAlbumVide() {
        // Act
        List<PhotoVue> photos = new ListerPhotosGestionnaire(albums, RecetteDoublures.Portee.complete())
                .traiter(new ListerPhotosRequete(LOCATAIRE, recetteConnue("Sans photo")));

        // Assert
        assertThat(photos).isEmpty();
    }

    @Test
    void doitLireLeBinaireSousSonTypeMedia() {
        // Arrange
        PhotoVue photo = ajoutee("Assiette");
        LirePhotoGestionnaire lecture = new LirePhotoGestionnaire(albums, stockage, RecetteDoublures.Portee.complete());

        // Act
        Optional<ContenuPhotoVue> contenu = lecture.traiter(new LirePhotoRequete(LOCATAIRE, reference(recette, photo)));

        // Assert
        assertThat(contenu).contains(new ContenuPhotoVue("image/jpeg", stockage.lire(LOCATAIRE, reference(recette, photo)).orElseThrow()));
    }

    @Test
    void doitNeRienServirPourUnBinairePerdu() {
        // Arrange
        PhotoVue photo = ajoutee("Assiette");
        stockage.retirer(LOCATAIRE, reference(recette, photo));

        // Act
        Optional<ContenuPhotoVue> contenu = new LirePhotoGestionnaire(albums, stockage, RecetteDoublures.Portee.complete())
                .traiter(new LirePhotoRequete(LOCATAIRE, reference(recette, photo)));

        // Assert
        assertThat(contenu).isEmpty();
    }

    @Test
    void doitRendreIntrouvableLeContenuDUnePhotographieInconnue() {
        // Arrange
        LirePhotoRequete inconnue = new LirePhotoRequete(LOCATAIRE, new ReferencePhoto(recette, new PhotoId(UUID.randomUUID())));

        // Act & Assert
        assertThatExceptionOfType(PhotoIntrouvable.class).isThrownBy(() -> new LirePhotoGestionnaire(albums, stockage,
                RecetteDoublures.Portee.complete()).traiter(inconnue));
    }

    @Test
    void doitRefuserDeLireLeContenuHorsPortee() {
        // Arrange
        LirePhotoRequete requete = new LirePhotoRequete(LOCATAIRE, reference(recette, ajoutee("Assiette")));

        // Act & Assert
        assertThatExceptionOfType(RecetteHorsPortee.class).isThrownBy(() -> new LirePhotoGestionnaire(albums, stockage,
                RecetteDoublures.Portee.fermee()).traiter(requete));
    }

    @Test
    void doitCopierLesOctetsDeLaCommandeEtDuContenuSansJamaisLesAfficher() {
        // Arrange
        byte[] octets = {1, 2, 3};
        AjouterPhotoCommande commande = new AjouterPhotoCommande(LOCATAIRE, recette, Optional.of("Assiette"), octets, CHEFFE);
        ContenuPhotoVue contenu = new ContenuPhotoVue("image/png", octets);

        // Act
        octets[0] = 7;

        // Assert
        assertThat(commande.octets()).containsExactly(1, 2, 3);
        assertThat(contenu.octets()).containsExactly(1, 2, 3);
        assertThat(commande).hasToString("AjouterPhotoCommande[" + recette + ", 3 octets]");
        assertThat(contenu).hasToString("ContenuPhotoVue[image/png, 3 octets]");
    }

    @Test
    void doitComparerLaCommandeDAjoutParContenu() {
        // Arrange
        byte[] octets = {1, 2, 3};

        // Act
        AjouterPhotoCommande commande = new AjouterPhotoCommande(LOCATAIRE, recette, Optional.of("Assiette"), octets, CHEFFE);

        // Assert
        assertThat(commande).isEqualTo(new AjouterPhotoCommande(LOCATAIRE, recette, Optional.of("Assiette"), new byte[]{1, 2, 3}, CHEFFE))
                .hasSameHashCodeAs(new AjouterPhotoCommande(LOCATAIRE, recette, Optional.of("Assiette"), new byte[]{1, 2, 3}, CHEFFE))
                .isNotEqualTo(new AjouterPhotoCommande(LOCATAIRE, recette, Optional.of("Assiette"), new byte[]{1, 2}, CHEFFE))
                .isNotEqualTo(new AjouterPhotoCommande(new LocataireId(UUID.randomUUID()), recette, Optional.of("Assiette"), octets, CHEFFE))
                .isNotEqualTo(new AjouterPhotoCommande(LOCATAIRE, new RecetteId(UUID.randomUUID()), Optional.of("Assiette"), octets, CHEFFE))
                .isNotEqualTo(new AjouterPhotoCommande(LOCATAIRE, recette, Optional.empty(), octets, CHEFFE))
                .isNotEqualTo(new AjouterPhotoCommande(LOCATAIRE, recette, Optional.of("Assiette"), octets, new Acteur("autre")))
                .isNotEqualTo("commande");
    }

    @Test
    void doitComparerLeContenuDUnePhotographieParSesOctets() {
        // Act
        ContenuPhotoVue contenu = new ContenuPhotoVue("image/png", new byte[]{1, 2, 3});

        // Assert
        assertThat(contenu).isEqualTo(new ContenuPhotoVue("image/png", new byte[]{1, 2, 3}))
                .hasSameHashCodeAs(new ContenuPhotoVue("image/png", new byte[]{1, 2, 3}))
                .isNotEqualTo(new ContenuPhotoVue("image/jpeg", new byte[]{1, 2, 3}))
                .isNotEqualTo(new ContenuPhotoVue("image/png", new byte[]{1, 2}))
                .isNotEqualTo("contenu");
    }

    @Test
    void doitDesignerLaPhotographieDesCommandes() {
        // Arrange
        PhotoId photo = new PhotoId(UUID.randomUUID());

        // Act
        List<ReferencePhoto> references = List.of(new RetirerPhotoCommande(LOCATAIRE, recette, photo, CHEFFE).reference(),
                new ModifierTextePhotoCommande(LOCATAIRE, recette, photo, Optional.empty(), VersionAgregat.INITIALE, CHEFFE).reference());

        // Assert
        assertThat(references).containsOnly(new ReferencePhoto(recette, photo));
    }
}
