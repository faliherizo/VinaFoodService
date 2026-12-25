import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Link, useNavigate, useParams } from "react-router";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { formaterDateCivile } from "../../../commun/domaine/regle/formatsLocaux";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import {
  useControles, useCoutPrevisionnel, useCreerNouvelleVersion, usePopularites, useReferencesComposition, useTransitionCycle,
} from "../../application/cas-utilisation/useComposition";
import { useCycle } from "../../application/cas-utilisation/useCycles";
import { useSites } from "../../application/cas-utilisation/useReferencesMenu";
import type { ReferenceMenu, ReferencesMenu } from "../../domaine/modele/Composition";
import { estModifiable, nomDuSite, recoitUneNouvelleVersion, type Cycle } from "../../domaine/modele/Cycle";
import {
  celluleId, fenetre, joursAffiches, LARGEUR_COUTS_PAR_PLAT, nomDeLaPersonne, nomsDesMets, premierJourAffichant, typesAffiches,
} from "../../domaine/regle/composition";
import { CarteControles } from "../composant/CarteControles";
import { CarteCoutPrevisionnel } from "../composant/CarteCoutPrevisionnel";
import { GrilleMenus } from "../composant/GrilleMenus";
import { useLargeurFenetre } from "../composant/useLargeurFenetre";
import { ModaleChoixRepas } from "../modale/ModaleChoixRepas";
import { ModaleHistorique } from "../modale/ModaleHistorique";
import { ModaleRetour } from "../modale/ModaleRetour";

/** Ce que l'utilisatrice peut faire ; le serveur refuse de toute façon ce qui dépasse ses permissions. */
export interface PermissionsCycle {
  /** `menu.ecrire` : composer les repas et soumettre. */
  readonly peutEcrire: boolean;
  /** `menu.valider` : approuver ou retourner un cycle soumis. */
  readonly peutValider: boolean;
  /** `cout.lire` : coût prévisionnel. */
  readonly peutLireCouts: boolean;
}

type Modale =
  | { readonly nature: "choix"; readonly jour: number; readonly typeRepasId: string }
  | { readonly nature: "historique" }
  | { readonly nature: "retour" };

interface ProprietesCycle {
  readonly cycle: Cycle;
  readonly permissions: PermissionsCycle;
  readonly enRechargement: boolean;
  readonly onRecharger: () => void;
}

/** Refus d'une transition : conflit de version (relire), sinon le code annoncé (cycle vide, non conforme, même personne…). */
function ErreurTransition({ erreur, enRechargement, onRecharger }: { readonly erreur: Error; readonly enRechargement: boolean;
  readonly onRecharger: () => void }) {
  if (erreur instanceof ErreurApi && erreur.conflit !== null) {
    return <AlerteConflitVersion conflit={erreur.conflit} enRechargement={enRechargement} onRecharger={onRecharger} />;
  }
  return <AlerteErreur erreur={erreur} />;
}

/** Instant lisible dans la langue de l'interface. */
function instant(iso: string, langue: string): string {
  return new Intl.DateTimeFormat(langue, { dateStyle: "medium", timeStyle: "short" }).format(new Date(iso));
}

/**
 * Lignée des versions (VF-90) : numéro de la version, lien vers la précédente (qui l'a créée et quand) et vers la nouvelle version qui
 * la suit ; rien pour une première version sans suivante.
 */
function LigneeDuCycle({ cycle }: { readonly cycle: Cycle }) {
  const { t, i18n } = useTranslation();
  const lignee = cycle.lignee;
  if (lignee.precedenteId === null && lignee.suivanteId === null) return null;
  return (
    <div className="bandeau-version">
      <p>{t("menu.lignee.numero", { numero: lignee.numero })}</p>
      {lignee.precedenteId !== null && <Link to={`/planification/cycles/${lignee.precedenteId}`}>{t("menu.lignee.precedente")}</Link>}
      {lignee.creeePar !== null && lignee.creeeLe !== null && (
        <span>{t("menu.lignee.creeePar", { auteur: nomDeLaPersonne(lignee.creeePar, lignee.creeeParNom),
          instant: instant(lignee.creeeLe, i18n.language) })}</span>
      )}
      {lignee.suivanteId !== null && <Link to={`/planification/cycles/${lignee.suivanteId}`}>{t("menu.lignee.suivante")}</Link>}
    </div>
  );
}

