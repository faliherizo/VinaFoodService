# Guide DDD / Clean / CQRS — où va chaque classe

> Une responsabilité = un paquet ([ADR 0002](../adr/0002-ddd-clean-architecture-paquets.md)). Le suffixe d'une classe impose
> son paquet et le paquet n'accepte que ses suffixes : `ResidenceTest` (Java) et la règle ESLint `vinafood/nommage` (TS) le vérifient.
> Exemples tirés du code livré (modules `referentiel`, `patient`, `audit`).

## 1. Serveur (Java)

| Responsabilité | Paquet | Nom | Exemple livré |
|---|---|---|---|
| Agrégat, entité (porte ses règles) | `domaine.entite` | nom métier | `TypeIdentifiant.activer(justification)`, `Patient.ajouterIdentifiant(...)` |
| Objet valeur (immuable, se valide) | `domaine.valeur` | nom métier | `CodeTypeIdentifiant`, `ValeurSaisie`, `ValeurMasquee`, `NomPatient` |
| Événement publié | `domaine.evenement` | participe passé ; **types neutres** (UUID, texte) | `IdentifiantDemasque` |
| Exception métier (code stable) | `domaine.exception` | situation | `IdentifiantDejaAttribue` (409), `PatientIntrouvable` (404) |
| Stratégie sélectionnable par la configuration | `domaine.politique` | `Politique…` | `PolitiqueLuhn`, `PolitiqueMotif`, registre `PolitiquesValidationIdentifiant` |
| Port de sauvegarde d'un agrégat | `domaine.port` | `…Repository` | `PatientRepository`, `TypeIdentifiantRepository` |
| Intention d'écriture | `application.commande` | `…Commande` (record) | `CreerPatientCommande` |
| Son exécution (une méthode `traiter`) | `application.commande.gestionnaire` | `…Gestionnaire` | `CreerPatientGestionnaire` |
| Intention de lecture | `application.requete` | `…Requete` (record) | `RechercherPatientsRequete`, `DemasquerIdentifiantRequete` |
| Son exécution (ne charge jamais d'agrégat) | `application.requete.gestionnaire` | `…Gestionnaire` | `RechercherPatientsGestionnaire` |
| Modèle de lecture | `application.vue` | `…Vue` (record) | `PatientVue`, `TypeIdentifiantVue` |
| Critères, tri | `application.critere` | `Criteres…`, `ChampTri…` | `CriteresRecherchePatients`, `ChampTriPatient` |
| Validation de la demande (toutes les erreurs d'un coup) | `application.validator` | `…Validator`, `…Validation`, `…Validee` | `CreerPatientValidator` → `CreationPatientValidee`, `PhotoValidation` → `PhotoValidee` |
| Conversion domaine → vue, partagée par plusieurs gestionnaires | `application.mappeur` | `…Mappeur` | `PhotoMappeur` |
| Collaborateur partagé par plusieurs cas d'utilisation d'un module (lecture composée, habillage, écritures communes) — sans état, sans cadriciel | `application.service` | nom métier | `SourcesLigneTemps` (`suivi`, ADR 0050), `Ecritures`, `Habillage` (`intervention`, ADR 0052) |
| Port sortant / de lecture / publié | `application.port` | `…Lecture`, nom du service | `PatientLecture`, `ChiffrementIdentifiants`, `VerificationIdentifiants` (publié) |
| Adaptateur de persistance | `infrastructure.persistance.adaptateur` | `…Adaptateur` | `PatientRepositoryAdaptateur` |
| Forme persistée | `infrastructure.persistance.enregistrement` | `…Enregistrement` (record) | `IdentifiantPatientEnregistrement` |
| Conversion persistance | `infrastructure.persistance.mappeur` | `…Mappeur` | `PatientPersistanceMappeur`, `PatientVueMappeur` |
| Requêtes SQL | `infrastructure.persistance.sql` | `…Sql` | `PatientLectureSql` |
| Adaptateur vers un service ou un autre module | `infrastructure.<externe>.adaptateur` | `…Adaptateur` | `chiffrement.adaptateur.ChiffrementIdentifiantsAdaptateur`, `referentiel.adaptateur.TypesIdentifiantReferentielAdaptateur` |
| Écouteur d'événement | `infrastructure.evenement` | `…Ecouteur` | `IdentifiantDemasqueEcouteur` (module `audit`) |
| Règles d'accès (route × permission) | `infrastructure.securite` | `ReglesAcces…` | `ReglesAccesPatient` |
| Propriétés | `infrastructure.proprietes` | `Proprietes…` (record) | `ProprietesChiffrement` |
| Câblage Spring | `infrastructure.config` | `Configuration…` | `ConfigurationPatient` |
| Contrôleur REST (traduit HTTP seulement) | `api.controller` | `…Controller` | `PatientController`, `DemasquageIdentifiantController` |
| DTO HTTP | `api.dto` | `…Demande`, `…Reponse` | `RecherchePatientsDemande` |
| Conversion de structure DTO ⇄ commande/vue | `api.mappeur` | `…Mappeur` | `RecherchePatientsMappeur` |
| Conversion de sens (exception → problème) | `api.traducteur` | `…Traducteur` | `ProblemeTraducteur` |

**Règles de dépendance :** `api → application → domaine` ; `infrastructure → application → domaine` ; jamais `infrastructure → api`.
Un module n'importe d'un autre que ses `application.port`, `application.vue` et `domaine.evenement`.

**Ajouter un algorithme de validation d'identifiant** (exemple d'extension par ajout) : créer `PolitiqueNam` dans
`referentiel.domaine.politique`, l'ajouter à `PolitiquesValidationIdentifiant.disponibles()`, écrire son test. Aucun `switch` à
modifier ; le tenant peut ensuite choisir le code `NAM` dans sa console.

## 2. Client (React / TypeScript)

| Responsabilité | Dossier | Nom | Exemple livré |
|---|---|---|---|
| Modèle et fonctions pures du domaine | `<module>/domaine/modele` | `NomMetier.ts` | `Patient.ts` (`libelleType`) |
| Règle métier | `<module>/domaine/regle` | `verbe.ts` | `estRechercheValide.ts` |
| Erreurs | `<module>/domaine/erreur` | `Erreurs….ts` | `commun/domaine/erreur/ErreursApi.ts` |
| Port | `<module>/application/port` | `NomDuPort.ts` | `PatientGateway.ts` |
| Cas d'utilisation (un hook par cas) | `<module>/application/cas-utilisation` | `use….ts` | `useRecherchePatients.ts`, `useDemasquage.ts` |
| Clés de cache (préfixées du tenant) | `<module>/application/cle` | `cles….ts` | `clesPatient.ts` |
| Adaptateur HTTP | `<module>/infrastructure/http` | `…Http….ts` | `PatientGatewayHttp.ts` |
| DTO / mappeur | `<module>/infrastructure/{dto,mappeur}` | `…Dto.ts`, `mappeur….ts` | `PatientDto.ts`, `mappeurPatient.ts` |
| Page, modale, composant | `<module>/ui/{page,modale,composant}` | `Page….tsx`, `Modale….tsx` | `PageFichePatient.tsx`, `ModaleDemasquage.tsx` |
| Racine de composition (seule à connaître les adaptateurs) | `app/composition` | `creer….ts` | `creerDependances.ts` |

L'UI affiche, l'application orchestre, le domaine décide, l'infrastructure adapte. Aucun `fetch` hors de `infrastructure/http` ;
aucun libellé en dur (fichiers `commun/i18n/ressources/{fr-CA,en-CA}.json`, parité vérifiée) ; ajout, modification et
confirmation passent par une modale native (`ModaleDialogue`, `<dialog>` + `showModal()`).

## 3. Tests

| Niveau | Où | Exemple |
|---|---|---|
| Unitaire du domaine (100 %) | `src/test/java/.../domaine` | `PatientTest`, `PolitiquesValidationTest` |
| Applicatif avec doublures | `.../application` | `DemasquerIdentifiantTest` |
| Contrat de port, contre **chaque** implémentation | interface `…Contrat` + une classe par implémentation | `PatientRepositoryContrat` → `PatientRepositoryMemoireTest`, `PatientRepositoryAdaptateurTest` ; `contratPatientGateway` (TS) |
| Intégration (PostgreSQL réel, RLS) | hérite de `IntegrationPostgres` | `PatientControllerTest`, `InspectionCatalogueTest` |
| Architecture et conventions | racine des tests | `ArchitectureTest`, `ResidenceTest`, `ConventionsTestsTest` |
| Bout en bout | projet `e2e/` | `tests/ecrans.spec.ts` (axe-core × 4 largeurs) |
