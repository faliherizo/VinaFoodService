import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { formaterDateCivile } from "../../../commun/domaine/regle/formatsLocaux";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import type { ActionReception } from "../../application/cas-utilisation/useReceptions";
import type { Reception } from "../../domaine/modele/Reception";
import { attendUnBon, bonRecu, ecartsGlobaux, estReliquatAttendu } from "../../domaine/regle/receptions";

interface Proprietes {
  readonly reception: Reception;
  readonly peutRecevoir: boolean;
  readonly erreur: Error | null;
  readonly enCours: boolean;
  readonly onAgir: (action: ActionReception) => void;
}

/** Numéro du bon et jour de la livraison, puis commencement (la première réception, ou la suivante d'un reliquat attendu). */
function FormulaireBon({ erreur, enCours, onAgir, estSuivante }: Omit<Proprietes, "reception" | "peutRecevoir">
  & { readonly estSuivante: boolean }) {
  const { t } = useTranslation();
  const commencer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = new FormData(evenement.currentTarget);
    onAgir({ nature: "commencement", bon: { numeroBonLivraison: valeurDuChamp(formulaire, "numeroBonLivraison"),
      livreeLe: valeurDuChamp(formulaire, "livreeLe") } });
  };
  return (
    <form onSubmit={commencer} noValidate className="formulaire-registre">
      <ChampFormulaire libelle={t("approvisionnement.reception.bon.numero")} nom="numeroBonLivraison" erreur={erreur}
        aide={t("approvisionnement.reception.bon.aideNumero")} />
      <ChampFormulaire libelle={t("approvisionnement.reception.bon.livreeLe")} nom="livreeLe" type="date" erreur={erreur}
        aide={t("approvisionnement.reception.bon.aideLivreeLe")} />
      <div className="actions">
        <button type="submit" className="principal" disabled={enCours}>
          {t(estSuivante ? "approvisionnement.reception.bon.commencerSuivante" : "approvisionnement.reception.bon.commencer")}</button>
      </div>
    </form>
  );
}

/** Livraisons précédentes de la commande (VF-91) : rang, bon, jour, attestation. */
function LivraisonsPrecedentes({ reception }: { readonly reception: Reception }) {
  const { t, i18n } = useTranslation();
  if (reception.livraisonsPrecedentes.length === 0) return null;
  return (
    <>
      <h3>{t("approvisionnement.reception.livraisons.titre")}</h3>
      <ul className="livraisons-precedentes">
        {reception.livraisonsPrecedentes.map((livraison) => (
          <li key={livraison.rang}>{t("approvisionnement.reception.livraisons.livraison", { rang: livraison.rang,
            numero: livraison.numeroBonLivraison, jour: formaterDateCivile(livraison.livreeLe, i18n.language) })}</li>))}
      </ul>
    </>
  );
}

/**
 * Étape 1 : numéro du bon et jour de la livraison, puis commencement ; ensuite le bon reçu et l'écart global au bon de commande. Un
 * reliquat attendu se reçoit avec un nouveau bon (VF-91) ; les livraisons précédentes sont rappelées.
 */
export function EtapeBon({ reception, peutRecevoir, erreur, enCours, onAgir }: Proprietes) {
  const { t, i18n } = useTranslation();
  if (reception.etat === "A_RECEVOIR" && !peutRecevoir) return <p>{t("approvisionnement.reception.bon.nonCommencee")}</p>;
  if (reception.etat === "A_RECEVOIR") return <FormulaireBon erreur={erreur} enCours={enCours} onAgir={onAgir} estSuivante={false} />;
  const ecarts = ecartsGlobaux(reception);
  const bon = bonRecu(reception);
  const suivante = peutRecevoir && attendUnBon(reception);
  return (
    <>
      <LivraisonsPrecedentes reception={reception} />
      {bon !== null && <p>{t("approvisionnement.reception.bon.recu", { numero: bon.numero,
        jour: formaterDateCivile(bon.livreeLe, i18n.language), auteur: bon.par })}</p>}
      <p>{t("approvisionnement.reception.bon.ecarts", ecarts)}</p>
      {estReliquatAttendu(reception) && <p>{t("approvisionnement.reception.bon.suivante", { rang: reception.rang + 1 })}</p>}
      {suivante && <FormulaireBon erreur={erreur} enCours={enCours} onAgir={onAgir} estSuivante />}
    </>
  );
}
