import { useTranslation } from "react-i18next";
import { useVariantesMets } from "../../application/cas-utilisation/useComposition";
import type { Controles, CoutChoix, CoutPrevisionnel, PopularitesCycle, ReferenceMenu, RepasCompose } from "../../domaine/modele/Composition";
import type { Cycle } from "../../domaine/modele/Cycle";
import {
  celluleId, commentaireDeCellule, coutDuChoix, estNonConforme, libelleDe, remplacements, repasDe, varianteDe,
} from "../../domaine/regle/composition";
import { formaterPopularite, populariteDuMets, populariteDuRepas } from "../../domaine/regle/popularite";

interface Proprietes {
  readonly cycle: Cycle;
  readonly types: readonly ReferenceMenu[];
  readonly jours: readonly number[];
  readonly controles: Controles | undefined;
  /** Popularité prévue des mets (EF-24) ; absente tant qu'elle n'est pas lue, ou si sa lecture échoue (indication seulement). */
  readonly popularites?: PopularitesCycle | undefined;
  /** Coût prévisionnel (VF-89) : présent, chaque plat montre son coût par portion ; absent, aucun coût n'est écrit. */
  readonly cout?: CoutPrevisionnel | undefined;
  /** Absent : grille en lecture (cycle en validation ou approuvé, ou sans `menu.ecrire`). */
  readonly onComposer?: ((jour: number, typeRepasId: string) => void) | undefined;
  /** Cellule qui doit recevoir le focus (lien d'un contrôle) ; `onFocalise` est appelé une fois le focus placé. */
  readonly focus: string | null;
  readonly onFocalise: () => void;
}

interface ProprietesCellule extends Omit<Proprietes, "types" | "jours"> {
  readonly jour: number;
  readonly type: ReferenceMenu;
}

/** Popularité prévue d'un mets sous son nom (« 31 % »), annoncée « Popularité prévue : 31 % » ; rien si elle n'est pas estimée. */
function PopulariteDuMets({ part }: { readonly part: number | null }) {
  const { t, i18n } = useTranslation();
  if (part === null) return null;
  return (
    <span className="popularite-mets">
      <span className="visuellement-masque">{t("menu.popularite.prevueMasquee")}</span>
      {formaterPopularite(part, i18n.language)}
    </span>
  );
}

/** Coût par portion d'un plat : montant, « Au moins … » s'il est partiel, ou « Non disponible » et sa cause écrite. */
function CoutDuPlat({ choix }: { readonly choix: CoutChoix | undefined }) {
  const { t, i18n } = useTranslation();
  if (choix === undefined) return null;
  const format = new Intl.NumberFormat(i18n.language, { style: "currency", currency: "CAD" });
  if (choix.coutParPortion === null) {
    return (
      <span className="cout-plat">
        {t("menu.coutPlat.nonDisponible")}
        {choix.cause !== null && <span className="cause-cout">{t(`menu.coutPlat.cause.${choix.cause}`)}</span>}
      </span>
    );
  }
  const montant = format.format(choix.coutParPortion);
  return (
    <span className="cout-plat">
      <span className="visuellement-masque">{t("menu.coutPlat.masque")}</span>
      {choix.estPartiel ? t("menu.cout.auMoins", { montant }) : montant}
    </span>
  );
}

/** Variantes servies du repas, écrites sous le plat : « Lait au lieu de Poulet » (noms lus du gabarit, une demande par repas). */
function useRemplacementsDuRepas(repas: RepasCompose | undefined): (recetteId: string) => readonly string[] {
  const { t } = useTranslation();
  const avecVariante = (repas?.variantes ?? []).filter((variante) => variante.substitutions.length > 0).map((variante) => variante.recetteId);
  const gabarits = useVariantesMets(avecVariante).data ?? [];
  return (recetteId) => {
    const variante = varianteDe(repas, recetteId);
    if (variante === undefined) return [];
    return remplacements(variante, gabarits.find((gabarit) => gabarit.recetteId === recetteId)).map((remplacement) => t(
      "menu.variante.remplacement", { servie: remplacement.servie ?? t("menu.variante.denreeInconnue"),
        prevue: remplacement.prevue ?? t("menu.variante.denreeInconnue") }));
  };
}

