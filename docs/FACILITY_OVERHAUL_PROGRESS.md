# Генерация комплексов

## Аудит 3dddc49, 0.30.0
Minecraft 1.20.1, Java 17, Yarn build.10, Loader 0.15.11, API 0.92.2, Loom 1.6-SNAPSHOT. В CI Gradle 8.7, wrapper отсутствует. Первая попытка локальной сборки остановилась на загрузке Loom.
В main нет генератора или карты. ModCommands и FacilityTerminalSystem переводят общий ProtocolState (NBT мира) в DEPLOYMENT, EXPLORATION и EXTRACTION. Квоты и расчёт выручки остаются в ProtocolState. SampleLootSystem заполняет зарегистрированные инвентари при открытии или сканировании. Двери требуют карт, поэтому их нельзя ставить на обязательных путях. FacilityAccessSystem после проверки возвращал PASS для железной двери. FacilityAtmosphereSystem синхронизирует аварийные лампы рядом с игроками. Электричество, события, очистка, переноска груза, ранения и концовки уже существуют.
EnemyDirector выбирает BIO по профилю, крупнейший обычный BIO-07 занимает 2 × 2.8. Отдельного типа BIO-06 в ModEntities нет, есть паразит. BIO-09 не включаем в рейды. Клиентские рендеры и HUD отделены. В tools уже есть cpgen, генераторы блоков, предметов, мобов и статический просмотр моделей.
Внешнее ТЗ.txt подтверждает медицинскую Медею и органическое ядро Нуля. План работ — независимый план уровня, проверка проходов, библиотека cpgen и размещение через серверный цикл с сохранением ручного режима.

## Геометрия и ресурсы
Добавлены FacilityPlan, Suite и Assembly. Семь базовых топологий с ответвлениями, независимые потоки, восемь масок, каталог 41 назначения. Сгенерированы 147 описаний блоков, включая 60 отделочных вариантов. Геометрия в environment.json определяет повороты и формы коллизий. Листы моделей получены из JSON и PNG. Модель кресла и стойки на тёмном фоне требуют усиления контраста.

## План размещения
Building формирует итоговые координаты с запретом пересечений. Тест tools/check_facility.sh проверяет 100 seed на профиль и повторы. Первая проверка нашла пересечение лестницы с границей восьмиугольного атриума. Исправлено уменьшением среза. 400 повторяемых планов прошли, 5805 комнат, 50 композиций вместе со сценами. Это тест в памяти.

## Интеграция
FacilityRun привязан к обеим точкам запуска, управляет пакетным размещением, NBT и возвратом игроков. Карты доступа открывают боковые тайники. Ключи контейнеров генерируемого измерения изолированы в неиспользуемом диапазоне высоты. Порог выдачи дополнительных находок учитывает квоту. Установлены настройки и отладочные команды.
Первый запуск Fabric GameTest показал, что тестовый сервер создаёт только overworld. Повторный запуск в плоском тестовом мире прошёл для четырёх профилей. Это не проверка загрузки измерения в обычной игре. Расширена библиотека до 167 блоков. Валидация ресурсов и повторный прогон 400 seed прошли.

## Срез на 23 декабря 2026

**Статус — интегрированный прототип для проверки.** Все этапы приёмки большого обновления пока не закрыты.

