import { connect } from "node:net";

/** Écouteur MLLP visé : celui de la pile conteneurisée (`VINAFOOD_E2E_MLLP`, docker-compose.yml), à défaut le port publié sur le poste. */
export const ADRESSE_MLLP = process.env["VINAFOOD_E2E_MLLP"] ?? "localhost:25763";

const DEBUT = 0x0b;
const FIN = 0x1c;
const RETOUR = 0x0d;

/**
 * Envoie un message HL7 en trame MLLP comme le moteur d'interface (ST-15) et rend le texte de l'accusé ; rejette si la connexion se
 * ferme sans accusé ou dépasse le délai.
 */
export function envoyerMllp(message: string, delaiMs = 15_000): Promise<string> {
  const [hote = "localhost", port = "25763"] = ADRESSE_MLLP.split(":");
  return new Promise((resoudre, rejeter) => {
    const socket = connect({ host: hote, port: Number(port) });
    const recus: Buffer[] = [];
    socket.setTimeout(delaiMs, () => { socket.destroy(new Error("Aucun accusé MLLP dans le délai")); });
    socket.on("connect", () => { socket.write(Buffer.concat([Buffer.from([DEBUT]), Buffer.from(message, "latin1"), Buffer.from([FIN, RETOUR])])); });
    socket.on("data", (morceau: Buffer) => {
      recus.push(morceau);
      const tout = Buffer.concat(recus);
      const fin = tout.indexOf(FIN);
      if (fin > 0 && tout[fin + 1] === RETOUR) {
        socket.end();
        resoudre(tout.subarray(tout.indexOf(DEBUT) + 1, fin).toString("latin1"));
      }
    });
    socket.on("error", rejeter);
    socket.on("close", () => { rejeter(new Error("Connexion MLLP fermée sans accusé")); });
  });
}
