import { useEffect, useRef, useState } from "react";
import { useSearchParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useAnomalies } from "../../application/cas-utilisation/useAnomalies";
import type { Anomalie, FiltresAnomalies } from "../../domaine/modele/Anomalie";
import { ANOMALIES_PAR_PAGE, filtresAnomalies, versAdresseAnomalies } from "../../domaine/regle/anomalies";
import { ExportAnomalies } from "../composant/ExportAnomalies";
import { FiltresListeAnomalies } from "../composant/FiltresListeAnomalies";
import { TableauAnomalies } from "../composant/TableauAnomalies";
import { useFormatsAnomalies, type FormatsAnomalies } from "../composant/useFormatsAnomalies";
import { ModaleExaminerAnomalie } from "../modale/ModaleExaminerAnomalie";

/** Détecteurs en échec : annoncés, les anomalies des autres détecteurs restent affichées. */
function Indisponibles({ detecteurs, formats }: { readonly detecteurs: readonly string[]; readonly formats: FormatsAnomalies }) {
  if (detecteurs.length === 0) return null;
  return <p role="status" className="precision">{formats.t("pilotage.anomalies.indisponibles", { count: detecteurs.length })}</p>;
}

/** Filtres et page lus dans l'adresse ; un changement s'ajoute à la dernière adresse demandée. */
function useAdresseAnomalies() {
  const [adresse, setAdresse] = useSearchParams();
  // Une navigation est une transition : deux filtres choisis avant le rendu du premier partiraient de la même adresse, et le
  // second effacerait le premier. La dernière adresse demandée est donc gardée, et chaque changement s'y ajoute.
  const demandee = useRef(adresse);
  useEffect(() => { demandee.current = adresse; }, [adresse]);
  const naviguer = (changement: Partial<FiltresAnomalies>, suivante: number) => {
    const suivantes = new URLSearchParams(versAdresseAnomalies(
      { ...filtresAnomalies((nom) => demandee.current.get(nom)).filtres, ...changement }, suivante));
    demandee.current = suivantes;
    setAdresse(suivantes);
  };
  return { ...filtresAnomalies((nom) => adresse.get(nom)), naviguer };
}

/**
 * Anomalies de saisie (VF-31 ; EF-63, maquette 24) : liste paginée de la plus grave à la moins grave, filtres par type, site, état
 * et premier jour (dans l'adresse), examen d'une anomalie (facteurs, analyses faussées, correction, historique) et décision ; export
 * CSV de toutes les anomalies filtrées (VF-83).
 */
export function PageAnomalies() {
  const formats = useFormatsAnomalies();
  const { t } = formats;
  const { filtres, page, naviguer } = useAdresseAnomalies();
  const anomalies = useAnomalies(filtres, page, ANOMALIES_PAR_PAGE);
  const [aExaminer, setAExaminer] = useState<Anomalie | null>(null);
  const donnees = anomalies.data;
  return (
    <main aria-busy={anomalies.isPending || anomalies.isPlaceholderData}>
      <h1>{t("pilotage.anomalies.titre")}</h1>
      <p>{t("pilotage.anomalies.explication")}</p>
      <FiltresListeAnomalies filtres={filtres} sites={donnees?.sites ?? []} formats={formats} onChanger={(changement) => { naviguer(changement, 1); }} />
      <ExportAnomalies filtres={filtres} formats={formats} />
      {anomalies.isPending && <p role="status">{t("commun.chargement")}</p>}
      {anomalies.isError && <AlerteErreur erreur={anomalies.error} />}
      {donnees !== undefined && (
        <>
          <Indisponibles detecteurs={donnees.indisponibles} formats={formats} />
          <p role="status" aria-live="polite">
            {donnees.total === 0 ? t("pilotage.anomalies.aucune", { depuis: formats.date(donnees.depuis) })
              : t("pilotage.anomalies.total", { count: donnees.total, aExaminer: donnees.aExaminer, depuis: formats.date(donnees.depuis) })}
          </p>
          {donnees.anomalies.length > 0 && (
            <>
              <TableauAnomalies anomalies={donnees.anomalies} formats={formats} onExaminer={setAExaminer} />
              <Pagination page={donnees.page} totalPages={donnees.totalPages} onChanger={(suivante) => { naviguer({}, suivante); }} />
            </>
          )}
        </>
      )}
      {aExaminer !== null && <ModaleExaminerAnomalie anomalie={aExaminer} formats={formats} onFermer={() => { setAExaminer(null); }} />}
    </main>
  );
}
