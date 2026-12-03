# Lab 6 · Microbenchmark di Foundly

Abbiamo scelto due operazioni che possono pesare sulle richieste di Foundly. BCrypt richiede tempo di calcolo durante la registrazione e il login. La lettura delle foto delle segnalazioni può invece allocare molta memoria, soprattutto quando una pagina carica più immagini. Abbiamo eseguito le prove in locale, su un Mac Apple Silicon con Java 21.0.2.

## Foto delle segnalazioni · Baseline e miglioramento

Prima della modifica, il DAO leggeva l'immagine due volte. La prima lettura serviva a controllare se la foto esisteva e la seconda a salvarla nell'oggetto della segnalazione. Per le righe grandi, il driver MySQL può allocare un nuovo array a ogni lettura. Abbiamo salvato il risultato della prima lettura in una variabile e riusato lo stesso array.

Per il confronto abbiamo usato il metodo reale del DAO e la lettura del driver MySQL su una riga di prova già in memoria. Abbiamo ripetuto entrambe le versioni con le stesse foto da 1 e 8 MiB, un thread, tre JVM separate, heap fisso a 256 MiB e iterazioni da un secondo. In ogni JVM abbiamo fatto tre iterazioni di warm-up e cinque di misura.

| Dimensione foto | Memoria allocata per operazione, prima → dopo | Tempo medio prima → dopo |
| --- | ---: | ---: |
| 1 MiB | circa 2 → 1 MiB | 0,037 → 0,019 ms (−49%) |
| 8 MiB | circa 16 → 8 MiB | 0,274 → 0,166 ms (−39%) |

Il risparmio è circa una copia per foto. L'array che serve alla segnalazione resta comunque in memoria e la query continua a trasferire la stessa immagine. I tempi riguardano la conversione della riga, mentre per misurare il beneficio sull'intera pagina servirebbe includere anche query e rete.

## BCrypt · Costo della registrazione e del login

Abbiamo misurato l'hash e la verifica con password corrette ed errate, perché queste operazioni si ripetono a ogni registrazione o tentativo di accesso. Per misurare solo la verifica abbiamo preparato l'hash in anticipo, come accade al login quando l'hash è già salvato. Con JMH 1.37 abbiamo usato un thread, tre JVM per scenario e, in ciascuna JVM, tre iterazioni di warm-up e cinque di misura da due secondi.

| Operazione | Tempo medio ± margine JMH |
| --- | ---: |
| Generazione dell'hash | 549,3 ± 10,3 ms/op |
| Verifica della password corretta | 548,4 ± 20,3 ms/op |
| Verifica della password errata | 550,2 ± 27,1 ms/op |

Le due verifiche hanno tempi simili perché BCrypt esegue il calcolo anche quando la password è errata. Abbiamo mantenuto il fattore di costo a 12. Abbassarlo ridurrebbe il tempo di risposta, ma renderebbe più economici anche i tentativi di indovinare una password.

## JU2JMH · Misura dei test esistenti

La conversione predefinita aveva copiato i sorgenti senza creare i benchmark attesi. Abbiamo usato la modalità che avvia i test tramite JUnit e aggiunto un controllo per interrompere la misura se il test manca o fallisce. In una JVM, con due iterazioni di warm-up e tre di misura da due secondi, il test che genera un hash e fa due verifiche ha impiegato circa 1,79 s. Il caso con hash nullo o malformato ha impiegato circa 0,60 ms, perché Foundly lo rifiuta prima di eseguire BCrypt. Questi tempi includono JUnit e le asserzioni. Nel secondo caso il margine di errore supera il valore medio.

## AMBER · Warm-up adattivo

Abbiamo ripetuto la misura dell'hash con una JVM e il modello OSCNN, eseguito dal servizio JPT in Docker. Il modello ha fermato il warm-up alla centesima iterazione e AMBER ha usato quella finestra di 100 risultati per stimare **563,6 ± 29,4 ms/op**. La stima è vicina ai **549,3 ± 10,3 ms/op** del warm-up fisso e gli intervalli si sovrappongono. Abbiamo verificato l'arresto adattivo. Per confrontare precisione e durata delle due strategie servirebbero più prove nelle stesse condizioni.
