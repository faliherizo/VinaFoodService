import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Link, useParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useContrat, useReferences } from "../../application/cas-utilisation/useTarification";
import { AUCUNE_REFERENCE, type ContratDetail, type References } from "../../domaine/modele/Tarification";
import { capacites } from "../../domaine/regle/perimetre";
import { formaterMontant, formaterPourcentage, nomFournisseur, nomSite } from "../../domaine/regle/formatage";
import { ModaleNouveauPrixConvenu } from "../modale/ModaleNouveauPrixConvenu";

interface Proprietes {
  /** `tarification.ecrire` : ajout d'un prix convenu proposé. */
  readonly peutEcrire: boolean;
}

/** Prix convenus du contrat : article, désignation, format, prix et tolérance. */
function TableauPrixConvenus({ contrat }: { readonly contrat: ContratDetail }) {
  const { t, i18n } = useTranslation();
  const colonnes = {
    code: t("tarification.prixConvenu.colonne.code"), designation: t("tarification.prixConvenu.colonne.designation"),
    format: t("tarification.prixConvenu.colonne.format"), prix: t("tarification.prixConvenu.colonne.prix"),
    tolerance: t("tarification.prixConvenu.colonne.tolerance"),
  };
  if (contrat.prixConvenus.length === 0) return <p>{t("tarification.prixConvenu.aucun")}</p>;
  return (
    <table className="tableau-empile">
      <thead>
        <tr>
          {Object.values(colonnes).map((libelle) => <th key={libelle} scope="col">{libelle}</th>)}
        </tr>
      </thead>
      <tbody>
        {contrat.prixConvenus.map((prix) => (
          <tr key={prix.articleId}>
            <td data-libelle={colonnes.code}>{prix.codeProduit}</td>
            <td data-libelle={colonnes.designation}>{prix.designation}</td>
            <td data-libelle={colonnes.format}>{prix.format}</td>
            <td data-libelle={colonnes.prix}>{t("tarification.montant", { montant: formaterMontant(prix.prix, i18n.language) })}</td>
            <td data-libelle={colonnes.tolerance}>{formaterPourcentage(prix.tolerance, i18n.language)}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

function FicheContrat({ contrat, references, peutEcrire }: { readonly contrat: ContratDetail; readonly references: References;
  readonly peutEcrire: boolean }) {
  const { t } = useTranslation();
  const [ajout, setAjout] = useState(false);
  return (
    <>
      <h1>{t("tarification.contrat.titre", { numero: contrat.numero })}</h1>
      <dl className="fiche-generale">
        <dt>{t("tarification.contrat.fournisseur")}</dt>
        <dd>{nomFournisseur(references, contrat.fournisseurId)}</dd>
        <dt>{t("tarification.contrats.colonne.periode")}</dt>
        <dd>{t("tarification.listes.periode", { debut: contrat.debut, fin: contrat.fin })}</dd>
        <dt>{t("tarification.contrats.colonne.etat")}</dt>
        <dd>{t(`tarification.etatContrat.${contrat.etat}`)}</dd>
      </dl>
      <section aria-labelledby="titre-sites">
        <h2 id="titre-sites">{t("tarification.contrat.sites")}</h2>
        <ul>{contrat.siteIds.map((site) => <li key={site}>{nomSite(references, site)}</li>)}</ul>
      </section>
      <section aria-labelledby="titre-prix-convenus">
        <h2 id="titre-prix-convenus">{t("tarification.prixConvenu.liste")}</h2>
        {peutEcrire && (
          <div className="actions">
            <button type="button" onClick={() => setAjout(true)}>{t("tarification.prixConvenu.nouveau")}</button>
          </div>
        )}
        <TableauPrixConvenus contrat={contrat} />
      </section>
      {ajout && <ModaleNouveauPrixConvenu contrat={contrat} onFermer={() => setAjout(false)} />}
    </>
  );
}

/** Fiche d'un contrat d'approvisionnement (VF-03, CA-9 à CA-11 ; EF-43) : sites desservis et prix convenus. */
export function PageContrat({ peutEcrire }: Proprietes) {
  const { t } = useTranslation();
  const id = String(useParams()["id"]);
  const contrat = useContrat(id);
  const references = useReferences().data ?? AUCUNE_REFERENCE;
  return (
    <main>
      <p><Link to="/approvisionnement/prix">{t("tarification.retour")}</Link></p>
      {contrat.isPending && <p role="status">{t("commun.chargement")}</p>}
      {contrat.isError && <AlerteErreur erreur={contrat.error} />}
      {contrat.isSuccess && <FicheContrat contrat={contrat.data} references={references}
        peutEcrire={capacites(references.perimetre, { peutCharger: false, peutEcrire }).peutEcrire} />}
    </main>
  );
}
