import { useTranslation } from "react-i18next";
import type { Controles, PopularitesCycle, ReferenceMenu } from "../../domaine/modele/Composition";
import type { Cycle } from "../../domaine/modele/Cycle";
import { celluleId, estNonConforme, libelleDe, repasDe } from "../../domaine/regle/composition";
import { formaterPopularite, populariteDuMets, populariteDuRepas } from "../../domaine/regle/popularite";

interface Proprietes {
  readonly cycle: Cycle;
  readonly types: readonly ReferenceMenu[];
  readonly jours: readonly number[];
  readonly controles: Controles | undefined;
  /** Popularité prévue des mets (EF-24) ; absente tant qu'elle n'est pas lue, ou si sa lecture échoue (indication seulement). */
  readonly popularites?: PopularitesCycle | undefined;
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

/** Cellule d'un repas : choix dans l'ordre servi (le premier en gras), mentions écrites « Non conforme » et « Exception ». */
function CelluleRepas({ cycle, jour, type, controles, popularites, onComposer, focus, onFocalise }: ProprietesCellule) {
  const { t, i18n } = useTranslation();
  const repas = repasDe(cycle.repas, jour, type.id);
  const choix = repas?.choix ?? [];
  const nonConforme = estNonConforme(controles, jour, type.id);
  const popularite = populariteDuRepas(popularites, jour, type.id);
  const libelleType = libelleDe([type], type.id, i18n.language);
  const id = celluleId(jour, type.id);
  const focaliser = (cellule: HTMLTableCellElement | null) => {
    if (cellule === null) return;
    cellule.focus();
    onFocalise();
  };
  return (
    <td id={id} ref={id === focus ? focaliser : undefined} tabIndex={-1} className={nonConforme ? "cellule-repas non-conforme" : "cellule-repas"}>
      {nonConforme && <p className="mention-repas">{t("menu.grille.nonConforme")}</p>}
      {choix.length === 0 ? <p className="mention-vide">{t("menu.grille.aucunChoix")}</p> : (
        <ol className="choix-repas">
          {choix.map((mets, rang) => (
            <li key={mets.id} className={rang === 0 ? "choix-principal" : undefined}>
              {mets.nom ?? t("menu.grille.metsInactif")}
              <PopulariteDuMets part={populariteDuMets(popularite, mets.id)} />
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
export function GrilleMenus({ cycle, types, jours, controles, popularites, onComposer, focus, onFocalise }: Proprietes) {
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
                onComposer={onComposer}
                focus={focus} onFocalise={onFocalise} />
            ))}
          </tr>
        ))}
      </tbody>
    </table>
  );
}
