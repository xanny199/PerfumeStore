# PerfumeStore

PerfumeStore je desktopová aplikácia na správu parfumérie. Obsahuje katalóg produktov, online objednávky, predaj v kamennej predajni a evidenciu skladových zásob.

## Používateľské roly

- **Zákazník** vyhľadáva produkty, spravuje košík a doručovacie adresy, vytvára objednávky a sleduje ich stav.
- **Pokladník** eviduje predaj v predajni a spracúva online objednávky.
- **Manažér** spravuje produkty, ceny, skladové dodávky a účty pokladníkov. Má k dispozícii históriu cien a štatistiky predaja.

## Spustenie

Aplikácia beží na JavaFX, PostgreSQL, JdbcTemplate, HikariCP a Spring transakciách. Na spustenie potrebujete **JDK 21, Maven a Docker s Docker Compose**.

1. Spustite databázu z koreňového priečinka projektu.

   ```bash
   docker compose up -d
   ```

2. Keď je databáza pripravená, vytvorte prvého manažéra pomocou CreateFirstManager a zadajte jeho údaje v termináli.

3. Spustite aplikáciu a prihláste sa vytvoreným účtom.

   ```bash
   mvn javafx:run
   ```

Pri pridávaní produktu aplikácia očakáva obrázok PNG v `src/main/resources/sk/upjs/perfumestore/images/`. Vo formulári zadajte názov súboru bez prípony.

## Testy

So spusteným Dockerom spustite `mvn test`. Testy DAO používajú samostatný PostgreSQL kontajner cez Testcontainers.

**Autori** · Andrii Vitiuk a Dmytro Balanenko