/**
 * En-tête : site, durée, premier jour, version, état écrit, lignée des versions, la dernière soumission ou décision (noms affichés,
 * VF-90), le commentaire général d'un retour, et si les contrôles lisent les règles figées à l'approbation.
 */
function EnteteCycle({ cycle }: { readonly cycle: Cycle }) {
  const { t, i18n } = useTranslation();
  const sites = useSites().data ?? [];
  const validation = cycle.validation;
  return (
    <>
      <p className="sous-titre-recette">
        <span>{t("menu.cycle.resume", { site: nomDuSite(sites, cycle.siteId), duree: t("menu.duree", { count: cycle.dureeJours }),
          debut: formaterDateCivile(cycle.debut, i18n.language), version: cycle.version })}</span>
        <span className="pastille">{t(`menu.etat.${cycle.etat}`)}</span>
      </p>
      <LigneeDuCycle cycle={cycle} />
      {validation.soumisPar !== null && <p>{t("menu.cycle.soumisPar", { auteur: nomDeLaPersonne(validation.soumisPar, validation.soumisParNom) })}</p>}
      {validation.decidePar !== null && <p>{t("menu.cycle.decidePar", { auteur: nomDeLaPersonne(validation.decidePar, validation.decideParNom) })}</p>}
      {validation.commentaires.length > 0 && <p>{t("menu.cycle.commentairesCellules", { count: validation.commentaires.length })}</p>}
      {validation.reglesFigeesLe !== null && <p>{t("menu.cycle.reglesFigees", { instant: instant(validation.reglesFigeesLe, i18n.language) })}</p>}
      {validation.commentaire !== null && (
        <div className="bandeau-version">
          <p>{t("menu.cycle.commentaireRetour")}</p>
          <span>{validation.commentaire}</span>
        </div>
      )}
    </>
  );
}

interface ProprietesCommandes extends ProprietesCycle {
  readonly onOuvrir: (modale: Modale) => void;
}

/**
 * Commandes selon l'état et les permissions : soumettre (brouillon, retourné), approuver ou retourner (en validation), créer la
 * nouvelle version d'un cycle approuvé (VF-90 : l'écran passe à elle), historique.
 */
function CommandesCycle({ cycle, permissions, enRechargement, onRecharger, onOuvrir }: ProprietesCommandes) {
  const { t } = useTranslation();
  const naviguer = useNavigate();
  const transition = useTransitionCycle(cycle.id);
  const nouvelleVersion = useCreerNouvelleVersion(cycle.id);
  const seSoumet = permissions.peutEcrire && estModifiable(cycle);
  const seDecide = permissions.peutValider && cycle.etat === "EN_VALIDATION";
  const seReprend = permissions.peutEcrire && recoitUneNouvelleVersion(cycle);
  const creer = () => nouvelleVersion.mutate(undefined, { onSuccess: (id) => { void naviguer(`/planification/cycles/${id}`); } });
  return (
    <>
      <div className="actions commandes-recette">
        {seSoumet && (
          <button type="button" className="principal" disabled={transition.isPending}
            onClick={() => transition.mutate({ nature: "soumission", version: cycle.version })}>
            {t("menu.cycle.soumettre")}
          </button>
        )}
        {seDecide && (
          <button type="button" className="principal" disabled={transition.isPending}
            onClick={() => transition.mutate({ nature: "approbation", version: cycle.version })}>
            {t("menu.cycle.approuver")}
          </button>
        )}
        {seDecide && <button type="button" onClick={() => onOuvrir({ nature: "retour" })}>{t("menu.cycle.retourner")}</button>}
        {seReprend && (
          <button type="button" className="principal" disabled={nouvelleVersion.isPending} onClick={creer}>
            {t("menu.cycle.nouvelleVersion")}
          </button>
        )}
        <button type="button" onClick={() => onOuvrir({ nature: "historique" })}>{t("menu.cycle.historique")}</button>
      </div>
      {transition.error !== null && (
        <ErreurTransition erreur={transition.error} enRechargement={enRechargement} onRecharger={() => { onRecharger(); transition.reset(); }} />
      )}
      {nouvelleVersion.error !== null && <AlerteErreur erreur={nouvelleVersion.error} />}
    </>
  );
}

