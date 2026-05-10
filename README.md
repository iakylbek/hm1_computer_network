# Network Latency Lab — Java TCP Client/Server

## Структура проекта

```
network-lab/
├── pom.xml
├── run_server.sh          # запуск сервера
├── run_scenarios.sh       # запуск всех сценариев
├── results/               # CSV-файлы появятся здесь
└── src/main/java/lab/
    ├── server/Server.java
    └── client/Client.java
```

---

## 1. Сборка

```bash
cd network-lab
mvn package -DskipTests
# создаст target/network-lab.jar
```

---

## 2. Запуск сервера

В **первом** терминале:

```bash
chmod +x run_server.sh
./run_server.sh 9090
```

Или вручную:
```bash
java -cp target/network-lab.jar lab.server.Server 9090
```

---

## 3. Запуск клиента (один сценарий вручную)

Во **втором** терминале:

```bash
# Формат:
# java -cp target/network-lab.jar lab.client.Client \
#      <host> <port> <N> <M> <Q> [tcpNoDelay=true|false] [outputFile.csv]

# Сценарий 1 — маленькие массивы, tcpNoDelay=true
java -cp target/network-lab.jar lab.client.Client \
     127.0.0.1 9090 8 5000 25 true results/scenario1_true.csv

# То же, но tcpNoDelay=false
java -cp target/network-lab.jar lab.client.Client \
     127.0.0.1 9090 8 5000 25 false results/scenario1_false.csv
```

---

## 4. Запуск всех сценариев автоматически

```bash
chmod +x run_scenarios.sh
./run_scenarios.sh          # использует 127.0.0.1:9090
# или ./run_scenarios.sh 192.168.1.10 9090  (удалённый сервер)
```

Создаёт в `results/`:

| Файл | Сценарий |
|------|----------|
| `scenario1_small_nodelay_true.csv`  | N=8, M=5000, Q=25, noDelay=**true** |
| `scenario1_small_nodelay_false.csv` | N=8, M=5000, Q=25, noDelay=**false** |
| `scenario2_large_nodelay_true.csv`  | N=1024, M=5000, Q=10, noDelay=**true** |
| `scenario2_large_nodelay_false.csv` | N=1024, M=5000, Q=10, noDelay=**false** |
| `scenario3a_N1_M1024_Q25.csv`       | N=1, M=1024, Q=25 |
| `scenario3b_N64_M512_Q25.csv`       | N=64, M=512, Q=25 |
| `scenario3c_N256_M2048_Q1.csv`      | N=256, M=2048, Q=1 |

---

## 5. WireShark — захват трафика

```bash
# Запустить захват на loopback интерфейсе (lo), порт 9090
sudo wireshark -i lo -k -f "tcp port 9090"

# Или через tshark (без GUI):
sudo tshark -i lo -f "tcp port 9090" -w capture.pcap
```

Что искать в WireShark:
- Фильтр: `tcp.port == 9090`
- Видно: TCP handshake (SYN/SYN-ACK/ACK), затем пары Data→Data
- С `tcpNoDelay=false` при малых пакетах виден алгоритм Нейгла:
  несколько маленьких пакетов объединяются в один — задержка растёт

---

## 6. Построение графика в Excel / LibreOffice

1. Открыть CSV из `results/`
2. Выбрать оба столбца (`bytes`, `avg_time_ms`)
3. Вставить → Диаграмма → Точечная (XY Scatter)
4. Ось X: `bytes`, ось Y: `avg_time_ms`

---

## 7. Интерпретация графиков

### Сценарий 1 (N=8, маленькие пакеты)

- **tcpNoDelay=true**: время почти константно (≈ RTT loopback ~0–1 мс).
  Каждый пакет отправляется немедленно.
- **tcpNoDelay=false**: алгоритм Нейгла буферизует маленькие пакеты
  (до 40 мс задержки на ожидание накопления данных). Время резко
  возрастает при малых размерах и может быть нестабильным.
- График: почти горизонтальная линия (noDelay=true) vs. хаотичная
  или повышенная (noDelay=false).

### Сценарий 2 (N=1024, большие пакеты)

- Линейный рост времени с ростом размера массива — ожидаемо,
  так как время = время передачи данных + RTT.
- При больших пакетах алгоритм Нейгла почти не влияет — буфер
  быстро заполняется и пакет всё равно отправляется.
- График: восходящая линия, близкая к прямой.

### Сценарий 3 (кастомные параметры)

- N=1: минимальный рост, доминирует фиксированный overhead (RTT).
- N=64: умеренный линейный рост — хорошо видна линейная зависимость.
- N=256, Q=1: высокий разброс (Q=1 — нет усреднения); при большом Q
  среднее сглаживается.

### Общий вывод

Время отклика = **RTT** (задержка канала, ≈ константа на localhost)
                + **Transmission Delay** (size / bandwidth, растёт линейно)
                + **Nagle delay** (0 при noDelay=true, до 40 мс при false).

На localhost RTT ≈ 0 мс, поэтому на малых пакетах (Сценарий 1)
алгоритм Нейгла доминирует, а на больших (Сценарий 2) — размер данных.

---

## Параметры командной строки клиента

| # | Параметр | Описание |
|---|----------|----------|
| 1 | `host` | IP или hostname сервера |
| 2 | `port` | TCP-порт |
| 3 | `N` | шаг размера (байт) |
| 4 | `M` | кол-во итераций |
| 5 | `Q` | кол-во под-итераций |
| 6 | `tcpNoDelay` | `true` / `false` (опц., default=true) |
| 7 | `outputFile` | путь к CSV (опц., default=stdout) |