- Размещение учитывает маски, основной маршрут, подход к интерактивным объектам, опору поверхностей, свободную вертикаль и допустимый размер группы. Для небольших отсеков есть компактные варианты. Добавлены перегородки, вертикальные подключения, двухсекционные шкафы, оборудование и предметы на столах.
- Кресла получили более светлое основание, усилен контраст обивки. Просмотр разрезов показал пропуски оборудования в тесных комнатах. Добавлена гарантия основной композиции. Расширенная проверка маршрута нашла отсутствующую полосу пола на входе в T-образное помещение. Маска исправлена.
- Временные билеты чанков запрашиваются по три за тик. Проверка isChunkLoaded не гарантировала готовность к записи. Вариант с синхронной догрузкой давал задержку до 3414 мс. В итоговой версии сервер ждёт готовности через getWorldChunk с ограничением времени. Билеты снимаются после строительства, ошибки или сброса.
- Терминал и команды используют один FacilityRun. Ручные карты доступны. Описание команд и настроек находится в FACILITY_GENERATION.md. Отдельные предметы окружения не имеют собственных тиков. Вывески используют штатный SignBlockEntity. Количество вывесок равно двум на переход. Кроме них размещаются бочки. Кешируются четыре формы для каждой составной модели.
- В комплекте 215 регистраций и 215 PNG. 60 отделочных кубов, 1 составное окно, 35 моделей мебели, 49 приборов и секций, 40 наборов реквизита, 20 элементов коммуникаций и 10 светильников. Из них 155 разных наборов кубоидов. Инвентарные модели ссылаются на блоки. Три прежних защищённых двери используются в нишах. Новые функциональные типы дверей не добавлялись.
- Среда сборки — Java 17, Gradle 8.10.2, Loom 1.6.12 из 1.6-SNAPSHOT. В изолированной среде исходный Loom выдавал SocketException при проверке Unix-сокетов. Только локальный экземпляр Loom сообщает об отсутствии такой поддержки. Настройки проекта и опубликованные зависимости не подменялись. Сборка немодифицированным Loom в CI не проверена. Точная исходная сборка до правок не подтверждена.
- gradle build runGametest --offline прошёл после загрузки зависимостей. Тест загрузил 215 регистраций на стороне сервера. Сетевая проверка ключа Yggdrasil была недоступна. В GameTest без клиентов это не остановило тест. Проверена установка блоков в плоском тестовом мире с четырьмя последовательными запусками и сбросами. Валидация проверяет коллизии на центральных маршрутах, центры комнат, положение и подходы к целям.
- sh tools/check_facility.sh прошёл на 400 планах и их повторах. По 100 seed на профиль, 5805 комнат, 6993163 записи, в среднем 6,04 мс на план с расстановкой и BFS. В выборке встретились все 155 сочетаний типа и индекса схемы. Это не доказывает уникальность каждой итоговой расстановки. Отдельно на 40 seed проверены отключение вертикальности и неизменность целей на LOW. python tools/validate_environment.py с выводом теста подтвердил охват всех 215 блоков, локализации, UV, направления, модели предметов, опоры геометрии в манифесте и ссылки на PNG. Реальный клиентский рендер не проверен.

| Профиль | Seed | Комнат | Блоков | Установка, мс | Пиковый пакет, мс | С подготовкой, мс |
|---|---:|---:|---:|---:|---:|---:|
| БИОС | 42 | 14 | 18075 | 132 | 8 | 1948 |
| ГЕНЕЗИС | 43 | 15 | 17917 | 87 | 8 | 1779 |
| МЕДЕЯ | 44 | 15 | 18020 | 139 | 32 | 2710 |
| НУЛЬ | 45 | 14 | 16783 | 82 | 8 | 1914 |

Это один запуск GameTest с ускоренными тиками. Установка измеряет суммарное время циклов записи. Время с подготовкой включает ожидание загрузки чанков. Показатели не являются замером FPS или времени серверного тика на целевом ПК.

## Следующий шаг

Запустить обычный клиент и отдельный сервер с тестовой копией сохранения. Сначала подтвердить наличие containment_protocol:facilities, провести BIOS 42 с двумя игроками, проверить возвращение через терминал, перезапуск при незавершённом строительстве, отключение питания и выгрузку чанков. Проверить реальное поведение карт доступа, добычу квоты, биомассу, навигацию BIO и сценарии ранения и эвакуации. Выполнить замеры памяти, FPS и серверного тика. Нужен тест отключившихся и погибших игроков. Нет автоочистки старых участков на диске, версионирования незавершённых планов или гарантии совместимости при смене версии в середине рейда.

Остаются новые двери и шлюзы, полный набор специализированного оборудования, расширенные состояния и анимации экранов, настоящее затопление, разрушаемые маршруты, полноценные этажи друг над другом, точная маршрутизация BIO и более разнообразные схемы комнат. LEAK означает визуальный след. Вертикальные маршруты сейчас связывают две отметки горизонтально соседних крыльев. События и спавн противников используют исходную игровую случайность. Звуковые зоны используют звуки Minecraft. Приёмка многопользовательской игры и визуальная полировка в клиенте не выполнены.

## Каталог

