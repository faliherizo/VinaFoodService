import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Link, useParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useEvenement } from "../../application/cas-utilisation/useIncident";
import type { EvenementSecurite } from "../../domaine/modele/Incident";
import { RapportEvenement, RubriquesEvenement } from "../composant/RubriquesEvenement";
import { ModaleCloture } from "../modale/ModaleCloture";
import { ModaleRubriques } from "../modale/ModaleRubriques";

/** Contenu de la fiche : rubriques, actions tant qu'il est ouvert, rapport une fois clos. */
function Fiche({ evenement }: { readonly evenement: EvenementSecurite }) {
  const { t } = useTranslation();
  const [modale, setModale] = useState<"rubriques" | "cloture" | null>(null);
  const fermer = () => { setModale(null); };
  return (
    <>
      <h1>{t("incident.fiche.titre", { nature: t(`incident.natures.${evenement.nature}`) })}</h1>
      <p>{t("incident.fiche.origine", { acteur: evenement.acteurEnCause, statut: t(`incident.statuts.${evenement.statut}`) })}</p>
      {evenement.facteurs !== null && (
        <p>{t("incident.fiche.facteurs", { nombre: evenement.facteurs.nombre, fenetre: evenement.facteurs.fenetreMinutes,
          seuil: evenement.facteurs.seuil })}</p>
      )}
      <section aria-labelledby="titre-rubriques">
        <h2 id="titre-rubriques">{t("incident.rubriques.titre")}</h2>
        <RubriquesEvenement rubriques={evenement.rubriques} />
      </section>
      {evenement.statut === "OUVERT" && (
        <div className="actions">
          <button type="button" onClick={() => { setModale("rubriques"); }}>{t("incident.fiche.completer")}</button>
          <button type="button" className="principal" onClick={() => { setModale("cloture"); }}>{t("incident.fiche.clore")}</button>
        </div>
      )}
      {evenement.rapport !== null && (
        <section aria-labelledby="titre-rapport">
          <h2 id="titre-rapport">{t("incident.rapport.titre")}</h2>
          <RapportEvenement rapport={evenement.rapport} />
        </section>
      )}
      {modale === "rubriques" && <ModaleRubriques id={evenement.id} rubriques={evenement.rubriques} onFermer={fermer} />}
      {modale === "cloture" && <ModaleCloture id={evenement.id} onFermer={fermer} />}
    </>
  );
}

/** Fiche d'un événement de sécurité (ST-12 a, UI-51) : six rubriques, complément, clôture par le rapport post-événement. */
export function PageEvenementSecurite() {
  const { t } = useTranslation();
  const evenement = useEvenement(useParams()["id"] ?? "");
  return (
    <main>
      <p><Link to="/administration/securite">{t("incident.fiche.retour")}</Link></p>
      {evenement.isPending && <p role="status">{t("commun.chargement")}</p>}
      {evenement.isError && <AlerteErreur erreur={evenement.error} />}
      {evenement.data !== undefined && <Fiche evenement={evenement.data} />}
    </main>
  );
}
