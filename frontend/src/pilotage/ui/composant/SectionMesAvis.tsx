import { useState } from "react";
import { Link } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useMarquerAvisLu, useMesAvis } from "../../application/cas-utilisation/useAbonnementsAlertes";
import type { AvisAlerte } from "../../domaine/modele/Alerte";
import { AVIS_PAR_PAGE } from "../../domaine/regle/abonnements";
import type { FormatsAlertes } from "./useFormatsAlertes";

interface ProprietesAvis {
  readonly avis: AvisAlerte;
  readonly formats: FormatsAlertes;
  readonly enCours: boolean;
  readonly onLu: (id: string) => void;
}

function Avis({ avis, formats, enCours, onLu }: ProprietesAvis) {
  const { t, horodatage } = formats;
  const phrase = t("pilotage.alertes.avis.phrase", { type: t(`pilotage.alertes.type.${avis.type}`), site: avis.nomSite ?? "",
    date: horodatage(avis.emisLe) });
  return (
    <li>
      <span>{avis.lu ? phrase : <strong>{phrase}</strong>}</span>
      <span className="actions">
        <Link to={avis.lien} className="bouton">{t("pilotage.alertes.avis.voir")}</Link>
        {avis.lu
          ? <span>{t("pilotage.alertes.avis.lu")}</span>
          : <button type="button" disabled={enCours} onClick={() => { onLu(avis.id); }}>{t("pilotage.alertes.avis.marquerLu")}</button>}
      </span>
    </li>
  );
}

/** Mes avis d'alertes (VF-50) : alertes nouvelles des cibles que je suis, avec un lien vers la liste filtrée. */
export function SectionMesAvis({ formats }: { readonly formats: FormatsAlertes }) {
  const { t } = formats;
  const [page, setPage] = useState(1);
  const avis = useMesAvis(page, AVIS_PAR_PAGE);
  const lecture = useMarquerAvisLu();
  const donnees = avis.data;
  return (
    <section aria-labelledby="titre-mes-avis" aria-busy={avis.isPending || avis.isPlaceholderData}>
      <h2 id="titre-mes-avis">{t("pilotage.alertes.avis.titre")}</h2>
      {avis.isError && <AlerteErreur erreur={avis.error} />}
      {lecture.isError && <AlerteErreur erreur={lecture.error} />}
      {donnees !== undefined && (
        <>
          <p role="status" aria-live="polite">{t("pilotage.alertes.avis.nonLus", { count: donnees.nonLus })}</p>
          {donnees.avis.length > 0 && (
            <>
              <ul className="liste-alertes">
                {donnees.avis.map((recu) => (
                  <Avis key={recu.id} avis={recu} formats={formats} enCours={lecture.isPending} onLu={(id) => { lecture.mutate(id); }} />
                ))}
              </ul>
              <Pagination page={donnees.page} totalPages={donnees.totalPages} onChanger={setPage} />
            </>
          )}
        </>
      )}
    </section>
  );
}
