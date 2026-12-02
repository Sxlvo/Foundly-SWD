# Lab 4 · Mutation Testing con PITest

## Configurazione e problemi risolti

In `pom.xml` abbiamo configurato `pitest-maven` **`1.30.2`** con `pitest-junit5-plugin` **`1.2.3`** (compatibile con JUnit `6.1.3`), output `HTML` + `XML` in `target/pit-reports/` e soglie di qualità a **`80%` di mutation score** e **`80%` di line coverage**.

Tre problemi pratici affrontati durante la configurazione:
1. **Package reali vs `groupId`**: il `pom.xml` usa `<groupId>com.example</groupId>`, ma le classi Java stanno nei package `controller.*` e `model.*`, che abbiamo dovuto indicare esplicitamente in `<targetClasses>` e `<targetTests>`.
2. **Conflitto su `@{argLine}` di Surefire**: lanciando `pitest:mutationCoverage` da solo, `jacoco:prepare-agent` non gira e PITest falliva con `NoSuchFileException: {argLine}` leggendo la configurazione di Surefire. Risolto impostando `<parseSurefireConfig>false</parseSurefireConfig>` e `<jvmArgs><value>-XX:+EnableDynamicAgentLoading</value></jvmArgs>`.
3. **Thread asincroni in `EmailService`**: `EmailService` avviava un `new Thread(...)` reale verso `smtp.gmail.com`, sfuggendo al `MockedStatic<Transport>` (che in Mockito è thread-local). Iniettando un runner sincrono nei test abbiamo eliminato i tentativi di connessione esterna durante le mutazioni.

## Analisi dei mutanti prima e dopo

Al primo avvio PITest ha fallito la soglia con **`48%` di mutation score** (`609/1256` uccisi, `400` sopravvissuti, `247` senza copertura):
- Il pattern principale era **`VoidMethodCallMutator`** (`283` sopravvissuti): i test della triennale controllavano solo `assertTrue(result)`, lasciando sopravvivere la rimozione dei setter sui bean in `UtenteService.registraUtente` e `DropPointService.registraDropPoint`, dei `PreparedStatement.set*` nei DAO e dei setter nelle `mapRow`.
- Un secondo pattern era **`ConditionalsBoundaryMutator`** (`51` sopravvissuti) sulle soglie punteggio/badge (`100` e `150`), sugli `id <= 0` e sulle lunghezze massime dei form.

Aggiungendo verifiche con `ArgumentCaptor` sui bean passati ai DAO, controlli completi sui campi mappati da `ResultSet` e test sui valori di confine, la riesecuzione ha superato i quality gate:
- **Mutation score**: **`85%`** (`1070 / 1258` mutanti uccisi, test strength **`86%`**);
- **Line coverage PITest**: **`99%`** (`2049 / 2074`);
- Miglioramenti principali: `DropPointService` (`25.9% → 94.8%`), `UtenteService` (`34.5% → 91.4%`), `DropPointDAO` (`19.8% → 89.7%`), `UtenteDAO` (`35.4% → 88.5%`), `EmailService` (`0% → 79.3%`), `RegistrazioneUtenteServlet` (`100%`).

## Mutanti residui e miglioramenti futuri

I `172` mutanti sopravvissuti rimasti sono in gran parte chiamate diagnostiche `e.printStackTrace()` / `System.out.println` nei blocchi `catch` dei DAO e di `GeocodingUtils` (che non alterano lo stato restituito), oltre ad alcuni bordi su lunghezze e attributi secondari in `CreaSegnalazioneServlet` e `RecuperoPasswordServlet`. In futuro sostituiremo `printStackTrace()` con un logger verificabile e aggiungeremo test sui bordi di lunghezza mancanti in `CreaSegnalazioneServlet`.
