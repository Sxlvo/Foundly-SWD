# Lab 6 · Microbenchmark di Foundly

Abbiamo misurato due costi che si ripetono in Foundly. BCrypt richiede tempo di calcolo durante la registrazione e il login. Le foto delle segnalazioni, invece, possono richiedere molta memoria. Abbiamo usato JMH **1.37** su un Mac Apple Silicon con **Java 21.0.2**.

## Foto delle segnalazioni · Prima e dopo

Il DAO leggeva ogni foto due volte. La prima lettura serviva a capire se la foto esisteva e la seconda a salvarla nella segnalazione. Con le immagini grandi, ogni lettura può produrre una nuova copia. Abbiamo misurato questa versione, poi riusato l’array della prima lettura e rifatto la stessa prova.

| Foto | Memoria allocata per operazione, prima → dopo | Tempo medio prima → dopo |
| --- | ---: | ---: |
| 1 MiB | circa 2 → 1 MiB | 0,037 → 0,019 ms (−49%) |
| 8 MiB | circa 16 → 8 MiB | 0,274 → 0,166 ms (−39%) |

Per entrambe le versioni abbiamo usato un thread, 3 JVM, heap di 256 MiB e, in ogni JVM, 3 iterazioni di warm-up e 5 di misura da 1 secondo. Il risparmio è di **circa una copia per foto**. L’array usato dalla segnalazione resta in memoria. La misura riguarda la conversione di una riga già caricata, quindi il tempo per la query e per il trasferimento dei dati resta fuori dal confronto.

## BCrypt · Registrazione e login

Con BCrypt abbiamo misurato tre operazioni. Nei due casi di login prepariamo l’hash prima della misura, perché Foundly lo ha già salvato quando l’utente accede. Abbiamo usato un thread, 3 JVM e, in ciascuna JVM, 3 iterazioni di warm-up e 5 di misura da 2 secondi.

| Operazione | Tempo medio ± margine JMH |
| --- | ---: |
| Generare l’hash | 549,3 ± 10,3 ms/op |
| Verificare la password corretta | 548,4 ± 20,3 ms/op |
| Verificare la password errata | 550,2 ± 27,1 ms/op |

Anche con una password errata BCrypt deve eseguire il calcolo, quindi i tempi delle due verifiche sono simili. Un fattore di costo più basso renderebbe il login più veloce e faciliterebbe anche i tentativi di indovinare una password. Per questo lo abbiamo lasciato a **12**.

## Due test convertiti con JU2JMH

La conversione predefinita aveva copiato i sorgenti senza creare i benchmark. Abbiamo usato la modalità che avvia i test tramite JUnit e aggiunto un controllo per interrompere la misura se il test manca o fallisce.

Con 1 JVM, 2 iterazioni di warm-up e 3 di misura da 2 secondi, l’intero test con un hash e due verifiche ha impiegato circa **1,79 s**. Il test sugli hash nulli o malformati ha impiegato circa **0,60 ms**, perché Foundly li rifiuta prima di eseguire BCrypt. I tempi includono JUnit e le asserzioni e sono indicativi.

## AMBER · Warm-up adattivo

Abbiamo ripetuto il benchmark dell’hash con 1 JVM e il modello OSCNN, eseguito da JPT in Docker. Il modello ha fermato il warm-up alla **100ª iterazione**. AMBER ha usato quella finestra per stimare **563,6 ± 29,4 ms/op**. Il warm-up fisso aveva dato **549,3 ± 10,3 ms/op**. Le stime sono vicine e gli intervalli si sovrappongono. Per capire quale strategia sia più precisa o richieda meno tempo servirebbero più prove nelle stesse condizioni.
