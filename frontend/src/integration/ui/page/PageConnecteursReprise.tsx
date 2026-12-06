import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useLots, useTypesReprise } from "../../application/cas-utilisation/useReprise";
import type { LotReprise } from "../../domaine/modele/Reprise";
import { numeroLot } from "../../domaine/regle/reprise";
import { CarteNouveauLot } from "../composant/CarteNouveauLot";
import { Gabarits } from "../composant/Gabarits";
import { RapportLot } from "../composant/RapportLot";
import { TableauLots } from "../composant/TableauLots";
import { ModaleApplication } from "../modale/ModaleApplication";

interface Proprietes {
  /** `integration.reprendre` : dépôt, application et rejeu proposés ; sinon, consultation des lots et des rapports. */
  readonly peutReprendre: boolean;
}

interface ProprietesLots extends Proprietes {
  readonly onConsulter: (lot: LotReprise) => void;
}

/** Lots de reprise paginés, du plus récent au plus ancien ; le verdict d'une application est annoncé. */
function SectionLots({ peutReprendre, onConsulter }: ProprietesLots) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const [aAppliquer, setAAppliquer] = useState<LotReprise | null>(null);
  const [applique, setApplique] = useState<LotReprise | null>(null);
  const lots = useLots(page);
  return (
    <section aria-labelledby="titre-lots">
      <h2 id="titre-lots">{t("integration.reprise.lots.titre")}</h2>
      <div role="status" aria-live="polite">
        {applique !== null && <p>{t("integration.reprise.application.resultat", { numero: numeroLot(applique.numero),
          appliquees: applique.lignes.appliquees, inchangees: applique.lignes.inchangees, rejetees: applique.lignes.rejetees })}</p>}
        {lots.isSuccess && <p>{t("integration.reprise.lots.resultats", { count: lots.data.total })}</p>}
      </div>
      {lots.isPending && <p>{t("commun.chargement")}</p>}
      {lots.isError && <AlerteErreur erreur={lots.error} />}
      {lots.isSuccess && lots.data.elements.length > 0 && (
        <>
          <TableauLots lots={lots.data.elements} onConsulter={onConsulter} onAppliquer={peutReprendre ? setAAppliquer : undefined} />
          <Pagination page={lots.data.page} totalPages={lots.data.totalPages} onChanger={setPage} />
        </>
      )}
      {aAppliquer !== null && <ModaleApplication lot={aAppliquer} onApplique={setApplique} onFermer={() => setAAppliquer(null)} />}
    </section>
  );
}

/**
 * Connecteurs et reprise des données (VF-29, EF-59 ; maquette 23) : gabarits par type, dépôt d'un lot validé sans rien écrire,
 * lots et rapports ligne par ligne, application et rejeu. L'onglet « Connecteurs » viendra avec VF-27 et VF-28.
 */
export function PageConnecteursReprise({ peutReprendre }: Proprietes) {
  const { t } = useTranslation();
  const types = useTypesReprise();
  const [consulte, setConsulte] = useState<string | null>(null);
  const consulter = (lot: LotReprise) => setConsulte(lot.id);
  return (
    <main>
      <h1>{t("integration.reprise.titre")}</h1>
      <p>{t("integration.reprise.explication")}</p>
      {types.isError && <AlerteErreur erreur={types.error} />}
      {types.isSuccess && (
        <>
          {peutReprendre && <CarteNouveauLot types={types.data} onConsulter={consulter} />}
          <Gabarits types={types.data} />
        </>
      )}
      <SectionLots peutReprendre={peutReprendre} onConsulter={consulter} />
      {consulte !== null && <RapportLot key={consulte} id={consulte} onFermer={() => setConsulte(null)} />}
    </main>
  );
}
