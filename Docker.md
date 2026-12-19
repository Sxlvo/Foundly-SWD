# Lab 2a · Containerizzazione di Foundly

Abbiamo diviso l’ambiente in due container. Il primo esegue Foundly su Tomcat e il secondo esegue MySQL. Il Dockerfile compila il WAR con Java 21 e lo copia nell’immagine finale. Docker Compose aspetta che MySQL sia pronto prima di avviare Foundly.

Entrambi i servizi hanno un controllo di salute e si riavviano se il processo termina con un errore. MySQL resta sulla rete Docker e salva i dati nel volume `db_data`. Le password vengono lette da file locali esclusi da Git e dal contesto usato per costruire l’immagine.

## Prove su Foundly

- **Guasto di MySQL.** Abbiamo fermato il database. Il sito era raggiungibile, ma la registrazione restituiva HTTP 503. Dopo il riavvio di MySQL, la registrazione è riuscita con Tomcat ancora acceso.
- **Persistenza.** Abbiamo ricreato i container e fatto login con un utente già registrato. Il volume aveva conservato i dati.

## Confronto e pubblicazione

SorrentoMarina usa un WAR già compilato e monta un file SQLite dal computer. Foundly compila il WAR nel Dockerfile e usa MySQL in un container con un volume nominato. Il confronto riguarda la configurazione. Le prove di guasto e persistenza riportate sopra sono state svolte su Foundly. [Configurazione di pubblicazione di riferimento](https://github.com/dardin88/SorrentoMarina/blob/21b0e18f42da5ef2f9759a07f1d02f8a99970f3c/.github/workflows/docker-build.yml)

Dopo una CI riuscita su `main`, GitHub Actions pubblica su Docker Hub l’immagine del commit appena verificato, per `amd64` e `arm64`. Il tag è lo SHA del commit. Le credenziali sono nei segreti di GitHub Actions. [Prima pubblicazione](https://github.com/Sxlvo/Foundly-SWD/actions/runs/45867699633) · [Immagini su Docker Hub](https://hub.docker.com/r/sxlvo/foundly-swd/tags)

Durante il Lab 8, Maven Central ha limitato i download con HTTP 429 e [la pubblicazione si è interrotta](https://github.com/Sxlvo/Foundly-SWD/actions/runs/50344440557). La CI aveva già compilato il WAR. Ora il workflow Docker scarica quel file dalla stessa esecuzione e lo usa per entrambe le architetture. In locale Docker Compose continua a compilare i sorgenti, così possiamo provare anche modifiche che non abbiamo ancora pubblicato.