/**
 * Cellule d'un repas : choix dans l'ordre servi (le premier en gras), mentions écrites « Non conforme » et « Exception », mets
 * « recommandé » et commentaire du dernier retour sur ce repas (VF-90).
 */
function CelluleRepas({ cycle, jour, type, controles, popularites, cout, onComposer, focus, onFocalise }: ProprietesCellule) {
  const { t, i18n } = useTranslation();
  const repas = repasDe(cycle.repas, jour, type.id);
  const choix = repas?.choix ?? [];
  const nonConforme = estNonConforme(controles, jour, type.id);
  const popularite = populariteDuRepas(popularites, jour, type.id);
  const libelleType = libelleDe([type], type.id, i18n.language);
  const id = celluleId(jour, type.id);
  const remplacementsDe = useRemplacementsDuRepas(repas);
  const commentaire = commentaireDeCellule(cycle.validation, jour, type.id);
  const focaliser = (cellule: HTMLTableCellElement | null) => {
    if (cellule === null) return;
    cellule.focus();
    onFocalise();
  };
  return (
    <td id={id} ref={id === focus ? focaliser : undefined} tabIndex={-1} className={nonConforme ? "cellule-repas non-conforme" : "cellule-repas"}>
      {nonConforme && <p className="mention-repas">{t("menu.grille.nonConforme")}</p>}
      {commentaire !== undefined && <p className="commentaire-cellule">{t("menu.grille.commentaireRetour", { commentaire: commentaire.commentaire })}</p>}
      {choix.length === 0 ? <p className="mention-vide">{t("menu.grille.aucunChoix")}</p> : (
        <ol className="choix-repas">
          {choix.map((mets, rang) => (
            <li key={mets.id} className={rang === 0 ? "choix-principal" : undefined}>
              {mets.nom ?? t("menu.grille.metsInactif")}
              {repas?.recommandes.includes(mets.id) === true && <span className="mets-recommande">{t("menu.grille.recommande")}</span>}
              {remplacementsDe(mets.id).map((texte) => <span key={texte} className="variante-servie">{texte}</span>)}
              <PopulariteDuMets part={populariteDuMets(popularite, mets.id)} />
              <CoutDuPlat choix={coutDuChoix(cout, jour, type.id, mets.id)} />
            </li>
          ))}
        </ol>
      )}
      {onComposer !== undefined && (
        <button type="button" onClick={() => onComposer(jour, type.id)}>
          {t("menu.grille.composer", { repas: libelleType, jour })}
        </button>
      )}
    </td>
  );
}

/**
 * Grille jours × types de repas (maquette 09) : un tableau dont les jours sont en `th scope="col"` (avec la mention « Exception »
 * écrite) et les repas en `th scope="row"` ; chaque cellule a un identifiant, cible du focus depuis les contrôles.
 */
export function GrilleMenus({ cycle, types, jours, controles, popularites, cout, onComposer, focus, onFocalise }: Proprietes) {
  const { t, i18n } = useTranslation();
  const exceptions = new Set(cycle.exceptions.map((exception) => exception.jour));
  return (
    <table className="grille-menus">
      <caption>{t("menu.grille.legende", { premier: jours[0], dernier: jours.at(-1), duree: cycle.dureeJours })}</caption>
      <thead>
        <tr>
          <th scope="col">{t("menu.grille.repas")}</th>
          {jours.map((jour) => (
            <th key={jour} scope="col" className={exceptions.has(jour) ? "jour-exception" : undefined}>
              {t("menu.grille.jour", { jour })}
              {exceptions.has(jour) && <span className="mention-repas">{t("menu.grille.exception")}</span>}
            </th>
          ))}
        </tr>
      </thead>
      <tbody>
        {types.map((type) => (
          <tr key={type.id}>
            <th scope="row">{libelleDe([type], type.id, i18n.language)}</th>
            {jours.map((jour) => (
              <CelluleRepas key={jour} cycle={cycle} jour={jour} type={type} controles={controles} popularites={popularites}
                cout={cout} onComposer={onComposer}
                focus={focus} onFocalise={onFocalise} />
            ))}
          </tr>
        ))}
      </tbody>
    </table>
  );
}
