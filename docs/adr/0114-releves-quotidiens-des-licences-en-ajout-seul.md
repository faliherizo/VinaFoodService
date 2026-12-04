# ADR 0114 — Relevés quotidiens des licences en ajout seul : utilisateurs actifs et sites actifs par tenant

- **Statut :** Accepté · **Date :** 2026-12-04 · **Story :** [VF-32](../stories/VF-32.md) · **Exigences :** ENF-16 (métriques
  de licence suivies, visibles et historisées pendant toute la durée du contrat, rétention d'au moins 10 ans), ENF-24 (isolement
  entre tenants), ENF-11 (moindre privilège)
- **S'appuie sur :** [ADR 0011](0011-portee-plateforme-et-registre-des-tenants.md) (portée plateforme, registre des tenants),
  [ADR 0020](0020-catalogue-commercial-de-la-plateforme.md) (licence nommée = utilisateur actif, `LicencesActives`),
  [ADR 0017](0017-destruction-d-un-tenant-par-fonction-de-plateforme.md) (destruction d'un tenant),
  [ADR 0111](0111-provisionnement-scim-par-tenant-groupes-et-second-facteur-de-l-administration.md) (plafond des licences au point
  SCIM, fonctions administratives marquées)

## Contexte

Le client exige des métriques de licence **suivies, visibles et historisées** pendant toute la durée du contrat (ENF-16), soit
5 ans et 5 options ; la réponse cible retient une rétention d'au moins 10 ans. Le socle ne sait dire que **l'état présent** :
`LicencesActives` (publié par `identite`) compte les utilisateurs actifs au moment de l'appel, et la préfacturation relève ce
décompte au calcul (ADR 0021, option 3). Rien ne permet de répondre à « combien d'utilisateurs actifs et de sites actifs le
tenant avait-il le 3 mars ? ».

Deux mesures sont attendues : les **utilisateurs actifs** (la licence nommée de l'offre, ADR 0020) et les **sites actifs** (les
lieux de service ouverts, VF-01a). Elles appartiennent à deux modules (`identite`, `organisation`) ; le registre des tenants et
la console de l'éditeur appartiennent à `locataire`.

## Facteurs de décision

- **Preuve** : un relevé passé ne doit jamais être modifié ; c'est une pièce que l'éditeur et le client consultent ensemble.
- **Déterminisme** : l'heure et le jour du relevé viennent de l'horloge injectée ; une même journée ne produit qu'un relevé.
- **Isolement** : la RLS reste forcée ; la portée plateforme reste réservée au registre et au schéma `plateforme` (ADR 0011,
  `InspectionCatalogueTest`).
- **Durée** : le relevé survit au contrat (rétention d'au moins 10 ans), donc à la destruction des données du tenant.
- **Aucun renseignement personnel** : un relevé est un décompte, jamais une identité.

## Définitions retenues

- **Utilisateur actif** : utilisateur du tenant dont le compte est **actif** (`identite.utilisateur.est_actif`) à l'instant du
  relevé, quelle que soit sa source (inscription manuelle, annuaire, compte provisionné par SCIM) et son organisation (donneur
  d'ordre, prestataire, fournisseur). C'est exactement la population que borne le plafond de l'offre (`PolitiqueLicences`, ADR
  0020 ; refus 409 au point SCIM, ADR 0111). Un compte désactivé, par l'administration ou par `active=false` / `DELETE` SCIM,
  ne compte plus dès l'instant de sa désactivation.
- **Site actif** : site (`organisation.installation`) dont la période d'activité couvre le **jour du relevé** : ouvert au plus
  tard ce jour (`active_du <= jour`) et non fermé ce jour (`active_au` absente ou postérieure, fin exclue, comme dans VF-01a).
- **Jour du relevé** : la date civile du tenant, dans son **fuseau horaire** (`locataire.fuseau_horaire`), à l'instant du relevé.
  C'est la période de mesure : un relevé par jour et par tenant.
- **Instant du relevé** : `Horloge.maintenant()` au moment où les deux décomptes sont lus ; conservé avec le relevé.

## Options

### Où conserver les relevés

1. **Schéma `plateforme`, sans `locataire_id`** (comme la préfacture, ADR 0021) : survit à la destruction. Mais l'administration
   du tenant ne pourrait les lire qu'à travers une politique `isolation_plateforme` élargie à une jointure sur le registre, et le
   relevé serait une donnée de l'éditeur sans clé de tenant. **Écartée** : le relevé est une donnée **du** tenant, que son
   administration doit lire sous sa propre RLS.
2. **Schéma d'un module métier** (`identite`) : il serait exporté et **détruit** avec le tenant (ADR 0016, 0017), alors que la
   preuve doit survivre au contrat. **Écartée.**
3. **Schéma `locataire`, table `releve_licences`, clé `(locataire_id, jour)`, RLS forcée, politique `isolation_locataire`
   limitée au tenant courant** : le schéma `locataire` est hors du périmètre de la destruction et de l'export (fonction
   `detruire_tenant`, catalogue d'export) ; le relevé reste une donnée du tenant ; la portée plateforme n'y est **pas** reconnue.
   **Retenue.**

### Comment la plateforme lit les relevés de tous les tenants

1. **Étendre la politique à `app.portee = 'plateforme'`** : la console lirait toutes les lignes d'un coup. **Écartée** : ADR 0011
   réserve cette portée au registre et au schéma `plateforme`, et l'inspection du catalogue le vérifie ; l'affaiblir pour un
   tableau serait une régression d'isolement.
2. **Lecture tenant par tenant sous `PorteeLocataire`** : la console désigne le tenant (son existence est vérifiée dans le
   registre, en portée plateforme), puis lit ses relevés dans la portée de ce tenant, comme la préfacturation lit déjà
   `LicencesActives`. **Retenue.**

### Quand et comment relever

1. **Relevé à la demande, au calcul de la préfacture** (ADR 0021, option 3 actuelle) : aucun historique entre deux calculs.
   **Écartée** pour ENF-16.
2. **Historique dérivé des journaux** (activations, fermetures de sites) : reconstituer un décompte passé exige des journaux
   complets depuis l'origine et une logique de rejeu fragile. **Écartée.**
3. **Utilisateur actif = « s'est connecté pendant la période »** : le socle ne conserve la dernière connexion que pour les comptes
   d'annuaire ; l'étendre aux sessions fédérées ajouterait une écriture à chaque requête authentifiée, et ce n'est pas la
   licence nommée que l'offre plafonne. **Écartée** (licences concurrentes déjà reportées, ADR 0020).
4. **Instantané quotidien planifié, en ajout seul, idempotent par jour et par tenant**. **Retenue.**

## Décision

- **Tâche planifiée** (`ReleveLicencesPlanifieAdaptateur`) : à la cadence `vinafood.licences.intervalle` (une heure par défaut),
  elle parcourt les tenants **actifs** du registre (`RepertoireLocatairesActifs`, page par page) et relève chacun dans sa propre
  transaction. Un tenant en échec est journalisé et n'empêche pas les suivants. Coupée par `vinafood.licences.releve-actif:
  false` (profil de test).
- **Idempotence** : l'insertion est `INSERT … ON CONFLICT (locataire_id, jour) DO NOTHING`. Le **premier** passage du jour du
  tenant enregistre le relevé ; les passages suivants du même jour n'écrivent rien. Une cadence horaire rattrape un redémarrage
  ou une panne dans la journée ; un jour où la plateforme n'a jamais tourné reste **sans relevé**, jamais reconstitué.
- **Ajout seul** : le rôle applicatif n'a que `SELECT, INSERT` sur `locataire.releve_licences` (vérifié par
  `InspectionCatalogueTest`) ; aucune route ne modifie ni ne supprime un relevé.
- **Sources** : `LicencesActives` (port commun, `identite`) pour les utilisateurs actifs ; `DenombrementSites` (nouveau port
  commun, implémenté par `organisation`, sur le modèle de `LicencesActives`) pour les sites actifs au jour du relevé ; déclaré dans
  `organisation`, il fermerait le cycle `locataire` → `organisation` → `referentiel` → `locataire`. `locataire` ne lit
  aucune table d'un autre module.
- **Lectures** :
  - l'administration du tenant lit **ses** relevés (`GET /api/v1/licences/releves`, permission `licences.lire`, **marquée
    administrative** : le second facteur s'y applique, ADR 0111 §4) ;
  - la console de l'éditeur lit ceux d'un tenant désigné (`GET /api/v1/plateforme/locataires/{id}/licences/releves`,
    `plateforme.locataires.lire`), tenant inconnu → 404 ;
  - les deux sont paginées (taille ≤ 100), les plus récentes d'abord, filtrables par jour de début et de fin inclus.
- **Rétention** : aucune épuration n'est programmée. Les relevés sont conservés pendant toute la vie du tenant, et **après** la
  destruction de ses données (ADR 0017), pour au moins 10 ans après la fin du contrat. Ils ne figurent pas dans l'export de
  portabilité (ADR 0016), qui exclut le schéma `locataire` ; le tenant les lit par l'API ou à l'écran.

## Conséquences

- (+) ENF-16 servi par une preuve immuable, datée dans le fuseau du tenant, lisible par le client et par l'éditeur.
- (+) La RLS reste forcée ; la portée plateforme n'est étendue à aucune nouvelle table.
- (+) La préfacturation pourra calculer un prorata (ADR 0021, option 2) à partir de ces relevés sans changer leur format.
- (−) Le relevé décrit l'état au **premier passage** du jour (peu après minuit, heure du tenant), pas la pointe de la journée.
  Une pointe intrajournalière (comptes créés puis désactivés le même jour) n'est pas vue.
- (−) La lecture plateforme se fait tenant par tenant : un tableau consolidé de tous les tenants exigerait N lectures ; il n'est
  pas offert ici.
- (−) Les relevés d'un tenant détruit restent en base sans tenant actif ; leur épuration au-delà de 10 ans reste à programmer
  (module `retention`, point ouvert de VF-32).
- (−) Une table du schéma `locataire` porte désormais `locataire_id` hors du registre : la règle « le schéma `locataire` n'a que
  le registre » ne vaut plus, l'inspection du catalogue couvre déjà ce schéma (RLS forcée, tenant en tête de la clé).
