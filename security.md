# Lab 7 · Sicurezza di Foundly

Abbiamo aggiunto tre controlli. CodeQL cerca problemi nel codice Java. Secret Scanning cerca credenziali pubblicate nel repository. Dependabot avvisa quando una dipendenza è coinvolta in una vulnerabilità nota e propone aggiornamenti.

## CodeQL

Il workflow [CodeQL](.github/workflows/codeql-analysis.yml) compila Foundly con Java 21 e analizza il codice sui push, sulle pull request e una volta alla settimana. Abbiamo scelto `security-and-quality` per trovare sia problemi di sicurezza sia difetti come risorse lasciate aperte. Gli avvisi vengono pubblicati nella scheda **Security → Code scanning**.

Nella [CI](.github/workflows/ci.yml) l’analisi parte dopo la build, i test, JaCoCo e PITest. Dopo aver caricato il report, la CI fallisce se l’analisi contiene risultati di gravità **High o Critical**. Il workflow Docker pubblica solo dopo una CI riuscita su `main`.

## Secret Scanning e Push Protection

Secret Scanning cerca segreti riconoscibili nei file e nella cronologia. Push Protection può fermare un push che contiene un segreto supportato. Le impostazioni del repository e gli alert si controllano da GitHub. I log della CI documentano gli altri controlli.

Foundly legge le credenziali del database e della posta dall’ambiente. Docker Compose usa file locali esclusi da Git e i token della CI sono nei segreti di GitHub Actions. Se una credenziale viene pubblicata, la revochiamo sul servizio che l’ha emessa, la sostituiamo e aggiorniamo il segreto usato dal progetto.

## Dependabot

Abbiamo configurato [Dependabot](.github/dependabot.yml) per proporre aggiornamenti Maven ogni giorno e delle GitHub Actions ogni settimana. Le PR sono assegnate a `Sxlvo`. Le rivediamo singolarmente e controlliamo la CI prima di unirle.

Il token della prima CI non aveva accesso all’elenco degli alert e GitHub ha risposto **HTTP 403**. Le segnalazioni sulle dipendenze già presenti vanno quindi controllate in **Security → Dependabot**. Per le nuove dipendenze la CI usa **Dependency Review** sulle pull request e fallisce se viene introdotta una vulnerabilità nota di gravità **High o Critical**.

## Correzioni principali

Abbiamo aggiornato Connector/J, Jakarta Mail e JSON e rimosso la dipendenza Tomcat JDBC inutilizzata. Nel codice abbiamo limitato i tipi di immagine ammessi, attivato il controllo dell’identità del server SMTP, aggiunto timeout alle richieste di geocoding e limitato i tentativi sul codice di recupero password.

Nel controllo successivo abbiamo corretto anche la gestione dei reclami. Prima di accettare, rifiutare o confermare uno scambio, Foundly verifica che il reclamo appartenga alla segnalazione e che l’utente abbia il ruolo previsto. Per il ritiro al Drop-Point, il codice deve appartenere a quel punto di consegna e allo stesso reclamo. I test verificano che le richieste non autorizzate siano respinte senza aggiornare i dati.

## Risultati

| Controllo | Evidenza |
| --- | --- |
| Test e copertura dopo la correzione | 201 test passati in locale e soglie JaCoCo rispettate |
| Mutation testing dopo la correzione | 85% in locale, con 1.126 mutanti rilevati su 1.321 |
| CodeQL | Analisi caricata. Il numero di alert per gravità si verifica nella scheda Security |
| Dependabot | PR di aggiornamento presenti. Gli alert aperti si verificano nella scheda Security |
| Secret Scanning e Push Protection | Impostazioni e alert da confermare nella scheda Security |

Diamo priorità agli avvisi High e Critical. Per gli altri valutiamo quali flussi possono essere coinvolti. Registriamo il tempo di risoluzione quando abbiamo la data di apertura e quella di chiusura dell’avviso. [Prima run del Lab 7](https://github.com/Sxlvo/Foundly-SWD/actions/runs/47317844900) · [Analisi CodeQL](https://github.com/Sxlvo/Foundly-SWD/actions/runs/47317844960)