interface ProprietesModale extends ProprietesCycle {
  readonly modale: Modale;
  readonly references: ReferencesMenu;
  readonly noms: ReadonlyMap<string, string>;
  readonly onFermer: () => void;
}

/** Une seule modale montée à la fois ; la démonter la ferme. */
function ModaleCourante({ modale, cycle, references, noms, enRechargement, onRecharger, onFermer }: ProprietesModale) {
  switch (modale.nature) {
    case "choix":
      return <ModaleChoixRepas cycle={cycle} jour={modale.jour} typeRepasId={modale.typeRepasId} references={references}
        enRechargement={enRechargement} onRecharger={onRecharger} onFermer={onFermer} />;
    case "historique":
      return <ModaleHistorique cycle={cycle} references={references} noms={noms} onFermer={onFermer} />;
    case "retour":
      return <ModaleRetour cycle={cycle} typesRepas={references.typesRepas} onFermer={onFermer} />;
  }
}

/** Fenêtre de jours affichée : 7, 3 sur tablette, 1 sur téléphone ; elle reste alignée quand la largeur change. */
interface FenetreJours {
  readonly jours: readonly number[];
  readonly nombre: number;
  readonly premier: number;
  readonly afficher: (premier: number) => void;
}

function useFenetreJours(duree: number): FenetreJours {
  const nombre = joursAffiches(useLargeurFenetre());
  const [demande, setDemande] = useState(1);
  const premier = premierJourAffichant(Math.min(demande, duree), nombre);
  return { jours: fenetre(premier, nombre, duree), nombre, premier, afficher: setDemande };
}

/** « Jours précédents » et « Jours suivants », désactivés aux bornes du cycle. */
function NavigationJours({ fenetreJours, duree }: { readonly fenetreJours: FenetreJours; readonly duree: number }) {
  const { t } = useTranslation();
  const { jours, nombre, premier, afficher } = fenetreJours;
  return (
    <nav className="actions navigation-photos" aria-label={t("menu.grille.navigation")}>
      <button type="button" disabled={premier === 1} onClick={() => afficher(Math.max(1, premier - nombre))}>
        {t("menu.grille.precedents", { count: nombre })}
      </button>
      <button type="button" disabled={(jours.at(-1) ?? duree) >= duree} onClick={() => afficher(premier + nombre)}>
        {t("menu.grille.suivants", { count: nombre })}
      </button>
    </nav>
  );
}

interface ProprietesCartes {
  readonly cycle: Cycle;
  readonly references: ReferencesMenu;
  readonly peutLireCouts: boolean;
  readonly onAller: (jour: number, typeRepasId: string) => void;
}

/** Cartes « Contrôles du cycle » et « Coût prévisionnel » (celle-ci avec `cout.lire`). */
function CartesCycle({ cycle, references, peutLireCouts, onAller }: ProprietesCartes) {
  const controles = useControles(cycle.id);
  const cout = useCoutPrevisionnel(cycle.id, peutLireCouts);
  const noms = nomsDesMets(cycle.repas);
  return (
    <div className="colonnes-cycle">
      {controles.isError && <AlerteErreur erreur={controles.error} />}
      {controles.data !== undefined && <CarteControles controles={controles.data} references={references} noms={noms} onAller={onAller} />}
      {cout.isError && <AlerteErreur erreur={cout.error} />}
      {cout.data !== undefined && <CarteCoutPrevisionnel cout={cout.data} noms={noms} />}
    </div>
  );
}

interface ProprietesGrille {
  readonly cycle: Cycle;
  readonly types: readonly ReferenceMenu[];
  readonly jours: readonly number[];
  readonly focus: string | null;
  readonly onFocalise: () => void;
  readonly onComposer: ((jour: number, typeRepasId: string) => void) | undefined;
  readonly peutLireCouts: boolean;
}

/** Case « Afficher les coûts par plat » (VF-89) : cochée d'office à 1 680 px et plus, tant que l'utilisatrice n'a rien choisi. */
function useCoutsParPlat(): { readonly affiches: boolean; readonly changer: (affiches: boolean) => void } {
  const largeur = useLargeurFenetre();
  const [choisi, setChoisi] = useState<boolean | null>(null);
  return { affiches: choisi ?? largeur >= LARGEUR_COUTS_PAR_PLAT, changer: setChoisi };
}

