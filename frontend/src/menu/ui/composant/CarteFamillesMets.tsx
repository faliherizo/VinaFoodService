import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { formaterListe } from "../../../commun/domaine/regle/formatsLocaux";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useMets } from "../../application/cas-utilisation/useComposition";
import type { MetsClasse, ReferencesMenu } from "../../domaine/modele/Composition";
import { libelleDe } from "../../domaine/regle/composition";
import { FiltreTypePlat } from "./FiltreTypePlat";

interface Proprietes {
  readonly references: ReferencesMenu;
  /** Absent : carte en lecture (sans `menu.configurer`). */
  readonly onClasser?: ((mets: MetsClasse) => void) | undefined;
}

interface ProprietesTableau extends Proprietes {
  readonly mets: readonly MetsClasse[];
}

/** Mets de la page : nom, type de plat, familles écrites et « Familles de… » nommant le mets (noms accessibles distincts). */
function TableauMets({ mets, references, onClasser }: ProprietesTableau) {
  const { t, i18n } = useTranslation();
  const familles = (ids: readonly string[]) => (ids.length === 0 ? t("menu.familles.aucune")
    : formaterListe(ids.map((famille) => libelleDe(references.familles, famille, i18n.language)), i18n.language));
  const typePlat = (id: string | null) => (id === null ? t("menu.familles.sansType") : libelleDe(references.typesPlat, id, i18n.language));
  return (
    <table className="tableau-empile">
      <thead>
        <tr>
          <th scope="col">{t("menu.familles.colonne.mets")}</th>
          <th scope="col">{t("menu.familles.colonne.typePlat")}</th>
          <th scope="col">{t("menu.familles.colonne.familles")}</th>
          {onClasser !== undefined && <th scope="col">{t("menu.regles.colonne.actions")}</th>}
        </tr>
      </thead>
      <tbody>
        {mets.map((element) => (
          <tr key={element.id}>
            <td data-libelle={t("menu.familles.colonne.mets")}>{element.nom}</td>
            <td data-libelle={t("menu.familles.colonne.typePlat")}>{typePlat(element.typePlatId)}</td>
            <td data-libelle={t("menu.familles.colonne.familles")}>{familles(element.familles)}</td>
            {onClasser !== undefined && (
              <td data-libelle={t("menu.regles.colonne.actions")}>
                <button type="button" onClick={() => onClasser(element)}>{t("menu.familles.classer", { nom: element.nom })}</button>
              </td>
            )}
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/**
 * Carte « Familles des mets » (ADR 0119) : les mets du bottin par type de plat et par page, avec leurs familles d'aliments ; la
 * non-redondance et l'harmonie lisent ces familles.
 */
export function CarteFamillesMets({ references, onClasser }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const [typePlatId, setTypePlatId] = useState("");
  const [page, setPage] = useState(1);
  const mets = useMets(typePlatId, page);
  return (
    <section aria-labelledby={`${id}-titre`}>
      <h2 id={`${id}-titre`}>{t("menu.familles.titre")}</h2>
      <p>{t("menu.familles.explication")}</p>
      <FiltreTypePlat typesPlat={references.typesPlat} valeur={typePlatId} onChanger={(type) => { setTypePlatId(type); setPage(1); }} />
      {mets.isPending && <p role="status">{t("commun.chargement")}</p>}
      {mets.isError && <AlerteErreur erreur={mets.error} />}
      {mets.data !== undefined && (mets.data.elements.length === 0 ? <p>{t("menu.choix.aucunMets")}</p> : (
        <>
          <TableauMets mets={mets.data.elements} references={references} onClasser={onClasser} />
          <Pagination page={mets.data.page} totalPages={mets.data.totalPages} onChanger={setPage} />
        </>
      ))}
    </section>
  );
}
