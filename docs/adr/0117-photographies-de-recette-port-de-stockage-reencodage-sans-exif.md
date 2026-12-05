# ADR 0117 — Photographies de recette : port de stockage (fichiers, objet), type lu dans les octets, réencodage sans EXIF

- **Statut :** Accepté · **Date :** 2026-12-05 · **Story :** [VF-04b](../stories/VF-04b.md) · **Exigences :** EF-07 ; ENF-02,
  ENF-24, ENF-27
- **S'appuie sur :** [ADR 0004](0004-multi-locataire-base-partagee-rls.md) (isolation par tenant),
  [ADR 0040](0040-edition-concurrente-verrou-optimiste.md) (version lue en `If-Match`), [ADR 0113](0113-versions-de-recette-immuables-allergenes-calcules-mise-a-l-echelle.md)
  (bottin de recettes)

## Contexte

Une recette porte une ou plusieurs photographies de la présentation attendue (EF-07). Une photographie est un fichier binaire
déposé par une personne : il peut être volumineux, mentir sur son type, contenir une charge malveillante (polyglotte,
« bombe » de décompression) ou des métadonnées personnelles (EXIF : position GPS, appareil, auteur). Le binaire doit rester
dans la région canadienne et chiffré au repos (ENF-02, ENF-27), et jamais lisible d'un autre tenant (ENF-24). L'exploitation
vise un stockage objet (seau S3 privé, chiffré par KMS, déjà prévu par l'infrastructure) ; le poste et les essais n'en ont pas.

Il reste à trancher où vit le binaire, comment l'admettre et comment le servir.

## Options

Lieu du binaire :
1. Colonne `bytea` de PostgreSQL.
2. **Port de stockage** de l'application, avec deux adaptateurs choisis par la configuration : **fichiers** (répertoire local,
   poste et essais) et **objet** (S3, exploitation).

Admission :
- (a) se fier à l'en-tête `Content-Type` et conserver le fichier tel quel ;
- (b) **lire le type dans les octets** (nombre magique), borner la taille et les dimensions **avant** de décoder, puis
  **réencoder** l'image décodée (ce qui ne garde aucune métadonnée), réduite à 2 048 px au plus grand côté.

Lecture : (α) adresse publique ou présignée ; (β) **lecture authentifiée par l'API**, comme toute autre ressource du tenant.

## Décision

**Option 2, admission (b), lecture (β).**
- `StockagePhotos` (port de `recette.application`) dépose, lit et retire le binaire d'une photographie nommée par
  `(tenant, recette, photographie)`. La clé est construite des seuls identifiants : `photos/{tenant}/{recette}/{photo}`.
  L'adaptateur **fichiers** vérifie que le chemin résolu reste sous sa racine ; l'adaptateur **objet** écrit dans le seau
  désigné, sous un préfixe, avec le chiffrement par défaut du seau.
- Formats admis : JPEG et PNG, reconnus par leurs octets ; un fichier d'un autre type est refusé, quel que soit son en-tête.
  Corps lu jusqu'à 5 Mio plus un octet ; dimensions lues dans l'en-tête de l'image (au plus 10 000 px de côté et 40 millions de
  pixels) avant tout décodage complet.
- L'image est décodée, **orientée** d'après son EXIF (la seule information retenue), réduite si elle dépasse 2 048 px, puis
  réencodée dans son format (JPEG qualité 0,85 ; PNG). Ce qui est stocké est ce qui a été réencodé : aucune métadonnée, aucun
  octet du fichier d'origine.
- Une recette a **au plus 10 photographies**, chacune avec un **texte de remplacement obligatoire** (1 à 250 caractères) et un
  rang. Les métadonnées vivent dans `recette.photo` (RLS forcée) ; le rang est attribué par l'album de la recette (dernier
  rang + 1), et l'unicité `(tenant, recette, rang)` refuse un ajout concurrent (409) sans verrou.
- Le contenu se lit par `GET …/photos/{id}/contenu` (permission `recette.lire`), en `Cache-Control: private` ; le client le
  récupère avec son jeton et l'affiche par une adresse `blob:` locale.
- Ajout, modification du texte et retrait exigent `recette.ecrire` et sont consignés au journal de configuration. Le binaire est
  déposé avant l'insertion de la ligne et retiré si l'insertion échoue ; au retrait, la ligne est supprimée, puis le binaire
  **après la validation de la transaction** (journal compris, port `ApresValidation`) : une annulation garde la ligne et son
  binaire.
- **Seau versionné** (sauvegarde des documents) : un retrait n'y pose qu'un marqueur de suppression. Une règle de cycle de vie
  sur le préfixe `photos/`, dans le seau principal comme dans sa réplique, expire les versions antérieures après la rétention
  des sauvegardes (35 jours par défaut, ADR 0017) puis les marqueurs orphelins : une photographie retirée ou un tenant détruit ne
  survivent pas au-delà de la fenêtre de restauration déclarée. Un refus clé par clé d'une suppression groupée fait échouer le
  retrait du tenant (et donc sa destruction, qui se reprend).
- **Cloison** : au plus 4 normalisations simultanées (configurable), 2 s d'attente d'un permis, puis 503
  `recette.photo.capacite-depassee` ; le décodage est sous-échantillonné au-delà de 2 048 px, sans descendre sous ce côté.

## Conséquences

- **Positives** : aucun fichier déposé n'est servi tel quel ; les métadonnées personnelles ne sont jamais conservées ; le choix du
  stockage est une donnée de configuration, et les deux adaptateurs passent la même suite de contrat. La base reste légère
  (sauvegardes, PITR).
- **Négatives** : le réencodage coûte du temps processeur à l'ajout (borné par la taille et les dimensions) et perd la qualité
  d'origine. Une panne du stockage après la validation d'un retrait laisse un binaire orphelin, sans effet visible (il n'est plus
  nommé), et rend une erreur alors que la photographie est retirée ; sa purge est un point ouvert. Un binaire retiré reste
  restaurable depuis les versions du seau pendant la rétention des sauvegardes. Les JPEG CMJN ou progressifs que le décodeur ne lit pas sont refusés comme illisibles.
- **Suivi** : réordonner les photographies ; purge des orphelins ; antivirus du seau si le client l'exige (le réencodage
  neutralise déjà les charges cachées dans les métadonnées et les fichiers polyglottes).

## Options écartées

- **`bytea`** : simple et transactionnel, mais il alourdit chaque sauvegarde et chaque relève de la base, alors que l'architecture
  cible place déjà les binaires dans le stockage objet.
- **Conserver le fichier d'origine** (admission (a)) : il garderait la position GPS et l'appareil de la personne, et servirait
  tel quel un fichier dont seul l'en-tête a été vérifié.
- **Adresse présignée** : elle sortirait la lecture du contrôle d'accès de l'API et du cloisonnement par tenant, pour un gain de
  bande passante sans objet sur des images réduites.