/**
 * Grille du cycle, signalée par les contrôles ; sans type de repas désigné, l'explication en tient lieu. Avec `cout.lire`, la case
 * « Afficher les coûts par plat » montre le coût par portion de chaque plat (aucune demande au coût sans cette permission).
 */
function GrilleCycle({ cycle, types, jours, focus, onFocalise, onComposer, peutLireCouts }: ProprietesGrille) {
  const { t } = useTranslation();
  const controles = useControles(cycle.id);
  const popularites = usePopularites(cycle.id);
  const coutsParPlat = useCoutsParPlat();
  const cout = useCoutPrevisionnel(cycle.id, peutLireCouts);
  if (types.length === 0) return <p>{t("menu.grille.aucunTypeRepas")}</p>;
  return (
    <>
      {peutLireCouts && (
        <label className="case">
          <input type="checkbox" checked={coutsParPlat.affiches} onChange={(evenement) => coutsParPlat.changer(evenement.currentTarget.checked)} />
          {t("menu.coutPlat.afficher")}
        </label>
      )}
      <div className="region-grille">
        <GrilleMenus cycle={cycle} types={types} jours={jours} controles={controles.data} popularites={popularites.data}
          cout={peutLireCouts && coutsParPlat.affiches ? cout.data : undefined} onComposer={onComposer} focus={focus} onFocalise={onFocalise} />
      </div>
    </>
  );
}

/** Cycle lu : en-tête, commandes, navigation par jours, grille, contrôles et coût prévisionnel. */
function ContenuCycle({ cycle, permissions, enRechargement, onRecharger }: ProprietesCycle) {
  const [modale, setModale] = useState<Modale | null>(null);
  const [focus, setFocus] = useState<string | null>(null);
  const references = useReferencesComposition();
  const fenetreJours = useFenetreJours(cycle.dureeJours);
  const refs: ReferencesMenu = references.data ?? { typesRepas: [], familles: [], typesPlat: [], typesSite: [] };
  const aller = (jour: number, typeRepasId: string) => {
    fenetreJours.afficher(premierJourAffichant(jour, fenetreJours.nombre));
    setFocus(celluleId(jour, typeRepasId));
  };
  const composer = (jour: number, typeRepasId: string) => setModale({ nature: "choix", jour, typeRepasId });
  return (
    <>
      <EnteteCycle cycle={cycle} />
      <CommandesCycle cycle={cycle} permissions={permissions} enRechargement={enRechargement} onRecharger={onRecharger} onOuvrir={setModale} />
      <NavigationJours fenetreJours={fenetreJours} duree={cycle.dureeJours} />
      {references.isError && <AlerteErreur erreur={references.error} />}
      {references.isSuccess && <GrilleCycle cycle={cycle} types={typesAffiches(refs.typesRepas, cycle.repas)} jours={fenetreJours.jours}
        focus={focus} onFocalise={() => setFocus(null)} onComposer={permissions.peutEcrire && estModifiable(cycle) ? composer : undefined}
        peutLireCouts={permissions.peutLireCouts} />}
      <CartesCycle cycle={cycle} references={refs} peutLireCouts={permissions.peutLireCouts} onAller={aller} />
      {modale !== null && <ModaleCourante modale={modale} cycle={cycle} permissions={permissions} references={refs}
        noms={nomsDesMets(cycle.repas)} enRechargement={enRechargement} onRecharger={onRecharger} onFermer={() => setModale(null)} />}
    </>
  );
}

/** Cycle de menus (VF-08, maquette 09) : menus du cycle, contrôles des règles, coût prévisionnel et validation. */
export function PageCycle(permissions: PermissionsCycle) {
  const { t } = useTranslation();
  const id = String(useParams()["id"]);
  const cycle = useCycle(id);
  return (
    <main>
      <p><Link to="/planification/cycles">{t("menu.cycle.retour")}</Link></p>
      <h1>{cycle.data === undefined ? t("menu.cycle.titre") : cycle.data.nom}</h1>
      {cycle.isPending && <p role="status">{t("commun.chargement")}</p>}
      {cycle.isError && <AlerteErreur erreur={cycle.error} />}
      {cycle.data !== undefined && <ContenuCycle cycle={cycle.data} permissions={permissions} enRechargement={cycle.isFetching}
        onRecharger={() => { void cycle.refetch(); }} />}
    </main>
  );
}
