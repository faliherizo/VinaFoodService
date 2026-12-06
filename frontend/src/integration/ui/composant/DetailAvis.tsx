import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useDetailAvis } from "../../application/cas-utilisation/useEchanges";
import type { EcartAvis } from "../../domaine/modele/Echanges";

const COLONNES: readonly string[] = ["constat", "commande", "annonce", "difference"];

interface Proprietes {
  readonly id: string;
  readonly onFermer: () => void;
}

function Rangee({ ecart }: { readonly ecart: EcartAvis }) {
  const { t } = useTranslation();
  const libelle = (cle: string) => t(`integration.echanges.avis.colonne.${cle}`);
  return (
    <tr>
      <td data-libelle={libelle("constat")}>{t(`integration.echanges.ecart.${ecart.type}`)}</td>
      <td data-libelle={libelle("commande")}>{ecart.commandee === null ? "—"
        : `${ecart.commandee.code} — ${ecart.commandee.denree} (${String(ecart.commandee.quantite)})`}</td>
      <td data-libelle={libelle("annonce")}>{ecart.annoncee === null ? "—" : `${ecart.annoncee.code} (${String(ecart.annoncee.quantite)})`}</td>
      <td data-libelle={libelle("difference")}>{ecart.difference === null ? "—" : String(ecart.difference)}</td>
    </tr>
  );
}

/** Avis comparé à sa commande (EF-41) : chaque constat expliqué par la ligne commandée et la ligne annoncée. */
export function DetailAvis({ id, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const detail = useDetailAvis(id);
  return (
    <section aria-labelledby="titre-detail-avis">
      {detail.isError && <AlerteErreur erreur={detail.error} />}
      {detail.isSuccess && (
        <>
          <h3 id="titre-detail-avis">{t("integration.echanges.avis.detailDe", { numero: detail.data.avis.numero })}</h3>
          <p>{t(detail.data.conforme ? "integration.echanges.avis.conforme" : "integration.echanges.avis.ecarts",
            { commande: detail.data.avis.numeroCommande, livraison: detail.data.livraisonPrevue ?? "—" })}</p>
          <table className="tableau-empile">
            <thead><tr>{COLONNES.map((cle) => (
              <th key={cle} scope="col">{t(`integration.echanges.avis.colonne.${cle}`)}</th>))}</tr></thead>
            <tbody>{detail.data.ecarts.map((ecart, rang) => <Rangee key={rang} ecart={ecart} />)}</tbody>
          </table>
        </>
      )}
      <div className="actions"><button type="button" onClick={onFermer}>{t("integration.echanges.avis.fermer")}</button></div>
    </section>
  );
}
