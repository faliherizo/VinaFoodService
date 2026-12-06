import { useTranslation } from "react-i18next";
import { formaterDateCivile, formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { MotifRetour, Reception, RetourRembourse } from "../../domaine/modele/Reception";
import { useFormatMontant } from "./useFormatMontant";

/** Retours : ceux de la demande figée à l'attestation, sinon ceux des constats en cours (prix de la substitution s'il est donné). */
function retoursDe(reception: Reception): readonly RetourRembourse[] {
  if (reception.remboursement !== null) return reception.remboursement.retours;
  return reception.articles.flatMap((article) => {
    const constat = article.constat;
    if (constat === null || constat.quantiteRetournee <= 0) return [];
    const quantite = constat.quantiteRetournee;
    const prix = constat.substitution?.prix ?? article.prix;
    return [{ denreeId: article.denreeId, denree: article.denree, motifRetourId: constat.motifRetourId ?? "", quantite, prix,
      montant: Math.round(quantite * prix * 100) / 100 }];
  });
}

/** Étape 3 : récapitulatif des retours et du remboursement demandé (EF-40) ; rien n'est remplacé. */
export function EtapeRetours({ reception, motifs }: { readonly reception: Reception; readonly motifs: readonly MotifRetour[] }) {
  const { t, i18n } = useTranslation();
  const montant = useFormatMontant();
  const retours = retoursDe(reception);
  const motif = (id: string) => {
    const trouve = motifs.find((candidat) => candidat.id === id);
    return trouve === undefined ? t("approvisionnement.inconnu") : libelleTraduit(trouve.libelles, i18n.language, trouve.code);
  };
  const remboursement = reception.remboursement;
  return (
    <>
      {retours.length === 0 ? <p>{t("approvisionnement.reception.retours.aucun")}</p> : (
        <table className="tableau-empile tableau-commandes">
          <caption>{t("approvisionnement.reception.retours.legende")}</caption>
          <thead>
            <tr>
              <th scope="col">{t("approvisionnement.reception.retours.denree")}</th>
              <th scope="col">{t("approvisionnement.reception.retours.motif")}</th>
              <th scope="col" className="nombre">{t("approvisionnement.reception.retours.quantite")}</th>
              <th scope="col" className="nombre">{t("approvisionnement.reception.retours.montant")}</th>
            </tr>
          </thead>
          <tbody>{retours.map((retour) => (
            <tr key={retour.denreeId}>
              <th scope="row">{retour.denree}</th>
              <td data-libelle={t("approvisionnement.reception.retours.motif")}>{motif(retour.motifRetourId)}</td>
              <td className="nombre" data-libelle={t("approvisionnement.reception.retours.quantite")}>
                {formaterNombre(retour.quantite, i18n.language)}</td>
              <td className="nombre" data-libelle={t("approvisionnement.reception.retours.montant")}>{montant(retour.montant)}</td>
            </tr>))}
          </tbody>
        </table>)}
      <p className="formule-besoin">{t("approvisionnement.reception.retours.total", {
        montant: montant(remboursement?.montant ?? reception.montantRetours) })}</p>
      <p>{t("approvisionnement.reception.retours.remplacement")}</p>
      {remboursement !== null && <p>{t("approvisionnement.reception.retours.demande", { numero: remboursement.numero,
        jour: formaterDateCivile(remboursement.emiseLe.slice(0, 10), i18n.language) })}</p>}
    </>
  );
}
