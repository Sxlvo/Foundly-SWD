# Lab 2a · Containerizzazione di Foundly

Abbiamo diviso l’ambiente in due container. Il primo esegue Foundly su Tomcat e il secondo esegue MySQL. Il Dockerfile compila il WAR con Java 21 e lo copia nell’immagine finale. Docker Compose aspetta che MySQL sia pronto prima di avviare Foundly.

Entrambi i servizi hanno un controllo di salute e si riavviano se il processo termina con un errore. MySQL resta sulla rete Docker e salva i dati nel volume `db_data`. Le password vengono lette da file locali esclusi da Git e dal contesto usato per costruire l’immagine.

## Prove su Foundly

- **Guasto di MySQL.** Abbiamo fermato il database. Il sito era raggiungibile, ma la registrazione restituiva HTTP 503. Dopo il riavvio di MySQL, la registrazione è riuscita con Tomcat ancora acceso.
- **Persistenza.** Abbiamo ricreato i container e fatto login con un utente già registrato. Il volume aveva conservato i dati.

## Scelte di configurazione

Con la [build a più stadi](Dockerfile) teniamo gli strumenti di compilazione fuori dall’immagine finale. Il [file Compose](docker-compose.yml) espone solo Tomcat su `127.0.0.1:18083`. MySQL è raggiungibile sulla rete interna. Per evitare che il sito parta mentre lo schema è ancora in preparazione, il controllo di salute esegue una query sulla tabella degli utenti. Le [istruzioni di avvio](README.md#avvio-locale-con-docker) spiegano come creare i file delle password.

## SorrentoMarina · Guasto e persistenza

Abbiamo provato il [Dockerfile](https://github.com/dardin88/SorrentoMarina/blob/82bc1a5f797455d8bbafe091c8590a2779bce5f3/Dockerfile) e il [Compose](https://github.com/dardin88/SorrentoMarina/blob/82bc1a5f797455d8bbafe091c8590a2779bce5f3/docker-compose.yml) del commit `82bc1a5`. Il Dockerfile copia il WAR già compilato come `ROOT.war`. Compose avvia un solo servizio, senza controllo di salute o politica di riavvio esplicita. SQLite usa un file del computer montato nel container. Per isolare la prova abbiamo usato la porta locale 19876 e una copia del database creato da `schema.sql`.

Abbiamo cambiato il nome del primo lido in `LidoProva8y40` e verificato che comparisse su `/SorrentoMarina/` sia nel container singolo sia con Compose. In questa configurazione manca un servizio `db` da fermare. Abbiamo quindi provato due situazioni distinte.

| Prova | Risultato osservato |
| --- | --- |
| Con Tomcat acceso abbiamo rinominato temporaneamente la tabella `LIDO` | La pagina mostrava “Pagina Non Trovata”. Nei log compariva `no such table: LIDO`. Ripristinato il nome, il lido è ricomparso senza riavviare Tomcat. |
| Abbiamo ricreato il container prima con un file SQLite vuoto e poi con quello originale | Con il file vuoto mancava la tabella. Rimontando il file originale abbiamo ritrovato il nome modificato. La persistenza dipende dal file sul computer. |

La pagina restituiva **HTTP 202 anche durante il guasto**. Un controllo basato solo sul codice HTTP avrebbe dato per funzionante una pagina che non riusciva a mostrare i dati. Per questo abbiamo confrontato anche il contenuto e i log.

## Come il riferimento pubblica su Docker Hub

Nel [workflow Docker del docente](https://github.com/dardin88/SorrentoMarina/blob/82bc1a5f797455d8bbafe091c8590a2779bce5f3/.github/workflows/docker-build.yml) abbiamo verificato cinque aspetti.

- **Avvio.** `workflow_run` attende la fine della CI su `main`. Il job controlla che l’esito sia `success`.
- **Accesso.** `docker/login-action` riceve `DOCKER_USERNAME` e `DOCKER_PASSWORD` dai segreti GitHub.
- **Piattaforme.** Buildx prepara immagini per `linux/amd64` e `linux/arm64`, utilizzabili anche su Apple Silicon.
- **Cache.** La cache Maven dipende dal sistema operativo e dal contenuto del POM. Buildx recupera e salva i livelli con la cache di GitHub Actions.
- **Tag.** `metadata-action` combina il nome dell’account con il nome dell’immagine e assegna i tag fissi `latest` e `jakarta-ee10`. Questi tag possono riferirsi a versioni diverse nel tempo.

## Pubblicazione di Foundly

Dopo una CI riuscita su `main`, GitHub Actions pubblica su Docker Hub l’immagine del commit appena verificato, per `amd64` e `arm64`. Il tag è lo SHA del commit. Le credenziali sono nei segreti di GitHub Actions. [Prima pubblicazione](https://github.com/Sxlvo/Foundly-SWD/actions/runs/45867699633) · [Immagini su Docker Hub](https://hub.docker.com/r/sxlvo/foundly-swd/tags)

Durante il Lab 8, Maven Central ha limitato i download con HTTP 429 e [la pubblicazione si è interrotta](https://github.com/Sxlvo/Foundly-SWD/actions/runs/50344440557). La CI aveva già compilato il WAR. Ora il workflow Docker scarica quel file dalla stessa esecuzione e lo usa per entrambe le architetture. In locale Docker Compose continua a compilare i sorgenti, così possiamo provare anche modifiche che non abbiamo ancora pubblicato.