Для каждого имени ниже есть blockstates/env_<имя>.json, models/block/env_<имя>.json и models/item/env_<имя>.json. PNG с тем же именем находится в textures/block для отделки и textures/block/model для составных моделей.

- **architecture** — adm_wall, adm_stripe, adm_base, adm_tile, adm_track, adm_roof, adm_vent, adm_frame, adm_crack, adm_hazard, lab_wall, lab_stripe, lab_base, lab_tile, lab_track, lab_roof, lab_vent, lab_frame, lab_crack, lab_hazard, med_wall, med_stripe, med_base, med_tile, med_track, med_roof, med_vent, med_frame, med_crack, med_hazard, tec_wall, tec_stripe, tec_base, tec_tile, tec_track, tec_roof, tec_vent, tec_frame, tec_crack, tec_hazard, bio_wall, bio_stripe, bio_base, bio_tile, bio_track, bio_roof, bio_vent, bio_frame, bio_crack, bio_hazard, log_wall, log_stripe, log_base, log_tile, log_track, log_roof, log_vent, log_frame, log_crack, log_hazard
- **equipment** — pc, off, cctv, printer, microscope, vials, samples, analyzer, lens, ecg, scope, monitor, scanner, sink, console, rack, pallet, fridge, cooler, washer, panel, electric, radiator, duct, tank, capsule, rupture, broken, spool, fan, motor, alternator, pump, server_bank, notebook, radio, centrifuge, quench, defib, sterilizer, capsule_crown, tank_cap, locker_top, med_top, cold_top, archive_top, transducer, open_panel, exhaust
- **furniture** — desk, counter, lab, medical, side, table, toolbench, chair, operator, patient, stool, bench, fallen, cabinet, file, locker, open_locker, shelf, med_cabinet, head, foot, surgery, extension, screen, drip, cart, trolley, sofa, visitor, coffee_table, pedestal, island, supply, crate_shelf, workseat
- **glass** — window
- **light** — strip, twin, surgical, cage, signal, cold, failed, reserve, pendant, grid
- **prop** — coffee, papers, journal, kettle, tray, kit, tools, drill, parcel, case, toolbox, box, bin, debris, lamp, phone, water, folder, mask, pencils, badge, keys, tipped, flask, pad, clipboard, binders, dispatch, tape, wrap, gauze, gloves, packs, cups, lunch, spanner, battery, circuit, stationery, calendar
- **service** — riser, collar, duct_cap, socket, conduit, junction, loom, valve, hanger, wire_drop, fan_grate, hatch, pipe_joint, trunk_joint, duct_run, duct_intake, strap, bio_pipe, pipe, cable

**Suite** — ARRIVAL, RECORDS, BRIEFING, RESEARCH_OFFICE, LOCKER_ROOM, CAFETERIA, CHECKPOINT, PRINT_ROOM, ANALYSIS, CRYO_STORE, OPTICS, INCUBATOR, WASHROOM, SAMPLE_BANK, OBSERVATORY, SPECTROMETRY, NEUROLOGY, SURGERY, WARD, MORGUE, ISOLATION, PHARMACY, TRIAGE, RADIOLOGY, POWER, SERVERS, PUMP_HALL, VENTILATION, SUBSTATION, WORKSHOP, COOLING, DISPATCH, HOLDING, NEST, ORIGIN, QUARANTINE, TRANSFER, LOADING, COLD_CHAIN, SORTING, LINEN

**Assembly** — RECEPTION, WAITING, SECURITY, ARCHIVE, OFFICE, COPIER, MEETING, LOCKERS, LAUNDRY, COFFEE, DINING, KITCHEN, MICROSCOPY, ASSAY, STORAGE, CRYO, POD, MONITORING, WASH, OPTICAL, DIAGNOSTIC, BEDSIDE, THEATRE, STERILE, NURSING, DYNAMO, SWITCHBOARD, REPAIR, RACK, CONTROL, PUMP, AIR, CHILLER, BREACH, PACKING, TRANSPORT, FLIGHT, BLACKOUT, ABORTED, OVERTIME, RESCUE, SALVAGE, SPILL, LOST_MAIL, BARRICADE, WATCH, RELIEF, THAW, ABANDONED, LEAK
