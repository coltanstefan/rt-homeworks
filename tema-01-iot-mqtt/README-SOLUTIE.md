# Tema 01 — IoT MQTT — Coltan Stefan

## Rulare

Este necesar JDK 17+ și Maven. Din `tema-01-iot-mqtt`, deschide trei terminale separate.

1. Business service:
   ```powershell
   cd start/business-service
   mvn -q compile exec:java
   ```
2. Primul simulator:
   ```powershell
   cd start/device-simulator
   mvn -q compile exec:java '-Dexec.args=device-1'
   ```
3. Al doilea simulator (opțional, pentru demonstrarea dashboardului):
   ```powershell
   cd start/device-simulator
   mvn -q compile exec:java '-Dexec.args=device-2'
   ```

Broker: `tcp://control.aut.utcluj.ro:11188`; prefix: `ssatr/coltan-stefan/devices/`.

## Decizii de implementare

- Periodic: eliberările se calculează pe grila monotonă `System.nanoTime()`, adunând perioada la eliberarea planificată, nu la sfârșitul jobului. Perioada este citită la fiecare job; o așteptare deja începută se termină pe grila veche. Se afișează întârzierea față de grilă. Dacă un job durează prea mult, eliberările restante sunt procesate fără așteptare suplimentară.
- Sporadic: `AlarmEvent` este un record care păstrează temperatura, pragul folosit la comparație și timpul monoton al introducerii în coadă. Astfel, schimbarea pragului nu modifică semnificația evenimentelor deja generate. Se verifică atât intervalul dintre sosirile acceptate, cât și cel dintre eliberările efective. Evenimentele prea apropiate sunt respinse, nu amânate.
- Aperiodic: `BlockingQueue.take()` blochează firul până la apariția unei comenzi; comenzile sunt procesate FIFO. Confirmarea este trimisă și pentru comenzile greșite. Perioada trebuie să fie pozitivă și reprezentabilă în nanosecunde, iar pragul trebuie să fie finit. Parametrii suplimentari sunt respinși.
- Business service: fiecare mesaj este salvat brut în CSV, apoi interpretat. Erorile de format nu termină firul de procesare. Dashboard-ul este sincronizat; timestamp-urile previn înlocuirea temperaturii sau a statusului cu date mai vechi. Numărul de alarme reprezintă mesajele valide recepționate (QoS 1 poate livra duplicate).
- Clasele de infrastructură provin din proiectul de pornire (copiile din arhiva de referință); cele șase TODO-uri au implementări proprii. `DeviceSimulator` a fost adaptat pentru coada tipizată `AlarmEvent`. Pluginul compilatorului Maven a fost fixat explicit pentru Java 17.

## Demonstrație în consola Business Service

```text
show
device-1 STATUS
device-1 SET_INTERVAL 1000
device-1 SET_THRESHOLD 0
```

Așteaptă cel puțin 12 secunde. Cu pragul 0, temperatura obișnuită va declanșa evenimente, iar în simulator se vor vedea atât alarmele acceptate, cât și cele respinse. Apoi:

```text
show
device-1 SET_INTERVAL 0
device-1 SET_THRESHOLD NaN
device-1 RESET extra
device-1 STATUS
device-1 SET_THRESHOLD 28
device-1 SET_INTERVAL 2000
device-1 RESET
show
```

Verifică `start/business-service/data/telemetry.csv`, `alarm.csv` și `status.csv`. Încheie simulatoarele cu Ctrl+C și serviciul cu `exit`.

## Validare

Codul a fost compilat local cu `javac --release 17`, folosind clase substitut pentru API-ul Paho. Un test local cu mesagerie în memorie a confirmat telemetria, prima alarmă, respingerea unei alarme prea apropiate, comenzile valide/invalide, continuarea procesării după o comandă greșită și salvarea CSV a mesajelor valide și invalide. Nu este un test al brokerului real, al bibliotecii Paho sau al buildului Maven; acestea trebuie verificate pe calculatorul studentului. Diagrama de timp este conceptuală, nu un log experimental.

## Predare

Copiază conținutul folderului `tema-01-iot-mqtt` în folderul cu același nume din fork-ul repository-ului facultății, păstrând README.md original și exemplele facultății. După testare, din rădăcina fork-ului:

```powershell
git status
git add tema-01-iot-mqtt
git commit -m "Rezolvare tema 01 IoT MQTT"
git push
git rev-parse HEAD
```

Adaugă identificatorul commit-ului final ca un comentariu la assignment-ul din Teams și apasă Turn in. Nu include fișiere compilate sau CSV generate în commit.
