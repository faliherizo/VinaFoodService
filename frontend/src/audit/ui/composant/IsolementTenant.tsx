import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useIsolement } from "../../application/cas-utilisation/usePreuves";
import { estIsolee, type AttestationIsolement } from "../../domaine/modele/Preuves";

/** Verdict de l'attestation d'isolement et tables non isolées, s'il y en a. */
function Verdict({ attestation }: { readonly attestation: AttestationIsolement }) {
  const { t } = useTranslation();
  const nonIsolees = attestation.tables.filter((table) => !estIsolee(table));
  return (
    <>
      <p role="status" className={attestation.estConforme ? "statut-integre" : "statut-altere"}>
        {attestation.estConforme ? t("audit.isolement.conforme", { tables: attestation.tables.length })
          : t("audit.isolement.nonConforme")}
      </p>
      {!attestation.roleSansContournement && <p>{t("audit.isolement.contournement")}</p>}
      {nonIsolees.length > 0 && (
        <ul aria-label={t("audit.isolement.nonIsolees")}>{nonIsolees.map((table) => <li key={table.table}><code>{table.table}</code></li>)}</ul>
      )}
    </>
  );
}

/** Attestation d'isolement du tenant (MT-09 c, règle 2), calculée à la demande sur la base elle-même. */
export function IsolementTenant() {
  const { t } = useTranslation();
  const [demandee, setDemandee] = useState(false);
  const isolement = useIsolement(demandee);
  return (
    <section aria-labelledby="titre-isolement">
      <h2 id="titre-isolement">{t("audit.isolement.titre")}</h2>
      <p>{t("audit.isolement.explication")}</p>
      <button type="button" onClick={() => { setDemandee(true); }} disabled={isolement.isFetching}>{t("audit.isolement.verifier")}</button>
      {isolement.isError && <AlerteErreur erreur={isolement.error} />}
      {isolement.data !== undefined && <Verdict attestation={isolement.data} />}
    </section>
  );
}
