import { useState } from "react";
import { useTranslation } from "react-i18next";
import { formaterListe } from "../../../commun/domaine/regle/formatsLocaux";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useModifications } from "../../application/cas-utilisation/useComposition";
import type { ReferencesMenu } from "../../domaine/modele/Composition";
import type { Cycle } from "../../domaine/modele/Cycle";
import { libelleDe, nomDeLaPersonne } from "../../domaine/regle/composition";

interface Proprietes {
  readonly cycle: Cycle;
  readonly references: ReferencesMenu;
  readonly noms: ReadonlyMap<string, string>;
  readonly onFermer: () => void;
}

/** Instant lisible dans la langue de l'interface. */
function instant(iso: string, langue: string): string {
  return new Intl.DateTimeFormat(langue, { dateStyle: "medium", timeStyle: "short" }).format(new Date(iso));
}

/**
 * Historique des remplacements de repas (EF-27), du plus récent au plus ancien : repas, choix avant et après, mets recommandés écartés,
 * motif, auteur (son nom affiché, VF-90), instant.
 * Un mets qui n'est plus servi dans le cycle n'a pas de nom connu : il est dit « retiré du cycle ».
 */
export function ModaleHistorique({ cycle, references, noms, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const [page, setPage] = useState(1);
  const modifications = useModifications(cycle.id, page);
  const liste = (ids: readonly string[]) => (ids.length === 0 ? t("menu.historique.aucunChoix")
    : formaterListe(ids.map((id) => noms.get(id) ?? t("menu.historique.metsRetire")), i18n.language));
  return (
    <ModaleDialogue titre={t("menu.historique.titre", { nom: cycle.nom })} onFermer={onFermer}>
      {modifications.isPending && <p role="status">{t("commun.chargement")}</p>}
      {modifications.isError && <AlerteErreur erreur={modifications.error} />}
      {modifications.data !== undefined && (modifications.data.elements.length === 0 ? <p>{t("menu.historique.aucune")}</p> : (
        <>
          <ol className="ligne-du-temps">
            {modifications.data.elements.map((modification) => (
              <li key={`${modification.le}-${String(modification.jour)}-${modification.typeRepasId}`}>
                <p><strong>{t("menu.historique.repas", { jour: modification.jour,
                  repas: libelleDe(references.typesRepas, modification.typeRepasId, i18n.language) })}</strong></p>
                <p>{t("menu.historique.avant", { mets: liste(modification.avant) })}</p>
                <p>{t("menu.historique.apres", { mets: liste(modification.apres) })}</p>
                {modification.recommandesEcartes.length > 0 && (
                  <p>{t("menu.historique.ecartes", { mets: liste(modification.recommandesEcartes) })}</p>
                )}
                {modification.motif !== null && <p>{t("menu.historique.motif", { motif: modification.motif })}</p>}
                <p>{t("menu.historique.auteur", { auteur: nomDeLaPersonne(modification.auteur, modification.auteurNom),
                  instant: instant(modification.le, i18n.language) })}</p>
              </li>
            ))}
          </ol>
          <Pagination page={modifications.data.page} totalPages={modifications.data.totalPages} onChanger={setPage} />
        </>
      ))}
    </ModaleDialogue>
  );
}
