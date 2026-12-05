# VF-04b — Photographies de recette et impression de la fiche

| | |
|---|---|
| Exigences | EF-07 (associer **une ou plusieurs photographies** à chaque recette, pour standardiser la présentation et les résultats attendus) ; ENF-02 (données au Canada), ENF-24 (isolement entre tenants), ENF-27 (chiffrement au repos, cycle de vie de l'information), ENF-05 (édition concurrente, ADR 0040) |
| Modules | `recette` (album de photographies, port de stockage, traitement d'image) — serveur et client |
| Dépend de | VF-04 (bottin, fiche recette) |
| Décisions | [ADR 0117](../adr/0117-photographies-de-recette-port-de-stockage-reencodage-sans-exif.md) (port de stockage fichiers et objet, type lu dans les octets, dimensions bornées avant décodage, réencodage sans EXIF, lecture authentifiée, au plus 10 par recette) |
| Suite | VF-15 (recette en cuisine sur la tablette, hors ligne : la photo y sera reprise) |

## Récit

En tant que **conseillère en alimentation**, j'ajoute à la recette « Sauté de protéines » la photographie de l'assiette telle
qu'elle doit être servie, avec un texte qui la décrit (« Sauté dressé sur riz, garni de coriandre »). Le **chef** qui ouvre la
fiche voit la photographie à côté des ingrédients, passe d'une photographie à l'autre par des boutons, et **imprime** la fiche
pour l'afficher en cuisine : la photographie y figure avec les ingrédients et la préparation.

## Critères d'acceptation

| # | Critère |
|---|---|
| CA-1 | **Ajout** (`recette.ecrire`) : `POST /api/v1/recette/recettes/{id}/photos?texteRemplacement=` reçoit le binaire brut (`image/jpeg` ou `image/png`) ; 201 + `Location`, avec la photographie lue (identifiant, rang, texte, type, largeur, hauteur, taille, version). La recette doit exister dans le tenant (404 sinon). |
| CA-2 | **Admission** (400, une erreur par champ, toutes à la fois) : texte de remplacement absent, vide ou de plus de 250 caractères → `texteRemplacement` / `recette.photo.texte-invalide` ; corps vide ou de plus de 5 Mio → `photo` / `recette.photo.taille-invalide` ; octets qui ne sont ni JPEG ni PNG, **quel que soit l'en-tête** → `photo` / `recette.photo.format-invalide` ; plus de 10 000 px de côté ou de 40 millions de pixels, lus dans l'en-tête **avant décodage** → `photo` / `recette.photo.dimensions-invalides` ; image que le décodeur ne lit pas → `photo` / `recette.photo.illisible`. Un autre `Content-Type` rend 415. |
| CA-3 | **Réencodage** : l'image décodée est orientée d'après son EXIF, réduite à 2 048 px au plus grand côté, puis réencodée dans son format. Le binaire stocké ne contient **aucune métadonnée** (ni EXIF, ni position) ni aucun octet du fichier d'origine. |
| CA-4 | **Album** : au plus **10 photographies** par recette (422 `recette.photo.plafond-atteint` au-delà) ; chacune reçoit le rang qui suit le dernier. Deux ajouts concurrents qui visent le même rang : le second est refusé (409 `commun.conflit.modification-concurrente`) et son binaire est retiré. |
| CA-5 | **Liste** (`recette.lire`) : `GET …/photos` rend les photographies de la recette par rang (au plus 10). **Contenu** : `GET …/photos/{photoId}/contenu` rend le binaire réencodé avec son type, `Cache-Control: private, max-age=86400`, `Content-Disposition: inline` et `X-Content-Type-Options: nosniff`. |
| CA-6 | **Texte de remplacement** (`recette.ecrire`) : `PUT …/photos/{photoId}` `{texteRemplacement}` sous `If-Match` (428 sans, 409 sur une version dépassée) ; 204 + `ETag`. **Retrait** (`recette.ecrire`) : `DELETE …/photos/{photoId}` ; 204 ; la ligne puis le binaire sont supprimés. Les rangs des autres photographies ne changent pas. |
| CA-7 | **Isolement** : une recette ou une photographie d'un autre tenant rend 404 (`recette.recette.introuvable`, `recette.photo.introuvable`) ; RLS forcée sur `recette.photo` ; la clé de stockage est faite des seuls identifiants (`photos/{tenant}/{recette}/{photo}`), et l'adaptateur fichiers refuse un chemin qui sortirait de sa racine. |
| CA-8 | **Stockage** : le choix fichiers ou objet (S3) est une donnée de configuration (`vinafood.photos.stockage`). Les deux adaptateurs passent la même suite de contrat (dépôt, lecture, retrait, clés distinctes par tenant, retrait d'un binaire absent sans erreur). |
| CA-9 | **Journal de configuration** : l'ajout, la modification du texte et le retrait d'une photographie y sont consignés. |
| CA-10 | **Fiche** : une carte « Photos » en tête de la colonne de droite (avant les ingrédients sous 1 200 px). Elle affiche la photographie courante avec son texte de remplacement, « Photo n sur N » et les boutons « Photo précédente » et « Photo suivante ». Le contenu est lu avec le jeton et affiché par une adresse `blob:` libérée au démontage. Sans photographie : cadre écrit « Aucune photo ». Avec `recette.ecrire` : « Ajouter une photo » (absent à 10), « Modifier le texte » et « Retirer la photo », chacun dans une modale `<dialog>` ; les refus du serveur sont affichés sur leur champ. |
| CA-11 | **Impression** : « Imprimer » ouvre l'impression du navigateur. La page imprimée garde l'en-tête de la recette, la photographie affichée et son texte, les ingrédients (à l'échelle choisie), la préparation, les allergènes et le service. Elle retire la navigation, les commandes, les boutons et l'historique. |
| CA-12 | WCAG 2.2 AA (axe-core à 0 dans chaque état : sans photo, avec photos, modales ouvertes, erreurs affichées), 4 largeurs sans superposition, cibles ≥ 44 px, commandes espacées d'au moins 8 px, libellés fr-CA et en-CA à parité, clés de cache préfixées du tenant. |

Hors périmètre :
- **réordonner** les photographies (le rang suit l'ordre d'ajout) ; photographies propres à une **version** (EF-07 vise la
  recette) ;
- purge des binaires **orphelins** laissés par une panne entre la suppression de la ligne et celle du binaire (ADR 0117) ;
- antivirus du seau : le réencodage ne conserve aucun octet d'origine ;
- photographie dans la recette **en cuisine** hors ligne : VF-15.

## Conception

### Séquence — ajout d'une photographie

```mermaid
sequenceDiagram
  actor C as Conseillère
  participant API as PhotosRecetteController
  participant G as AjouterPhotoGestionnaire
  participant R as RecetteRepository
  participant A as AlbumPhotosRepository
  participant T as TraitementImage
  participant S as StockagePhotos
  C->>API: POST …/recettes/{id}/photos?texteRemplacement= (image/jpeg, ≤ 5 Mio + 1 octet lus)
  API->>G: traiter(AjouterPhotoCommande)
  G->>G: portée de recette.ecrire (403 sinon)
  G->>R: la recette existe dans le tenant ? (404 sinon)
  G->>G: PhotoValidation : texte, taille, FormatImage.detecter (400, erreurs cumulées)
  G->>A: album de la recette (rangs, nombre)
  G->>G: AlbumPhotos.exigerPlace (422 au-delà de 10)
  G->>T: normaliser(octets, format) : dimensions lues avant décodage, orientation, réduction, réencodage
  G->>G: AlbumPhotos.ajouter → PhotoRecette (rang suivant, révision initiale)
  G->>S: deposer(tenant, recette, photo, image réencodée)
  G->>A: ajouter(photo) — unicité (tenant, recette, rang) ; 409 sinon, et S.retirer
  G-->>API: PhotoVue
  API-->>C: 201 Location + photographie
```

### Domaine (`recette.domaine`)

- `valeur` : `PhotoId` ; `ReferencePhoto` (recette, photographie) ; `FormatImage` (`JPEG`, `PNG` ; `detecter(octets)` par nombre
  magique ; type média) ; `ContenuDepose.admettre(octets)` (taille de 1 octet à 5 Mio, format reconnu) ; `TexteRemplacement` (1 à
  250 caractères, espaces de bord retirés) ; `DimensionsImage` (largeur, hauteur ; `estAdmissible()` : ≤ 10 000 px de côté et
  ≤ 40 millions de pixels ; `reduites(2048)`, `tournees()`) ; `ImageNormalisee` (format, octets copiés à l'entrée et à la sortie,
  dimensions).
- `entite` : `PhotoRecette` (tenant, identifiant, recette, rang, texte, format, dimensions, taille, révision ;
  `modifierTexte`) ; `AlbumPhotos` (recette, photographies ; `exigerPlace`, `ajouter` au rang suivant, `photo(id)`).
- `exception` : `PhotoIntrouvable` (404), `PlafondPhotosAtteint` (422).
- `port` : `AlbumPhotosRepository` (album, ajout, mise à jour du texte sur la version lue, retrait).

### Application (`recette.application`)

- `commande` : `AjouterPhotoCommande`, `ModifierTextePhotoCommande`, `RetirerPhotoCommande` et leurs gestionnaires
  (`@ModificationConfiguration`, sur le socle `EditionRecetteGestionnaire`) ; `PurgerPhotosTenantCommande` et son gestionnaire
  (destruction du tenant).
- `requete` : `ListerPhotosRequete` (`@ReferentielBorne`, au plus 10), `LirePhotoRequete` et leurs gestionnaires.
- `validator` : `PhotoValidation` → `PhotoValidee` (texte et fichier jugés ensemble : erreurs cumulées).
- `port` : `StockagePhotos` (déposer, lire, retirer, tout retirer d'un tenant), `TraitementImage` (normaliser),
  `PhotosLecture` (photographies d'une recette, vide si la recette est inconnue ; une photographie).
- `mappeur` : `PhotoMappeur` ; `vue` : `PhotoVue`, `ContenuPhotoVue` (octets copiés, jamais affichés par `toString`).

### Infrastructure

- `persistance` : `PhotoRecetteJpa` (lecture), `PhotoRecetteDepot`, `PhotoSql`, `AlbumPhotosRepositoryAdaptateur` (album et
  `PhotosLecture` ; insertion native `ON CONFLICT DO NOTHING` : un rang déjà pris devient une modification concurrente).
- `stockage` : `CleStockage` (`photos/{tenant}/{recette}/{photo}`) ; `StockagePhotosFichiersAdaptateur` (racine configurée, écriture
  atomique par fichier temporaire, chemin vérifié sous la racine), `StockagePhotosObjetAdaptateur` (AWS SDK v2, client HTTP
  `UrlConnection`, seau configuré, retrait du tenant par lots de 1 000 clés, point d'accès facultatif pour un stockage compatible
  S3).
- `image` : `OrientationExif` (lecture bornée de l'étiquette 0x0112) ; `TraitementImageAdaptateur` (ImageIO : dimensions lues dans
  l'en-tête, sous-échantillonnage au décodage, orientation, réduction, écriture JPEG 0,85 sur fond blanc ou PNG, sans métadonnées).
- `proprietes` : `ProprietesPhotos` (`vinafood.photos.*`) ; `config` : `ConfigurationPhotosRecette` (choix de l'adaptateur par
  `vinafood.photos.stockage`, client S3 construit seulement pour le stockage objet).
- `evenement` : `LocataireEffaceEcouteur` : à l'événement `LocataireEfface` (publié par `locataire` après l'effacement des
  tables), les binaires du tenant quittent le stockage.

Hors du module : le journal de configuration n'écrit d'un binaire que sa taille (« n octets ») ; `ApprouverDestructionGestionnaire`
publie `LocataireEfface`.

### Données

```mermaid
erDiagram
  RECETTE ||--o{ PHOTO : illustre
  PHOTO {
    uuid locataire_id PK
    uuid id PK
    uuid recette_id FK
    int rang "unique par (tenant, recette), >= 1"
    varchar texte_remplacement "1 à 250"
    varchar type_media "image/jpeg, image/png"
    int largeur
    int hauteur
    int octets "taille réencodée"
    bigint version
    varchar ajoutee_par
    timestamptz ajoutee_le
    varchar modifie_par
    timestamptz modifie_le
  }
```

Table `recette.photo`, RLS forcée ; le binaire est hors de la base, sous `photos/{tenant}/{recette}/{photo}`.

### Contrat

| Méthode | Route | Permission | Réponses |
|---|---|---|---|
| GET | `/api/v1/recette/recettes/{id}/photos` | `recette.lire` | 200, 404 |
| POST | `/api/v1/recette/recettes/{id}/photos?texteRemplacement=` (`image/jpeg`, `image/png`) | `recette.ecrire` | 201 + `Location`, 400, 403, 404, 409, 415, 422 |
| GET | `/api/v1/recette/recettes/{id}/photos/{photoId}/contenu` | `recette.lire` | 200 (binaire), 404 |
| PUT | `/api/v1/recette/recettes/{id}/photos/{photoId}` (`If-Match`) | `recette.ecrire` | 204 + `ETag`, 400, 403, 404, 409, 428 |
| DELETE | `/api/v1/recette/recettes/{id}/photos/{photoId}` | `recette.ecrire` | 204, 403, 404 |

### Grille OWASP

| Risque | Mesure |
|---|---|
| A01 Contrôle d'accès | Routes déclarées dans `ReglesAccesRecette` (refus par défaut) ; portée de `recette.ecrire` exigée (403) ; recette et photographie lues dans le tenant (404) ; RLS forcée ; contenu servi par l'API, jamais par une adresse publique. |
| A03 Injection | SQL natif paramétré ; clé de stockage faite des seuls UUID ; chemin résolu vérifié sous la racine (traversée refusée). |
| A04 Conception | Corps lu au plus 5 Mio + 1 octet ; dimensions lues dans l'en-tête avant décodage (bombe de décompression) ; 10 photographies par recette ; réduction à 2 048 px. |
| A05 Configuration | Type lu dans les octets, pas dans l'en-tête ; `nosniff`, `inline`, `Cache-Control: private` ; seau privé chiffré par KMS (Terraform). |
| A08 Intégrité | Binaire réencodé : aucune métadonnée ni aucun octet d'origine (fichier polyglotte neutralisé) ; `If-Match` obligatoire sur le texte. |
| A09 Journalisation | Journal de configuration ; aucun texte de remplacement ni nom de fichier dans les journaux techniques. |
| Vie privée | EXIF (position GPS, appareil, auteur) jamais conservé. |

## Essais

| Niveau | Essais |
|---|---|
| Unitaires (domaine 100 %) | `PhotosRecetteTest` (format par les octets, admission du contenu, texte, dimensions, image normalisée, entité, album et plafond) |
| Application | `PhotosRecetteApplicationTest` (ajout au rang suivant, binaire retiré si l'ajout concurrent échoue, plafond sans décodage, erreurs cumulées, portée, texte, retrait, purge, listes et contenu) |
| Intégration (PostgreSQL réel, MinIO réel) | `AlbumPhotosRepositoryAdaptateurTest` (contrat, contraintes de la table), `StockagePhotosObjetAdaptateurTest` (contrat sur MinIO, retrait de plus de 1 000 clés), `StockagePhotosFichiersAdaptateurTest` (contrat, traversée refusée, pannes d'E/S), `TraitementImageAdaptateurTest` (huit orientations vérifiées au pixel, EXIF et commentaire retirés, transparence, réduction, refus), `OrientationExifTest`, `PhotosRecetteControllerTest` (201, 400, 403, 404, 409, 415, 422, 428, en-têtes, autre tenant, purge à la destruction), `ConfigurationPhotosRecetteTest`, `LocataireEffaceEcouteurTest`, `InterceptionConfigurationAdaptateurTest` (binaire journalisé par sa taille), `CommandesDestructionTest` (`LocataireEfface` publié) |
| Contrat | `AlbumPhotosRepositoryContrat` (mémoire et JPA), `StockagePhotosContrat` (mémoire, fichiers, objet) |
| BDD | `25-recettes.md`, section « Photographies » (8 scénarios) + `recettes.json` (image PNG fictive en Base64, corps binaire `corpsBase64`) |
| Client | `photos.test.ts`, `RecetteGatewayHttp.test.ts` (photos), `PageFicheRecettePhotos.test.tsx` (album vide, navigation, ajout, refus locaux et du serveur, plafond, texte, conflit, retrait, pannes, impression ; axe dans chaque état) |
| E2E | `vf04b-photos.spec.ts` (données `vf04b-photos.json`, image fictive `donnees/photos/assiette-fictive.png` ; recette créée par tir) aux 4 largeurs |

## Décisions

- [ADR 0117](../adr/0117-photographies-de-recette-port-de-stockage-reencodage-sans-exif.md) : port de stockage fichiers ou objet,
  type lu dans les octets, réencodage sans métadonnées, lecture authentifiée.
- **Destruction du tenant** : `locataire` publie `LocataireEfface` après avoir effacé les tables ; `recette` y retire les binaires
  du tenant. Une panne du stockage fait échouer la destruction, qui se reprend sans effet de bord (le retrait est idempotent).
- **Journal de configuration** : la commande d'ajout porte le fichier ; l'intercepteur écrit d'un binaire sa seule taille, pour
  toute commande future.
- **Le client ne valide que ce qui coûte un envoi** : fichier absent ou de plus de 5 Mio ; le reste (texte, format, dimensions,
  plafond) est jugé par le serveur et affiché sur son champ.
- **Image affichée par une adresse `blob:`** posée sur l'élément et révoquée au changement d'image : le contenu exige le jeton ;
  le binaire est en cache sans péremption (il ne change jamais, seul le texte se modifie).
- **Modales tenues par la page** (règle de frontières du client) : la carte « Photos » reçoit ses commandes en paramètre.
- **Retrait après validation** : la ligne est supprimée, le binaire l'est une fois la transaction validée (port `ApresValidation`,
  synchronisation de transaction) ; une annulation (journal en échec, par exemple) garde la ligne et son binaire.
- **Seau versionné** : règle de cycle de vie sur `photos/` (seau principal et réplique) — versions antérieures expirées après la
  rétention des sauvegardes, marqueurs orphelins retirés. Un refus clé par clé d'une suppression groupée S3 fait échouer le retrait
  du tenant.
- **Cloison du traitement d'image** : au plus 4 normalisations simultanées, 2 s d'attente, puis 503
  `recette.photo.capacite-depassee` (`vinafood.photos.traitement.*`). Le stockage objet sans seau arrête le démarrage.
- **Navigation au clavier** : « Photo précédente » et « Photo suivante » sont inactifs par `aria-disabled` (le focus reste sur le
  bouton aux extrémités) ; après un retrait, le focus revient au titre de la carte.

## Écarts à la maquette

- **Position « Photo n sur N »** écrite entre les deux boutons, au lieu de points de pagination : la position n'est pas portée par
  un indicateur graphique seul (1.4.1).
- **Texte de remplacement affiché en légende** sous la photographie, pour qui voit l'image comme pour qui l'entend.
- **« Imprimer »** dans les commandes de la recette, hors d'une version remplacée (dont les commandes sont masquées) ; la page
  imprimée montre la photographie courante seulement.

Voir [06-recettes.md](../maquettes/ecrans/06-recettes.md).

## Points ouverts

- **Réordonner** les photographies ; photographies propres à une **version**.
- **Binaires orphelins** (panne entre la suppression de la ligne et celle du binaire) : purge à prévoir.
- **Exploitation** : le seau des documents reçoit le préfixe `photos/` ; variables `VINAFOOD_PHOTOS_*` de la tâche et droits IAM
  sur ce préfixe ajoutés à Terraform.
- **VF-15** : la photographie dans la recette en cuisine, hors ligne, sur la tablette.
- **Hors périmètre, relevés par la revue** : le client S3 n'est pas un composant fermé à l'arrêt ; l'objet du journal de
  configuration est la recette à l'ajout, la photographie au texte et au retrait ; `COTE_MAXIMAL` (2 048 px) vit dans le port
  `TraitementImage` plutôt que dans `DimensionsImage` ; la classe T1 est définie deux fois dans `sli-slo-sla.md` (antérieur) ; un
  ajout rend une vue (précédent : `AjouterArticleGestionnaire`), écart à l'ADR 0003 à acter.

## Revue d'architecture

Revue `gardien-architecture` (première passe : non conforme), corrections :
- **Destruction illusoire sur seau versionné** (bloquant) : règle de cycle de vie `photos-retirees` sur les deux seaux
  (`stockage.tf`, `releve.tf`), ADR 0117 complété.
- **Refus par clé ignorés** (bloquant) : `StockagePhotosObjetAdaptateur` lit `errors()` de la suppression groupée et lève une
  `S3Exception` ; essai contre MinIO avec un client qui refuse chaque clé.
- **Ligne restaurée sans binaire** : binaire retiré après la validation (`ApresValidation`, `ApresValidationAdaptateur`) ; essais
  de la validation, de l'annulation et du retrait différé.
- **Impression (CA-11)** : l'historique des versions est masqué ; l'e2e vérifie les ingrédients, la préparation, les allergènes et
  le service imprimés, l'historique absent.
- **OpenAPI** : corps binaire `image/jpeg` / `image/png`, réponse 201 avec `Location`, contenu en `format: binary`.
- **Focus (2.4.3)** : navigation par `aria-disabled`, focus au titre après un retrait ; essais du focus.
- **Glossaire** : photographie de recette, texte de remplacement, image normalisée, stockage des photos, tenant effacé.
- **Ressources (API4)** : cloison du traitement d'image ; image de mesure réaliste (JPEG fictif de 4 000 × 3 000 px, 3,8 Mio,
  orientation 6) dans le plan `vf04b-photos`.
- **Remarques traitées** : ordre de `LocataireEfface` documenté ; `deposerPuisInserer` (plus de surcharge trompeuse) ; fichier
  temporaire retiré si le renommage échoue ; démarrage refusé sans seau ; image MinIO épinglée par condensé ; binaire d'une photo
  retirée évincé du cache ; `PHOTO_REQUISE` dans les règles du domaine ; guide d'architecture aligné (`application.mappeur`,
  `…Validation`) ; commentaire des couleurs d'impression.

Retenu : texte de remplacement en `alt` et en légende (choix de la maquette, voir « Écarts ») ; le pas de sous-échantillonnage
reste arrondi à l'inférieur, pour ne jamais stocker moins de 2 048 px (la cloison borne la mémoire).

## Résultats

- Serveur : `mvn verify` vert — 5 211 essais (domaine, application, contrats mémoire / PostgreSQL / fichiers / MinIO, ArchUnit, conventions, journal de configuration), BDD : 244 scénarios dont les 8 de « Photographies » ; Checkstyle à 0 ; portes JaCoCo : 99,92 % des lignes, 98,39 % des branches, aucune classe sous 96 %, domaine à 100 % ; OpenAPI régénéré.
- Client : `npm run verifier` vert — 1 298 essais, ESLint et `tsc` à 0, couverture 99,96 % des instructions et 99,19 % des branches, build.
- E2E aux 4 largeurs : `vf04b-photos` et `ecrans.spec.ts` : 444 essais verts avant la revue ; après la revue, `vf04b-photos` et les écrans de recette : 56 essais verts. Terraform : `validate` des deux racines et 44 essais `terraform test` verts.

