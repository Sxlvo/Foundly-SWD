# Lab 8 · Sicurezza e qualità di Foundly

Abbiamo aggiunto tre controlli alla [CI di Foundly](.github/workflows/ci.yml). Ci servivano risposte a domande diverse. Abbiamo pubblicato una credenziale per errore? Le librerie che usiamo hanno problemi noti? Le nostre modifiche introducono difetti o codice duplicato?

Per il confronto iniziale abbiamo usato il [commit 5c4c791](https://github.com/Sxlvo/Foundly-SWD/commit/5c4c7914e526584a40ef415c98eb4b4deee8bd0c) e le dashboard consultate durante la verifica. In GitHub Actions abbiamo configurato `GITGUARDIAN_API_KEY`, `SNYK_TOKEN` e `SONAR_TOKEN` come segreti. Le scansioni esterne girano sui push e sulle pull request interne, esclusi gli aggiornamenti di Dependabot e le richieste da fork.

## GitGuardian · Credenziali nel codice

GitGuardian monitora il repository e in CI controlla le modifiche con ggshield. Una [prima scansione](https://github.com/Sxlvo/Foundly-SWD/actions/runs/50341089720/job/155296504182) si è fermata su due password di esempio usate per provare il formato accettato dalla registrazione. La [scansione di 5c4c791](https://github.com/Sxlvo/Foundly-SWD/actions/runs/50343287068/job/155304228655) è passata con due occorrenze ignorate. In quel commit avevamo escluso tutta la cartella dei test. Per evitare che una credenziale vera passi inosservata abbiamo poi limitato le [eccezioni](.gitguardian.yaml) alle impronte dei due esempi.

Filtrando la dashboard per Foundly abbiamo trovato **7 segnalazioni High** nella cronologia. Ne abbiamo classificate 4 come *Test credential* perché erano password di esempio usate nei test di registrazione. Le altre 3 erano falsi positivi. Due riguardavano le regole sul formato delle password nella servlet e nella pagina di registrazione.

Il terzo caso riguardava lo script di Aiven. GitGuardian aveva interpretato come password del database il valore usato per proteggere l’archivio temporaneo del certificato pubblico. Lo script chiede la password MySQL separatamente. Nel [commit 8179779](https://github.com/Sxlvo/Foundly-SWD/commit/8179779) abbiamo anche sostituito il valore fisso dell’archivio con uno casuale a ogni avvio.

Dopo la verifica, per Foundly risultano **0 incidenti aperti**. Tutte e 7 le segnalazioni restano visibili come *Ignored* con la relativa motivazione. Le eccezioni nella CI restano limitate ai due esempi.

## Snyk · Dipendenze e immagine Docker

Il primo tentativo falliva perché il percorso di Java del runner non esisteva nel container di Snyk. Abbiamo separato la scansione dal job di CodeQL e usato l’immagine Maven con JDK 21. In CI Snyk ha verificato **10 dipendenze** del `pom.xml` senza trovare problemi High o Critical, le due gravità per cui fermiamo la build.

La [dashboard Snyk](https://app.snyk.io/org/sxlvo/projects) segue anche il Dockerfile e mostra tutte le gravità. Su Foundly risultano **0 Critical, 0 High, 21 Medium e 8 Low**. Per decidere quali aggiornamenti applicare partiamo dalle segnalazioni medie, distinguiamo quelle dell’immagine da quelle delle librerie e ripetiamo i test dopo ogni aggiornamento.

## SonarQube Cloud · Qualità del codice

Lo scanner Maven legge il report JaCoCo e invia l’analisi a [SonarQube Cloud](https://sonarcloud.io/dashboard?id=Sxlvo_Foundly-SWD). Abbiamo confrontato la prima analisi del Lab 8 con quella dopo le correzioni.

| Intero progetto | Prima | Dopo |
| --- | ---: | ---: |
| Bug | 32 | 0 |
| Problemi di manutenibilità (code smell) | 5 | 0 |
| Segnalazioni di vulnerabilità | 170 | 152 |
| Righe duplicate | 4,1% | 3,6% |
| Copertura Sonar | 94,2% | 94,2% |

Abbiamo collegato le etichette ai campi dei moduli e reso serializzabili i dati di utenti e Drop-Point salvati in sessione. Il Quality Gate era ancora rosso perché le due registrazioni ripetevano gli stessi controlli. Riunendo la verifica di password, email e telefono abbiamo portato la duplicazione sul **nuovo codice allo 0%**, sotto il limite del 3%. Il gate è diventato verde e ora la CI ne attende l’esito prima della pubblicazione.

Restano **152 segnalazioni Minor** sul codice complessivo. Riguardano la gestione delle eccezioni nelle servlet (99), il debug (47) e l’integrità delle risorse esterne (6). Diamo precedenza alle risposte di errore delle servlet per evitare di mostrare dettagli interni agli utenti. Lo scanner ha segnalato anche difficoltà nell’analisi di alcune JSP. Abbiamo verificato a parte che tutte le 16 pagine compilano con Tomcat 11.

## Cosa abbiamo imparato

Il risultato più utile è stato capire cosa misura ogni controllo. Snyk può passare con avvisi medi ancora aperti e Sonar può approvare una modifica mentre rimangono problemi precedenti. Per questo guardiamo sia il risultato del commit sia le segnalazioni dell’intero progetto.
