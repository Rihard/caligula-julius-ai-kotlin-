package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.core.Buffer
import com.bsl90.exp.julius.core.FILE_NAME_MAX
import com.bsl90.exp.julius.core.LangMessageType
import com.bsl90.exp.julius.core.MAY_BE_LOCALIZED
import com.bsl90.exp.julius.core.encodingToUtf8
import com.bsl90.exp.julius.core.fileExists
import com.bsl90.exp.julius.core.langGetMessage
import com.bsl90.exp.julius.core.timeGetMillis
import com.bsl90.exp.julius.figure.formationGridOffsetForInvasion
import com.bsl90.exp.julius.game.gameTimeMonth
import com.bsl90.exp.julius.game.gameTimeYear
import com.bsl90.exp.julius.graphics.WINDOW_CITY
import com.bsl90.exp.julius.graphics.windowInvalidate
import com.bsl90.exp.julius.graphics.windowIs
import com.bsl90.exp.julius.sound.SOUND_EFFECT_FANFARE
import com.bsl90.exp.julius.sound.SOUND_EFFECT_FANFARE_URGENT
import com.bsl90.exp.julius.sound.soundEffectPlay
import com.bsl90.exp.julius.window.windowMessageDialogShowCityMessage

/**
 * Сообщения города — порт модуля `city/message.c` (+ `city/message.h`).
 *
 * Журнал на 1000 сообщений (`MAX_MESSAGES`), очередь на 20 (`MAX_QUEUE`),
 * публикация с всплывающим окном / очередью / звуком, задержки по категориям
 * (с багом оригинала для fishing/no-working-dock), сортировка и компактизация
 * журнала, advisor-маппинг, области проблем (катастрофы/вторжения), пороги
 * населения, скролл и сериализация.
 *
 * Три C-enum из `message.h` перенесены как top-level `const val` (133
 * константы: `message_category` — 9 членов, `message_advisor` — 8 членов,
 * `city_message_type` — 116 разреженных членов), сигнатуры функций принимают
 * `Int` — совместимость с 10 Kotlin-потребителями и C-структура (`message_type`
 * в struct `city_message` — `int`).
 *
 * **Последствия заглушек зависимостей:**
 * - `windowIs` → 0 (`graphics/Window.kt`) — сообщение с `usePopup = 1` всегда
 *   уходит в очередь (всплывающее окно показывается только из
 *   [cityMessageProcessQueue], который вызывают оконные модули — не
 *   портированы);
 * - `langGetMessage` → дефолтный `LangMessage` (`core/Lang.kt`:
 *   `messageType = GENERAL`, `urgent = 0`, `video.text = null`) — [hasVideo]
 *   всегда 0 (звук без видео), urgent-фанфары не выбираются, `problemCount`
 *   не выставляется из [cityMessagePost];
 * - `timeGetMillis` → 0 (`core/Time.kt`) — звуковой интервал категорий
 *   ([cityMessageApplySoundInterval]) и 3-секундное окно кликов по области
 *   проблем ([cityMessageNextProblemAreaGridOffset]) работают по нулевым
 *   меткам;
 * - `fileExists` → 0 (`core/FileObj.kt`) и `encodingToUtf8` → пустая строка
 *   (`core/Encoding.kt`) — ветка видео в [hasVideo] мертва;
 * - `Buffer` — заглушка (`core/Buffer.kt`) — раскладка сейва
 *   ([cityMessageSaveState]/[cityMessageLoadState]) пишется, но не
 *   сохраняется до переноса `core/buffer.c` (дефект `checkSize` — многострочный
 *   обмен не заработает).
 */

// ---------------------------------------------------------------------------
// Константы (#define из message.c:14–16)
// ---------------------------------------------------------------------------

/**
 * MAX_MESSAGES = 1000 — `#define` из `city/message.c:14` — размер журнала
 * сообщений.
 */
const val MAX_MESSAGES = 1000

/**
 * MAX_QUEUE = 20 — `#define` из `city/message.c:15` — размер очереди
 * сообщений.
 */
const val MAX_QUEUE = 20

/**
 * MAX_MESSAGE_CATEGORIES = 20 — `#define` из `city/message.c:16` — размер
 * массивов счётчиков и задержек категорий.
 */
const val MAX_MESSAGE_CATEGORIES = 20

// ---------------------------------------------------------------------------
// Константы (enum message_category, city/message.h:6–16)
// ---------------------------------------------------------------------------

/**
 * MESSAGE_CAT_RIOT = 0 — член C-enum `message_category`
 * (`city/message.h:7`) — категория сообщений «бунт».
 */
const val MESSAGE_CAT_RIOT = 0

/**
 * MESSAGE_CAT_FIRE = 1 — член C-enum `message_category`
 * (`city/message.h:8`) — категория сообщений «пожар».
 */
const val MESSAGE_CAT_FIRE = 1

/**
 * MESSAGE_CAT_COLLAPSE = 2 — член C-enum `message_category`
 * (`city/message.h:9`) — категория сообщений «обрушение».
 */
const val MESSAGE_CAT_COLLAPSE = 2

/**
 * MESSAGE_CAT_RIOT_COLLAPSE = 3 — член C-enum `message_category`
 * (`city/message.h:10`) — категория сообщений «бунт/обрушение»; задаёт размер
 * массива `last_sound_time` (`message.c:43`).
 */
const val MESSAGE_CAT_RIOT_COLLAPSE = 3

/**
 * MESSAGE_CAT_BLOCKED_DOCK = 4 — член C-enum `message_category`
 * (`city/message.h:11`) — категория сообщений «док заблокирован».
 */
const val MESSAGE_CAT_BLOCKED_DOCK = 4

/**
 * MESSAGE_CAT_WORKERS_NEEDED = 8 — член C-enum `message_category`
 * (`city/message.h:12`) — категория сообщений «нужны работники».
 */
const val MESSAGE_CAT_WORKERS_NEEDED = 8

/**
 * MESSAGE_CAT_TUTORIAL3 = 9 — член C-enum `message_category`
 * (`city/message.h:13`) — категория сообщений «обучение 3».
 */
const val MESSAGE_CAT_TUTORIAL3 = 9

/**
 * MESSAGE_CAT_NO_WORKING_DOCK = 10 — член C-enum `message_category`
 * (`city/message.h:14`) — категория сообщений «нет работающего дока»; задержка
 * хранится в `message_count` (баг оригинала, [cityMessagePostWithMessageDelay]).
 */
const val MESSAGE_CAT_NO_WORKING_DOCK = 10

/**
 * MESSAGE_CAT_FISHING_BLOCKED = 11 — член C-enum `message_category`
 * (`city/message.h:15`) — категория сообщений «рыбалка заблокирована»;
 * задержка хранится в `message_count` (баг оригинала,
 * [cityMessagePostWithMessageDelay]).
 */
const val MESSAGE_CAT_FISHING_BLOCKED = 11

// ---------------------------------------------------------------------------
// Константы (enum message_advisor, city/message.h:18–27)
// ---------------------------------------------------------------------------

/**
 * MESSAGE_ADVISOR_NONE = 0 — член C-enum `message_advisor`
 * (`city/message.h:19`) — советник не назначен.
 */
const val MESSAGE_ADVISOR_NONE = 0

/**
 * MESSAGE_ADVISOR_LABOR = 1 — член C-enum `message_advisor`
 * (`city/message.h:20`) — советник «работники».
 */
const val MESSAGE_ADVISOR_LABOR = 1

/**
 * MESSAGE_ADVISOR_TRADE = 2 — член C-enum `message_advisor`
 * (`city/message.h:21`) — советник «торговля».
 */
const val MESSAGE_ADVISOR_TRADE = 2

/**
 * MESSAGE_ADVISOR_POPULATION = 3 — член C-enum `message_advisor`
 * (`city/message.h:22`) — советник «население».
 */
const val MESSAGE_ADVISOR_POPULATION = 3

/**
 * MESSAGE_ADVISOR_IMPERIAL = 4 — член C-enum `message_advisor`
 * (`city/message.h:23`) — советник «имперский».
 */
const val MESSAGE_ADVISOR_IMPERIAL = 4

/**
 * MESSAGE_ADVISOR_MILITARY = 5 — член C-enum `message_advisor`
 * (`city/message.h:24`) — советник «военный».
 */
const val MESSAGE_ADVISOR_MILITARY = 5

/**
 * MESSAGE_ADVISOR_HEALTH = 6 — член C-enum `message_advisor`
 * (`city/message.h:25`) — советник «здоровье».
 */
const val MESSAGE_ADVISOR_HEALTH = 6

/**
 * MESSAGE_ADVISOR_RELIGION = 7 — член C-enum `message_advisor`
 * (`city/message.h:26`) — советник «религия».
 */
const val MESSAGE_ADVISOR_RELIGION = 7// ---------------------------------------------------------------------------
// Константы (enum city_message_type, city/message.h:29–146; значения 2–121,
// пропуски 51, 83, 113, 120)
// ---------------------------------------------------------------------------

/**
 * MESSAGE_POPULATION_500 = 2 — член C-enum `city_message_type`
 * (`city/message.h:30`) — сообщение «население достигло 500».
 */
const val MESSAGE_POPULATION_500 = 2

/**
 * MESSAGE_POPULATION_1000 = 3 — член C-enum `city_message_type`
 * (`city/message.h:31`) — сообщение «население достигло 1000».
 */
const val MESSAGE_POPULATION_1000 = 3

/**
 * MESSAGE_POPULATION_2000 = 4 — член C-enum `city_message_type`
 * (`city/message.h:32`) — сообщение «население достигло 2000».
 */
const val MESSAGE_POPULATION_2000 = 4

/**
 * MESSAGE_POPULATION_3000 = 5 — член C-enum `city_message_type`
 * (`city/message.h:33`) — сообщение «население достигло 3000».
 */
const val MESSAGE_POPULATION_3000 = 5

/**
 * MESSAGE_POPULATION_5000 = 6 — член C-enum `city_message_type`
 * (`city/message.h:34`) — сообщение «население достигло 5000».
 */
const val MESSAGE_POPULATION_5000 = 6

/**
 * MESSAGE_POPULATION_10000 = 7 — член C-enum `city_message_type`
 * (`city/message.h:35`) — сообщение «население достигло 10000».
 */
const val MESSAGE_POPULATION_10000 = 7

/**
 * MESSAGE_POPULATION_15000 = 8 — член C-enum `city_message_type`
 * (`city/message.h:36`) — сообщение «население достигло 15000».
 */
const val MESSAGE_POPULATION_15000 = 8

/**
 * MESSAGE_POPULATION_20000 = 9 — член C-enum `city_message_type`
 * (`city/message.h:37`) — сообщение «население достигло 20000».
 */
const val MESSAGE_POPULATION_20000 = 9

/**
 * MESSAGE_POPULATION_25000 = 10 — член C-enum `city_message_type`
 * (`city/message.h:38`) — сообщение «население достигло 25000».
 */
const val MESSAGE_POPULATION_25000 = 10

/**
 * MESSAGE_RIOT = 11 — член C-enum `city_message_type`
 * (`city/message.h:39`) — сообщение «бунт».
 */
const val MESSAGE_RIOT = 11

/**
 * MESSAGE_FIRE = 12 — член C-enum `city_message_type`
 * (`city/message.h:40`) — сообщение «пожар».
 */
const val MESSAGE_FIRE = 12

/**
 * MESSAGE_COLLAPSED_BUILDING = 13 — член C-enum `city_message_type`
 * (`city/message.h:41`) — сообщение «обрушено здание».
 */
const val MESSAGE_COLLAPSED_BUILDING = 13

/**
 * MESSAGE_DESTROYED_BUILDING = 14 — член C-enum `city_message_type`
 * (`city/message.h:42`) — сообщение «разрушено здание».
 */
const val MESSAGE_DESTROYED_BUILDING = 14

/**
 * MESSAGE_NAVIGATION_IMPOSSIBLE = 15 — член C-enum `city_message_type`
 * (`city/message.h:43`) — сообщение «навигация невозможна».
 */
const val MESSAGE_NAVIGATION_IMPOSSIBLE = 15

/**
 * MESSAGE_CITY_IN_DEBT = 16 — член C-enum `city_message_type`
 * (`city/message.h:44`) — сообщение «город в долгу (первый спасательный заём)».
 */
const val MESSAGE_CITY_IN_DEBT = 16

/**
 * MESSAGE_CITY_IN_DEBT_AGAIN = 17 — член C-enum `city_message_type`
 * (`city/message.h:45`) — сообщение «город снова в долгу».
 */
const val MESSAGE_CITY_IN_DEBT_AGAIN = 17

/**
 * MESSAGE_CITY_STILL_IN_DEBT = 18 — член C-enum `city_message_type`
 * (`city/message.h:46`) — сообщение «город всё ещё в долгу».
 */
const val MESSAGE_CITY_STILL_IN_DEBT = 18

/**
 * MESSAGE_CAESAR_WRATH = 19 — член C-enum `city_message_type`
 * (`city/message.h:47`) — сообщение «Цезарь в гневе и вторгнется через год».
 */
const val MESSAGE_CAESAR_WRATH = 19

/**
 * MESSAGE_CAESAR_ARMY_CONTINUE = 20 — член C-enum `city_message_type`
 * (`city/message.h:48`) — сообщение «год прошёл, осада продолжается».
 */
const val MESSAGE_CAESAR_ARMY_CONTINUE = 20

/**
 * MESSAGE_CAESAR_ARMY_RETREAT = 21 — член C-enum `city_message_type`
 * (`city/message.h:49`) — сообщение «армия Цезаря отступает».
 */
const val MESSAGE_CAESAR_ARMY_RETREAT = 21

/**
 * MESSAGE_LOCAL_UPRISING = 22 — член C-enum `city_message_type`
 * (`city/message.h:50`) — сообщение «местное восстание».
 */
const val MESSAGE_LOCAL_UPRISING = 22

/**
 * MESSAGE_BARBARIAN_ATTACK = 23 — член C-enum `city_message_type`
 * (`city/message.h:51`) — сообщение «нападение варваров».
 */
const val MESSAGE_BARBARIAN_ATTACK = 23

/**
 * MESSAGE_CAESAR_ARMY_ATTACK = 24 — член C-enum `city_message_type`
 * (`city/message.h:52`) — сообщение «армия Цезаря атакует».
 */
const val MESSAGE_CAESAR_ARMY_ATTACK = 24

/**
 * MESSAGE_DISTANT_BATTLE = 25 — член C-enum `city_message_type`
 * (`city/message.h:53`) — сообщение «дальнее сражение».
 */
const val MESSAGE_DISTANT_BATTLE = 25

/**
 * MESSAGE_ENEMIES_CLOSING = 26 — член C-enum `city_message_type`
 * (`city/message.h:54`) — сообщение «враги приближаются».
 */
const val MESSAGE_ENEMIES_CLOSING = 26

/**
 * MESSAGE_ENEMIES_AT_THE_DOOR = 27 — член C-enum `city_message_type`
 * (`city/message.h:55`) — сообщение «враги у ворот».
 */
const val MESSAGE_ENEMIES_AT_THE_DOOR = 27

/**
 * MESSAGE_CAESAR_REQUESTS_GOODS = 28 — член C-enum `city_message_type`
 * (`city/message.h:56`) — сообщение «Цезарь требует товары».
 */
const val MESSAGE_CAESAR_REQUESTS_GOODS = 28

/**
 * MESSAGE_CAESAR_REQUESTS_MONEY = 29 — член C-enum `city_message_type`
 * (`city/message.h:57`) — сообщение «Цезарь требует деньги».
 */
const val MESSAGE_CAESAR_REQUESTS_MONEY = 29

/**
 * MESSAGE_CAESAR_REQUESTS_ARMY = 30 — член C-enum `city_message_type`
 * (`city/message.h:58`) — сообщение «Цезарь требует армию».
 */
const val MESSAGE_CAESAR_REQUESTS_ARMY = 30

/**
 * MESSAGE_REQUEST_REMINDER = 31 — член C-enum `city_message_type`
 * (`city/message.h:59`) — сообщение «напоминание о требовании».
 */
const val MESSAGE_REQUEST_REMINDER = 31

/**
 * MESSAGE_REQUEST_RECEIVED = 32 — член C-enum `city_message_type`
 * (`city/message.h:60`) — сообщение «требование получено».
 */
const val MESSAGE_REQUEST_RECEIVED = 32

/**
 * MESSAGE_REQUEST_REFUSED = 33 — член C-enum `city_message_type`
 * (`city/message.h:61`) — сообщение «требование отклонено».
 */
const val MESSAGE_REQUEST_REFUSED = 33

/**
 * MESSAGE_REQUEST_REFUSED_OVERDUE = 34 — член C-enum `city_message_type`
 * (`city/message.h:62`) — сообщение «требование отклонено с просрочкой».
 */
const val MESSAGE_REQUEST_REFUSED_OVERDUE = 34

/**
 * MESSAGE_REQUEST_RECEIVED_LATE = 35 — член C-enum `city_message_type`
 * (`city/message.h:63`) — сообщение «требование получено с опозданием».
 */
const val MESSAGE_REQUEST_RECEIVED_LATE = 35

/**
 * MESSAGE_UNEMPLOYMENT = 36 — член C-enum `city_message_type`
 * (`city/message.h:64`) — сообщение «безработица».
 */
const val MESSAGE_UNEMPLOYMENT = 36

/**
 * MESSAGE_WORKERS_NEEDED = 37 — член C-enum `city_message_type`
 * (`city/message.h:65`) — сообщение «нужны работники».
 */
const val MESSAGE_WORKERS_NEEDED = 37

/**
 * MESSAGE_SMALL_FESTIVAL = 38 — член C-enum `city_message_type`
 * (`city/message.h:66`) — сообщение «проведение малого фестиваля».
 */
const val MESSAGE_SMALL_FESTIVAL = 38

/**
 * MESSAGE_LARGE_FESTIVAL = 39 — член C-enum `city_message_type`
 * (`city/message.h:67`) — сообщение «проведение большого фестиваля».
 */
const val MESSAGE_LARGE_FESTIVAL = 39

/**
 * MESSAGE_GRAND_FESTIVAL = 40 — член C-enum `city_message_type`
 * (`city/message.h:68`) — сообщение «проведение великого фестиваля».
 */
const val MESSAGE_GRAND_FESTIVAL = 40

/**
 * MESSAGE_WRATH_OF_CERES = 41 — член C-enum `city_message_type`
 * (`city/message.h:69`) — сообщение «гнев Цереры (большая порча)».
 */
const val MESSAGE_WRATH_OF_CERES = 41

/**
 * MESSAGE_WRATH_OF_NEPTUNE_NO_SEA_TRADE = 42 — член C-enum `city_message_type`
 * (`city/message.h:70`) — сообщение «гнев Нептуна при отсутствии морских путей (большая порча)».
 */
const val MESSAGE_WRATH_OF_NEPTUNE_NO_SEA_TRADE = 42

/**
 * MESSAGE_WRATH_OF_MERCURY = 43 — член C-enum `city_message_type`
 * (`city/message.h:71`) — сообщение «гнев Меркурия (большая порча)».
 */
const val MESSAGE_WRATH_OF_MERCURY = 43

/**
 * MESSAGE_WRATH_OF_MARS_NO_MILITARY = 44 — член C-enum `city_message_type`
 * (`city/message.h:72`) — сообщение «гнев Марса при отсутствии военных (малая/большая порча)».
 */
const val MESSAGE_WRATH_OF_MARS_NO_MILITARY = 44

/**
 * MESSAGE_WRATH_OF_VENUS = 45 — член C-enum `city_message_type`
 * (`city/message.h:73`) — сообщение «гнев Венеры (большая порча)».
 */
const val MESSAGE_WRATH_OF_VENUS = 45

/**
 * MESSAGE_PEOPLE_DISGRUNTLED = 46 — член C-enum `city_message_type`
 * (`city/message.h:74`) — сообщение «народ недоволен».
 */
const val MESSAGE_PEOPLE_DISGRUNTLED = 46

/**
 * MESSAGE_PEOPLE_UNHAPPY = 47 — член C-enum `city_message_type`
 * (`city/message.h:75`) — сообщение «народ несчастен».
 */
const val MESSAGE_PEOPLE_UNHAPPY = 47

/**
 * MESSAGE_PEOPLE_ANGRY = 48 — член C-enum `city_message_type`
 * (`city/message.h:76`) — сообщение «народ в ярости».
 */
const val MESSAGE_PEOPLE_ANGRY = 48

/**
 * MESSAGE_NOT_ENOUGH_FOOD = 49 — член C-enum `city_message_type`
 * (`city/message.h:77`) — сообщение «недостаточно еды».
 */
const val MESSAGE_NOT_ENOUGH_FOOD = 49

/**
 * MESSAGE_FOOD_NOT_DELIVERED = 50 — член C-enum `city_message_type`
 * (`city/message.h:78`) — сообщение «еда не доставлена».
 */
const val MESSAGE_FOOD_NOT_DELIVERED = 50

/**
 * MESSAGE_THEFT = 52 — член C-enum `city_message_type`
 * (`city/message.h:79`) — сообщение «кража».
 */
const val MESSAGE_THEFT = 52

/**
 * MESSAGE_TUTORIAL_FIRE = 53 — член C-enum `city_message_type`
 * (`city/message.h:80`) — сообщение «обучение: пожар».
 */
const val MESSAGE_TUTORIAL_FIRE = 53

/**
 * MESSAGE_TUTORIAL_COLLAPSE = 54 — член C-enum `city_message_type`
 * (`city/message.h:81`) — сообщение «обучение: обрушение».
 */
const val MESSAGE_TUTORIAL_COLLAPSE = 54

/**
 * MESSAGE_GODS_UNHAPPY = 55 — член C-enum `city_message_type`
 * (`city/message.h:82`) — сообщение «боги недовольны (минимальное настроение богов < 30, но >= 10)».
 */
const val MESSAGE_GODS_UNHAPPY = 55

/**
 * MESSAGE_TUTORIAL_WATER = 56 — член C-enum `city_message_type`
 * (`city/message.h:83`) — сообщение «обучение: вода».
 */
const val MESSAGE_TUTORIAL_WATER = 56

/**
 * MESSAGE_TUTORIAL_GROWING_YOUR_CITY = 57 — член C-enum `city_message_type`
 * (`city/message.h:84`) — сообщение «обучение: рост города».
 */
const val MESSAGE_TUTORIAL_GROWING_YOUR_CITY = 57

/**
 * MESSAGE_TUTORIAL_HUNGER_HALTS_IMMIGRANTS = 58 — член C-enum `city_message_type`
 * (`city/message.h:85`) — сообщение «обучение: голод останавливает иммигрантов».
 */
const val MESSAGE_TUTORIAL_HUNGER_HALTS_IMMIGRANTS = 58

/**
 * MESSAGE_TUTORIAL_RELIGION = 59 — член C-enum `city_message_type`
 * (`city/message.h:86`) — сообщение «обучение: религия».
 */
const val MESSAGE_TUTORIAL_RELIGION = 59

/**
 * MESSAGE_TUTORIAL_TAXES_INDUSTRY = 60 — член C-enum `city_message_type`
 * (`city/message.h:87`) — сообщение «обучение: налоги и промышленность».
 */
const val MESSAGE_TUTORIAL_TAXES_INDUSTRY = 60

/**
 * MESSAGE_TUTORIAL_TRADE = 61 — член C-enum `city_message_type`
 * (`city/message.h:88`) — сообщение «обучение: торговля».
 */
const val MESSAGE_TUTORIAL_TRADE = 61

/**
 * MESSAGE_EARTHQUAKE = 62 — член C-enum `city_message_type`
 * (`city/message.h:89`) — сообщение «землетрясение».
 */
const val MESSAGE_EARTHQUAKE = 62

/**
 * MESSAGE_GLADIATOR_REVOLT = 63 — член C-enum `city_message_type`
 * (`city/message.h:90`) — сообщение «восстание гладиаторов».
 */
const val MESSAGE_GLADIATOR_REVOLT = 63

/**
 * MESSAGE_EMPEROR_CHANGE = 64 — член C-enum `city_message_type`
 * (`city/message.h:91`) — сообщение «смена императора».
 */
const val MESSAGE_EMPEROR_CHANGE = 64

/**
 * MESSAGE_LAND_TRADE_DISRUPTED_SANDSTORMS = 65 — член C-enum `city_message_type`
 * (`city/message.h:92`) — сообщение «сухопутная торговля нарушена песчаными бурями».
 */
const val MESSAGE_LAND_TRADE_DISRUPTED_SANDSTORMS = 65

/**
 * MESSAGE_SEA_TRADE_DISRUPTED = 66 — член C-enum `city_message_type`
 * (`city/message.h:93`) — сообщение «морская торговля нарушена».
 */
const val MESSAGE_SEA_TRADE_DISRUPTED = 66

/**
 * MESSAGE_LAND_TRADE_DISRUPTED_LANDSLIDES = 67 — член C-enum `city_message_type`
 * (`city/message.h:94`) — сообщение «сухопутная торговля нарушена оползнями».
 */
const val MESSAGE_LAND_TRADE_DISRUPTED_LANDSLIDES = 67

/**
 * MESSAGE_ROME_RAISES_WAGES = 68 — член C-enum `city_message_type`
 * (`city/message.h:95`) — сообщение «Рим повышает wage».
 */
const val MESSAGE_ROME_RAISES_WAGES = 68

/**
 * MESSAGE_ROME_LOWERS_WAGES = 69 — член C-enum `city_message_type`
 * (`city/message.h:96`) — сообщение «Рим понижает wage».
 */
const val MESSAGE_ROME_LOWERS_WAGES = 69

/**
 * MESSAGE_CONTAMINATED_WATER = 70 — член C-enum `city_message_type`
 * (`city/message.h:97`) — сообщение «заражённая вода».
 */
const val MESSAGE_CONTAMINATED_WATER = 70

/**
 * MESSAGE_IRON_MINE_COLLAPED = 71 — член C-enum `city_message_type`
 * (`city/message.h:98`) — сообщение «железная шахта обрушилась».
 *
 * Опечатка оригинала: C-имя `MESSAGE_IRON_MINE_COLLAPED` (без «S») —
 * перенесено дословно.
 */
const val MESSAGE_IRON_MINE_COLLAPED = 71

/**
 * MESSAGE_CLAY_PIT_FLOODED = 72 — член C-enum `city_message_type`
 * (`city/message.h:99`) — сообщение «глиняный карьер затоплен».
 */
const val MESSAGE_CLAY_PIT_FLOODED = 72

/**
 * MESSAGE_GLADIATOR_REVOLT_FINISHED = 73 — член C-enum `city_message_type`
 * (`city/message.h:100`) — сообщение «восстание гладиаторов подавлено».
 */
const val MESSAGE_GLADIATOR_REVOLT_FINISHED = 73

/**
 * MESSAGE_INCREASED_TRADING = 74 — член C-enum `city_message_type`
 * (`city/message.h:101`) — сообщение «торговля увеличилась».
 */
const val MESSAGE_INCREASED_TRADING = 74

/**
 * MESSAGE_DECREASED_TRADING = 75 — член C-enum `city_message_type`
 * (`city/message.h:102`) — сообщение «торговля уменьшилась».
 */
const val MESSAGE_DECREASED_TRADING = 75

/**
 * MESSAGE_TRADE_STOPPED = 76 — член C-enum `city_message_type`
 * (`city/message.h:103`) — сообщение «торговля остановлена».
 */
const val MESSAGE_TRADE_STOPPED = 76

/**
 * MESSAGE_PRICE_INCREASED = 78 — член C-enum `city_message_type`
 * (`city/message.h:104`) — сообщение «цены повысились».
 */
const val MESSAGE_PRICE_INCREASED = 78

/**
 * MESSAGE_PRICE_DECREASED = 79 — член C-enum `city_message_type`
 * (`city/message.h:105`) — сообщение «цены понизились».
 */
const val MESSAGE_PRICE_DECREASED = 79

/**
 * MESSAGE_EMPIRE_HAS_EXPANDED = 77 — член C-enum `city_message_type`
 * (`city/message.h:106`) — сообщение «империя расширилась».
 *
 * В C объявлен после 79 (порядок объявлений в enum не по значениям) — порядок перенесён дословно.
 */
const val MESSAGE_EMPIRE_HAS_EXPANDED = 77

/**
 * MESSAGE_ROAD_TO_ROME_BLOCKED = 80 — член C-enum `city_message_type`
 * (`city/message.h:107`) — сообщение «дорога в Рим заблокирована».
 */
const val MESSAGE_ROAD_TO_ROME_BLOCKED = 80

/**
 * MESSAGE_WRATH_OF_NEPTUNE = 81 — член C-enum `city_message_type`
 * (`city/message.h:108`) — сообщение «гнев Нептуна (большая порча)».
 */
const val MESSAGE_WRATH_OF_NEPTUNE = 81

/**
 * MESSAGE_WRATH_OF_MARS = 82 — член C-enum `city_message_type`
 * (`city/message.h:109`) — сообщение «гнев Марса (большая порча)».
 */
const val MESSAGE_WRATH_OF_MARS = 82

/**
 * MESSAGE_DISTANT_BATTLE_LOST_NO_TROOPS = 84 — член C-enum `city_message_type`
 * (`city/message.h:110`) — сообщение «дальнее сражение проиграно: нет войск».
 */
const val MESSAGE_DISTANT_BATTLE_LOST_NO_TROOPS = 84

/**
 * MESSAGE_DISTANT_BATTLE_LOST_TOO_LATE = 85 — член C-enum `city_message_type`
 * (`city/message.h:111`) — сообщение «дальнее сражение проиграно: поздно».
 */
const val MESSAGE_DISTANT_BATTLE_LOST_TOO_LATE = 85

/**
 * MESSAGE_DISTANT_BATTLE_LOST_TOO_WEAK = 86 — член C-enum `city_message_type`
 * (`city/message.h:112`) — сообщение «дальнее сражение проиграно: слабы».
 */
const val MESSAGE_DISTANT_BATTLE_LOST_TOO_WEAK = 86

/**
 * MESSAGE_DISTANT_BATTLE_WON = 87 — член C-enum `city_message_type`
 * (`city/message.h:113`) — сообщение «дальнее сражение выиграно».
 */
const val MESSAGE_DISTANT_BATTLE_WON = 87

/**
 * MESSAGE_TROOPS_RETURN_FAILED = 88 — член C-enum `city_message_type`
 * (`city/message.h:114`) — сообщение «войска возвратились без победы».
 */
const val MESSAGE_TROOPS_RETURN_FAILED = 88

/**
 * MESSAGE_TROOPS_RETURN_VICTORIOUS = 89 — член C-enum `city_message_type`
 * (`city/message.h:115`) — сообщение «войска возвратились победителями».
 */
const val MESSAGE_TROOPS_RETURN_VICTORIOUS = 89

/**
 * MESSAGE_DISTANT_BATTLE_CITY_RETAKEN = 90 — член C-enum `city_message_type`
 * (`city/message.h:116`) — сообщение «город отбит у врага».
 */
const val MESSAGE_DISTANT_BATTLE_CITY_RETAKEN = 90

/**
 * MESSAGE_CERES_IS_UPSET = 91 — член C-enum `city_message_type`
 * (`city/message.h:117`) — сообщение «Церера испортилась (малая порча)».
 */
const val MESSAGE_CERES_IS_UPSET = 91

/**
 * MESSAGE_NEPTUNE_IS_UPSET = 92 — член C-enum `city_message_type`
 * (`city/message.h:118`) — сообщение «Нептун испортился (малая порча)».
 */
const val MESSAGE_NEPTUNE_IS_UPSET = 92

/**
 * MESSAGE_MERCURY_IS_UPSET = 93 — член C-enum `city_message_type`
 * (`city/message.h:119`) — сообщение «Меркурий испортился (малая порча)».
 */
const val MESSAGE_MERCURY_IS_UPSET = 93

/**
 * MESSAGE_MARS_IS_UPSET = 94 — член C-enum `city_message_type`
 * (`city/message.h:120`) — сообщение «Марс испортился (малая порча)».
 */
const val MESSAGE_MARS_IS_UPSET = 94

/**
 * MESSAGE_VENUS_IS_UPSET = 95 — член C-enum `city_message_type`
 * (`city/message.h:121`) — сообщение «Венера испортилась (малая порча)».
 */
const val MESSAGE_VENUS_IS_UPSET = 95

/**
 * MESSAGE_BLESSING_FROM_CERES = 96 — член C-enum `city_message_type`
 * (`city/message.h:122`) — сообщение «благословение Цереры».
 */
const val MESSAGE_BLESSING_FROM_CERES = 96

/**
 * MESSAGE_BLESSING_FROM_NEPTUNE = 97 — член C-enum `city_message_type`
 * (`city/message.h:123`) — сообщение «благословение Нептуна».
 */
const val MESSAGE_BLESSING_FROM_NEPTUNE = 97

/**
 * MESSAGE_BLESSING_FROM_MERCURY = 98 — член C-enum `city_message_type`
 * (`city/message.h:124`) — сообщение «благословение Меркурия».
 */
const val MESSAGE_BLESSING_FROM_MERCURY = 98

/**
 * MESSAGE_BLESSING_FROM_MARS = 99 — член C-enum `city_message_type`
 * (`city/message.h:125`) — сообщение «благословение Марса».
 */
const val MESSAGE_BLESSING_FROM_MARS = 99

/**
 * MESSAGE_BLESSING_FROM_VENUS = 100 — член C-enum `city_message_type`
 * (`city/message.h:126`) — сообщение «благословение Венеры».
 */
const val MESSAGE_BLESSING_FROM_VENUS = 100

/**
 * MESSAGE_GODS_WRATHFUL = 101 — член C-enum `city_message_type`
 * (`city/message.h:127`) — сообщение «боги в ярости (минимальное настроение богов < 10)».
 */
const val MESSAGE_GODS_WRATHFUL = 101

/**
 * MESSAGE_HEALTH_ILLNESS = 102 — член C-enum `city_message_type`
 * (`city/message.h:128`) — сообщение «болезнь (эпидемия, все больные покрыты работниками госпиталя: `people_to_kill <= 0`)».
 */
const val MESSAGE_HEALTH_ILLNESS = 102

/**
 * MESSAGE_HEALTH_DISEASE = 103 — член C-enum `city_message_type`
 * (`city/message.h:129`) — сообщение «эпидемия (больные есть, но работники госпиталя не покрывают число умирающих: `num_hospital_workers > 0`)».
 */
const val MESSAGE_HEALTH_DISEASE = 103

/**
 * MESSAGE_HEALTH_PESTILENCE = 104 — член C-enum `city_message_type`
 * (`city/message.h:130`) — сообщение «мор (умирают, работников госпиталя нет: `num_hospital_workers == 0`)».
 */
const val MESSAGE_HEALTH_PESTILENCE = 104

/**
 * MESSAGE_SPIRIT_OF_MARS = 105 — член C-enum `city_message_type`
 * (`city/message.h:131`) — сообщение «дух Марса».
 */
const val MESSAGE_SPIRIT_OF_MARS = 105

/**
 * MESSAGE_CAESAR_RESPECT_1 = 106 — член C-enum `city_message_type`
 * (`city/message.h:132`) — сообщение «уважение к Цезарю (первая волна)».
 */
const val MESSAGE_CAESAR_RESPECT_1 = 106

/**
 * MESSAGE_CAESAR_RESPECT_2 = 107 — член C-enum `city_message_type`
 * (`city/message.h:133`) — сообщение «уважение к Цезарю (вторая волна)».
 */
const val MESSAGE_CAESAR_RESPECT_2 = 107

/**
 * MESSAGE_CAESAR_RESPECT_3 = 108 — член C-enum `city_message_type`
 * (`city/message.h:134`) — сообщение «уважение к Цезарю (третья волна)».
 */
const val MESSAGE_CAESAR_RESPECT_3 = 108

/**
 * MESSAGE_WORKING_HIPPODROME = 109 — член C-enum `city_message_type`
 * (`city/message.h:135`) — сообщение «работает ипподром».
 */
const val MESSAGE_WORKING_HIPPODROME = 109

/**
 * MESSAGE_WORKING_COLOSSEUM = 110 — член C-enum `city_message_type`
 * (`city/message.h:136`) — сообщение «работает колизей».
 */
const val MESSAGE_WORKING_COLOSSEUM = 110

/**
 * MESSAGE_EMIGRATION = 111 — член C-enum `city_message_type`
 * (`city/message.h:137`) — сообщение «эмиграция».
 */
const val MESSAGE_EMIGRATION = 111

/**
 * MESSAGE_FIRED = 112 — член C-enum `city_message_type`
 * (`city/message.h:138`) — сообщение «увольнение».
 */
const val MESSAGE_FIRED = 112

/**
 * MESSAGE_ENEMY_ARMY_ATTACK = 114 — член C-enum `city_message_type`
 * (`city/message.h:139`) — сообщение «армия врага атакует».
 */
const val MESSAGE_ENEMY_ARMY_ATTACK = 114

/**
 * MESSAGE_REQUEST_CAN_COMPLY = 115 — член C-enum `city_message_type`
 * (`city/message.h:140`) — сообщение «требование можно выполнить».
 */
const val MESSAGE_REQUEST_CAN_COMPLY = 115

/**
 * MESSAGE_ROAD_TO_ROME_OBSTRUCTED = 116 — член C-enum `city_message_type`
 * (`city/message.h:141`) — сообщение «дорога в Рим восстановлена после блокировки».
 */
const val MESSAGE_ROAD_TO_ROME_OBSTRUCTED = 116

/**
 * MESSAGE_NO_WORKING_DOCK = 117 — член C-enum `city_message_type`
 * (`city/message.h:142`) — сообщение «нет работающего дока».
 */
const val MESSAGE_NO_WORKING_DOCK = 117

/**
 * MESSAGE_FISHING_BOAT_BLOCKED = 118 — член C-enum `city_message_type`
 * (`city/message.h:143`) — сообщение «рыбацкая лодка заблокирована».
 */
const val MESSAGE_FISHING_BOAT_BLOCKED = 118

/**
 * MESSAGE_TUTORIAL_HEALTH = 119 — член C-enum `city_message_type`
 * (`city/message.h:144`) — сообщение «обучение: здоровье».
 */
const val MESSAGE_TUTORIAL_HEALTH = 119

/**
 * MESSAGE_LOCAL_UPRISING_MARS = 121 — член C-enum `city_message_type`
 * (`city/message.h:145`) — сообщение «местное восстание (Марс)».
 */
const val MESSAGE_LOCAL_UPRISING_MARS = 121

// ---------------------------------------------------------------------------
// Тип (struct city_message, city/message.h:148–156)
// ---------------------------------------------------------------------------

/**
 * Сообщение города — порт struct `city_message` (`city/message.h:148–156`).
 *
 * Все поля — `var: Int = 0` (C-struct обнуляется при инициализации сценария;
 * `messageType = 0` — признак пустого слота журнала).
 *
 * **Ловушка:** экземпляры лежат в глобальном массиве
 * [MessageData.messages], и [cityMessageGet] возвращает тот же `var`-объект
 * (семантика C-указателя). `copy()` отвязывает копию от массива — мутации
 * копии через массив не видны; при необходимости мутации используйте
 * [cityMessageGet] и мутируйте результат на месте.
 *
 * @property sequence Последовательность (порядок публикации, для сортировки)
 * @property messageType Тип сообщения (`MESSAGE_*`); 0 — пустой слот
 * @property year Год публикации
 * @property month Месяц публикации
 * @property param1 Первый параметр сообщения (тип здания / последовательность
 *   вторжения)
 * @property param2 Второй параметр сообщения (grid offset / used как offset
 *   проблемной области)
 * @property isRead Флаг «прочитано»
 */
data class CityMessage(
    var sequence: Int = 0,
    var messageType: Int = 0,
    var year: Int = 0,
    var month: Int = 0,
    var param1: Int = 0,
    var param2: Int = 0,
    var isRead: Int = 0,
)

// ---------------------------------------------------------------------------
// Статическое состояние (static struct data, city/message.c:18–50)
// ---------------------------------------------------------------------------

/**
 * Статическое состояние модуля — порт static-struct `data`
 * (`city/message.c:18–50`): журнал сообщений, очередь, счётчики, задержки
 * категорий, флаги порогов населения, состояние областей проблем, скролл.
 *
 * C-`static` → `private object`: доступ к состоянию только через API модуля.
 */
private object MessageData {
    /**
     * Журнал сообщений (`city_message messages[MAX_MESSAGES]`,
     * `message.c:19`) — 1000 слотов; пустой слот — `messageType = 0`.
     */
    val messages: Array<CityMessage> = Array(MAX_MESSAGES) { CityMessage() }

    /**
     * Очередь сообщений на показ (`int queue[20]`, `message.c:21`) — C
     * объявляет массив литералом `20`, не `MAX_QUEUE` (значение то же).
     */
    val queue: IntArray = IntArray(MAX_QUEUE)

    /**
     * Задержка между последовательными сообщениями (`message.c:22`) —
     * декрементится в [cityMessageProcessQueue].
     */
    var consecutiveMessageDelay: Int = 0

    /**
     * Следующая последовательность (`message.c:24`).
     */
    var nextMessageSequence: Int = 0

    /**
     * Всего сообщений в журнале (`message.c:25`).
     */
    var totalMessages: Int = 0

    /**
     * Идентификатор текущего сообщения (`message.c:26`).
     */
    var currentMessageId: Int = 0

    /**
     * Флаги показанных порогов населения — порт вложенной struct
     * `population_shown` (`message.c:28–38`).
     */
    class PopulationShown {
        var pop500: Int = 0
        var pop1000: Int = 0
        var pop2000: Int = 0
        var pop3000: Int = 0
        var pop5000: Int = 0
        var pop10000: Int = 0
        var pop15000: Int = 0
        var pop20000: Int = 0
        var pop25000: Int = 0
    }

    /**
     * Показанные пороги населения (`message.c:28–38`).
     */
    val populationShown: PopulationShown = PopulationShown()

    /**
     * Счётчики сообщений по категориям (`message_count[MAX_MESSAGE_CATEGORIES]`,
     * `message.c:40`).
     */
    val messageCount: IntArray = IntArray(MAX_MESSAGE_CATEGORIES)

    /**
     * Задержки сообщений по категориям (`message_delay[MAX_MESSAGE_CATEGORIES]`,
     * `message.c:41`).
     */
    val messageDelay: IntArray = IntArray(MAX_MESSAGE_CATEGORIES)

    /**
     * Время последнего звука по категориям (`last_sound_time[MESSAGE_CAT_RIOT_COLLAPSE+1]`,
     * `message.c:43`) — размер 4, а категории доходят до 11: в C при
     * категориях > 3 это выход за границы (UB); фактически вызывают только
     * категории FIRE (1) и COLLAPSE (2) из `building/maintenance.c`.
     * Отличие: Kotlin-`IntArray` бросит исключение вместо UB.
     */
    val lastSoundTime: IntArray = IntArray(MESSAGE_CAT_RIOT_COLLAPSE + 1)

    /**
     * Число областей проблем (`message.c:45`).
     */
    var problemCount: Int = 0

    /**
     * Индекс текущей области проблем (ротация при кликах, `message.c:46`).
     */
    var problemIndex: Int = 0

    /**
     * Время последнего клика по области проблем (`message.c:47`) — окно кликов
     * 3000 мс в [cityMessageNextProblemAreaGridOffset].
     */
    var problemLastClickTime: Int = 0

    /**
     * Позиция скролла журнала (`message.c:49`).
     */
    var scrollPosition: Int = 0
}

/**
 * Флаг «воспроизводить звук» (`should_play_sound`, `city/message.c:52`) —
 * C-`static`-скаляр → файловый `private var`. Обнуляется
 * [cityMessageDisableSoundForNextMessage], сбрасывается в 1 после любой ветви
 * публикации в [cityMessagePost].
 */
private var shouldPlaySound = 1

// ---------------------------------------------------------------------------
// Функции (порядок city/message.c:54–579)
// ---------------------------------------------------------------------------

/**
 * Инициализирует состояние сообщений сценария (`city_message_init_scenario`).
 *
 * Полный сброс: журнал (все `messageType = 0`), очередь, задержки и счётчики
 * категорий, флаги порогов населения, `last_sound_time`; затем вызывает
 * [cityMessageInitProblemAreas] (`city/message.c:54–88`).
 */
fun cityMessageInitScenario() {
    for (i in 0 until MAX_MESSAGES) {
        MessageData.messages[i].messageType = 0
    }
    for (i in 0 until MAX_QUEUE) {
        MessageData.queue[i] = 0
    }
    MessageData.consecutiveMessageDelay = 0

    MessageData.nextMessageSequence = 0
    MessageData.totalMessages = 0
    MessageData.currentMessageId = 0

    for (i in 0 until MAX_MESSAGE_CATEGORIES) {
        MessageData.messageCount[i] = 0
        MessageData.messageDelay[i] = 0
    }
    // population
    val shown = MessageData.populationShown
    shown.pop500 = 0
    shown.pop1000 = 0
    shown.pop2000 = 0
    shown.pop3000 = 0
    shown.pop5000 = 0
    shown.pop10000 = 0
    shown.pop15000 = 0
    shown.pop20000 = 0
    shown.pop25000 = 0

    for (i in 0..MESSAGE_CAT_RIOT_COLLAPSE) {
        MessageData.lastSoundTime[i] = 0
    }

    cityMessageInitProblemAreas()
}

/**
 * Инициализирует состояние областей проблем (`city_message_init_problem_areas`).
 *
 * Сбрасывает `problem_count`, `problem_index` и запоминает текущее время
 * (`city/message.c:90–95`).
 */
fun cityMessageInitProblemAreas() {
    MessageData.problemCount = 0
    MessageData.problemIndex = 0
    MessageData.problemLastClickTime = timeGetMillis()
}

/**
 * Возвращает идентификатор нового сообщения (`new_message_id`) — static-хелпер.
 *
 * Первый слот журнала с `message_type = 0` (`city/message.c:97–105`).
 *
 * @return Идентификатор свободного слота или −1, если журнал полон
 */
private fun newMessageId(): Int {
    for (i in 0 until MAX_MESSAGES) {
        if (MessageData.messages[i].messageType == 0) {
            return i
        }
    }
    return -1
}

/**
 * Проверяет наличие видео у сообщения (`has_video`) — static-хелпер.
 *
 * `city/message.c:107–116`: берёт `lang_get_message(text_id)`; если
 * `video.text` — NULL, возвращает 0, иначе конвертирует имя видео-файла через
 * `encoding_to_utf8` в буфер `FILE_NAME_MAX` и проверяет `file_exists(...,
 * MAY_BE_LOCALIZED)`.
 *
 * @param textId Идентификатор текста сообщения
 * @return 1, если у сообщения есть видео-файл
 */
private fun hasVideo(textId: Int): Int {
    val msg = langGetMessage(textId)
    if (msg.video.text == null) {
        return 0
    }
    val videoFile = ByteArray(FILE_NAME_MAX)
    encodingToUtf8(msg.video.text!!, videoFile, FILE_NAME_MAX, false)
    return fileExists(videoFile, MAY_BE_LOCALIZED)
}

/**
 * Ставит сообщение в очередь на показ (`enqueue_message`) — static-хелпер.
 *
 * Первый пустой слот очереди (`city/message.c:118–126`); при полной очереди
 * сообщение теряется (как в C).
 *
 * @param sequence Последовательность сообщения
 */
private fun enqueueMessage(sequence: Int) {
    for (i in 0 until MAX_QUEUE) {
        if (MessageData.queue[i] == 0) {
            MessageData.queue[i] = sequence
            break
        }
    }
}

/**
 * Воспроизводит звук сообщения (`play_sound`) — static-хелпер.
 *
 * `city/message.c:128–135`: при `urgent == 1` lang-сообщения —
 * `SOUND_EFFECT_FANFARE_URGENT`, иначе `SOUND_EFFECT_FANFARE`.
 *
 * @param textId Идентификатор текста сообщения
 */
private fun playSound(textId: Int) {
    if (langGetMessage(textId).urgent == 1) {
        soundEffectPlay(SOUND_EFFECT_FANFARE_URGENT)
    } else {
        soundEffectPlay(SOUND_EFFECT_FANFARE)
    }
}

/**
 * Показывает всплывающее окно сообщения (`show_message_popup`) — static-хелпер.
 *
 * `city/message.c:137–149`: выставляет `consecutive_message_delay = 5`,
 * помечает сообщение прочитанным, при отсутствии видео воспроизводит звук и
 * показывает диалог сообщения города
 * (`window_message_dialog_show_city_message(text_id, year, month, param1,
 * param2, advisor, 1)`).
 *
 * @param messageId Идентификатор сообщения
 */
private fun showMessagePopup(messageId: Int) {
    val msg = MessageData.messages[messageId]
    MessageData.consecutiveMessageDelay = 5
    msg.isRead = 1
    val textId = cityMessageGetTextId(msg.messageType)
    if (hasVideo(textId) == 0) {
        playSound(textId)
    }
    windowMessageDialogShowCityMessage(
        textId,
        msg.year, msg.month, msg.param1, msg.param2,
        cityMessageGetAdvisor(msg.messageType), 1,
    )
}

/**
 * Отключает звук следующего сообщения (`city_message_disable_sound_for_next_message`).
 *
 * Обнуляет [shouldPlaySound] (`city/message.c:151–154`).
 */
fun cityMessageDisableSoundForNextMessage() {
    shouldPlaySound = 0
}

/**
 * Применяет звуковой интервал категории сообщений
 * (`city_message_apply_sound_interval`).
 *
 * `city/message.c:156–164`: если с последнего звука категории прошло ≤ 15000
 * мс — отключает звук следующего сообщения ([cityMessageDisableSoundForNextMessage]),
 * иначе запоминает время в `last_sound_time[category]`.
 *
 * C-quirk: массив `last_sound_time` размером 4 (`MESSAGE_CAT_RIOT_COLLAPSE+1`),
 * а [category] может быть до 11 — в C при категориях > 3 это выход за границы
 * (UB); фактически вызывают только категории FIRE (1) и COLLAPSE (2) из
 * `building/maintenance.c`. В Kotlin при категориях > 3 будет
 * `ArrayIndexOutOfBoundsException` вместо UB.
 *
 * @param category Категория сообщения (`MESSAGE_CAT_*`)
 */
fun cityMessageApplySoundInterval(category: Int) {
    val now = timeGetMillis()
    if (now - MessageData.lastSoundTime[category] <= 15000) {
        cityMessageDisableSoundForNextMessage()
    } else {
        MessageData.lastSoundTime[category] = now
    }
}

/**
 * Публикует сообщение в журнал города (`city_message_post`).
 *
 * `city/message.c:166–199`: выделяет id через [newMessageId] (−1 → возврат),
 * увеличивает `total_messages`, записывает тип, год, месяц, параметры и
 * последовательность; при lang-типе DISASTER/INVASION выставляет
 * `problem_count = 1` и инвалидирует окно; затем ветвление: popup (если
 * `use_popup` и открыто окно города) / очередь (если `use_popup`) / звук
 * (если [shouldPlaySound]); после любой ветви `should_play_sound = 1`.
 *
 * @param usePopup Показывать ли всплывающее окно (1) или только журнал (0)
 * @param messageType Тип сообщения (`MESSAGE_*`)
 * @param param1 Первый параметр сообщения
 * @param param2 Второй параметр сообщения
 */
fun cityMessagePost(usePopup: Int, messageType: Int, param1: Int, param2: Int) {
    val id = newMessageId()
    if (id < 0) {
        return
    }
    MessageData.totalMessages++
    MessageData.currentMessageId = id

    val msg = MessageData.messages[id]
    msg.messageType = messageType
    msg.isRead = 0
    msg.year = gameTimeYear()
    msg.month = gameTimeMonth()
    msg.param1 = param1
    msg.param2 = param2
    msg.sequence = MessageData.nextMessageSequence++

    val textId = cityMessageGetTextId(messageType)
    val langMsgType = langGetMessage(textId).messageType
    if (langMsgType == LangMessageType.DISASTER || langMsgType == LangMessageType.INVASION) {
        MessageData.problemCount = 1
        windowInvalidate()
    }
    if (usePopup != 0 && windowIs(WINDOW_CITY) != 0) {
        showMessagePopup(id)
    } else if (usePopup != 0) {
        // add to queue to be processed when player returns to city
        enqueueMessage(msg.sequence)
    } else if (shouldPlaySound != 0) {
        playSound(textId)
    }
    shouldPlaySound = 1
}

/**
 * Публикует сообщение с задержкой всплывающего окна
 * (`city_message_post_with_popup_delay`).
 *
 * `city/message.c:201–210`: при `message_delay[category] <= 0` выставляет
 * `use_popup = 1` и задержку категории в 12 тиков, иначе публикует без
 * всплывающего окна; затем увеличивает счётчик сообщений категории.
 *
 * @param category Категория сообщения (`MESSAGE_CAT_*`)
 * @param messageType Тип сообщения (`MESSAGE_*`)
 * @param param1 Первый параметр сообщения (тип здания)
 * @param param2 Второй параметр сообщения (grid offset здания); C-параметр
 *   `short param2` → `Int`
 */
fun cityMessagePostWithPopupDelay(category: Int, messageType: Int, param1: Int, param2: Int) {
    var usePopup = 0
    if (MessageData.messageDelay[category] <= 0) {
        usePopup = 1
        MessageData.messageDelay[category] = 12
    }
    cityMessagePost(usePopup, messageType, param1, param2)
    MessageData.messageCount[category]++
}

/**
 * Публикует сообщение с задержкой по категории
 * (`city_message_post_with_message_delay`).
 *
 * `city/message.c:212–229`: для категорий `MESSAGE_CAT_FISHING_BLOCKED` /
 * `MESSAGE_CAT_NO_WORKING_DOCK` задержка хранится в `message_count` с ручным
 * отсчётом (при `> 0` — decrement без публикации), остальные категории —
 * через `message_delay` (при `<= 0` — установка задержки и публикация).
 *
 * Баг оригинала (комментарий C-исходника «bug in the original game»): задержки
 * «fishing blocked» и «no working dock» хранятся в `message_count` с ручным
 * отсчётом — перенесён дословно.
 *
 * @param category Категория сообщения (`MESSAGE_CAT_*`)
 * @param usePopup Флаг всплывающего окна
 * @param messageType Тип сообщения (`MESSAGE_*`)
 * @param delay Задержка публикации в тиках
 */
fun cityMessagePostWithMessageDelay(category: Int, usePopup: Int, messageType: Int, delay: Int) {
    if (category == MESSAGE_CAT_FISHING_BLOCKED || category == MESSAGE_CAT_NO_WORKING_DOCK) {
        // bug in the original game: delays for 'fishing blocked' and 'no working dock'
        // are stored in message_count with manual countdown
        if (MessageData.messageCount[category] > 0) {
            MessageData.messageCount[category]--
        } else {
            MessageData.messageCount[category] = delay
            cityMessagePost(usePopup, messageType, 0, 0)
        }
    } else {
        if (MessageData.messageDelay[category] <= 0) {
            MessageData.messageDelay[category] = delay
            cityMessagePost(usePopup, messageType, 0, 0)
        }
    }
}

/**
 * Обрабатывает очередь сообщений на показ (`city_message_process_queue`).
 *
 * `city/message.c:231–261`: при `consecutive_message_delay > 0` — только
 * decrement и возврат; иначе берёт первый ненулевой слот очереди (слот
 * обнулён), находит сообщение по sequence и показывает через
 * [showMessagePopup].
 *
 * C-quirk'и (перенесены дословно): поиск по sequence идёт циклом `i < 999`
 * (не `MAX_MESSAGES`), и пустой слот (`message_type = 0`) прерывает поиск
 * ранним `return` (не `break`) — сообщение за пустым слотом не находится.
 */
fun cityMessageProcessQueue() {
    if (MessageData.consecutiveMessageDelay > 0) {
        MessageData.consecutiveMessageDelay--
        return
    }
    var sequence = 0
    for (i in 0 until MAX_QUEUE) {
        if (MessageData.queue[i] != 0) {
            sequence = MessageData.queue[i]
            MessageData.queue[i] = 0
            break
        }
    }
    if (sequence == 0) {
        return
    }
    var messageId = -1
    for (i in 0 until 999) {
        if (MessageData.messages[i].messageType == 0) {
            return
        }
        if (MessageData.messages[i].sequence == sequence) {
            messageId = i
            break
        }
    }
    if (messageId >= 0) {
        showMessagePopup(messageId)
    }
}

/**
 * Сортирует и компактизирует журнал сообщений (`city_message_sort_and_compact`).
 *
 * `city/message.c:263–290`: пузырьковая сортировка
 * `MAX_MESSAGES × (MAX_MESSAGES − 1)` итераций — сообщения упорядочиваются по
 * убыванию `sequence`, пустые слоты (`message_type = 0`) опускаются вниз;
 * затем пересчёт `total_messages` по числу занятых слотов.
 *
 * «Оптимизация» до `sortedWith` не делается — границы и порядок C сохранены.
 * Отличие: C меняет местами struct-копии, Kotlin — ссылки на элементы
 * массива (семантика эквивалентна: элементы accessed только через массив).
 */
fun cityMessageSortAndCompact() {
    for (i in 0 until MAX_MESSAGES) {
        for (a in 0 until MAX_MESSAGES - 1) {
            var swap = 0
            if (MessageData.messages[a].messageType != 0) {
                if (MessageData.messages[a].sequence < MessageData.messages[a + 1].sequence) {
                    if (MessageData.messages[a + 1].messageType != 0) {
                        swap = 1
                    }
                }
            } else if (MessageData.messages[a + 1].messageType != 0) {
                swap = 1
            }
            if (swap != 0) {
                val tmpMessage = MessageData.messages[a]
                MessageData.messages[a] = MessageData.messages[a + 1]
                MessageData.messages[a + 1] = tmpMessage
            }
        }
    }
    MessageData.totalMessages = 0
    for (i in 0 until MAX_MESSAGES) {
        if (MessageData.messages[i].messageType != 0) {
            MessageData.totalMessages++
        }
    }
}

/**
 * Возвращает text id сообщения по его типу (`city_message_get_text_id`).
 *
 * `city/message.c:292–299`: при `message_type > 50` — `+ 199`, иначе `+ 99`
 * (перенесено дословно).
 *
 * @param messageType Тип сообщения (`MESSAGE_*`)
 * @return Идентификатор текста (для `lang_get_message`)
 */
fun cityMessageGetTextId(messageType: Int): Int {
    if (messageType > 50) {
        return messageType + 199
    } else {
        return messageType + 99
    }
}

/**
 * Возвращает советника сообщения по его типу (`city_message_get_advisor`).
 *
 * `city/message.c:301–346`: switch по 27 типам сообщений — группы MILITARY
 * (7 типов), IMPERIAL (9), LABOR (4), POPULATION (2), HEALTH (3), RELIGION
 * (2), иначе NONE.
 *
 * @param messageType Тип сообщения (`MESSAGE_*`)
 * @return Советник сообщения (`MESSAGE_ADVISOR_*`)
 */
fun cityMessageGetAdvisor(messageType: Int): Int {
    return when (messageType) {
        MESSAGE_LOCAL_UPRISING,
        MESSAGE_BARBARIAN_ATTACK,
        MESSAGE_CAESAR_ARMY_ATTACK,
        MESSAGE_ENEMY_ARMY_ATTACK,
        MESSAGE_DISTANT_BATTLE,
        MESSAGE_ENEMIES_CLOSING,
        MESSAGE_ENEMIES_AT_THE_DOOR,
        -> MESSAGE_ADVISOR_MILITARY

        MESSAGE_CAESAR_REQUESTS_GOODS,
        MESSAGE_CAESAR_REQUESTS_MONEY,
        MESSAGE_CAESAR_REQUESTS_ARMY,
        MESSAGE_REQUEST_REMINDER,
        MESSAGE_REQUEST_RECEIVED,
        MESSAGE_REQUEST_REFUSED,
        MESSAGE_REQUEST_REFUSED_OVERDUE,
        MESSAGE_REQUEST_RECEIVED_LATE,
        MESSAGE_REQUEST_CAN_COMPLY,
        -> MESSAGE_ADVISOR_IMPERIAL

        MESSAGE_UNEMPLOYMENT,
        MESSAGE_WORKERS_NEEDED,
        MESSAGE_ROME_LOWERS_WAGES,
        MESSAGE_ROME_RAISES_WAGES,
        -> MESSAGE_ADVISOR_LABOR

        MESSAGE_NOT_ENOUGH_FOOD,
        MESSAGE_FOOD_NOT_DELIVERED,
        -> MESSAGE_ADVISOR_POPULATION

        MESSAGE_HEALTH_ILLNESS,
        MESSAGE_HEALTH_DISEASE,
        MESSAGE_HEALTH_PESTILENCE,
        -> MESSAGE_ADVISOR_HEALTH

        MESSAGE_GODS_UNHAPPY,
        MESSAGE_GODS_WRATHFUL,
        -> MESSAGE_ADVISOR_RELIGION

        else -> MESSAGE_ADVISOR_NONE
    }
}

/**
 * Обнуляет счётчик сообщений категории (`city_message_reset_category_count`).
 *
 * @param category Категория сообщения (`MESSAGE_CAT_*`)
 */
fun cityMessageResetCategoryCount(category: Int) {
    MessageData.messageCount[category] = 0
}

/**
 * Увеличивает счётчик сообщений категории (`city_message_increase_category_count`).
 *
 * @param category Категория сообщения (`MESSAGE_CAT_*`)
 */
fun cityMessageIncreaseCategoryCount(category: Int) {
    MessageData.messageCount[category]++
}

/**
 * Возвращает счётчик сообщений категории (`city_message_get_category_count`).
 *
 * @param category Категория сообщения (`MESSAGE_CAT_*`)
 * @return Значение `message_count[category]`
 */
fun cityMessageGetCategoryCount(category: Int): Int {
    return MessageData.messageCount[category]
}

/**
 * Уменьшает задержки всех категорий на 1 (`city_message_decrease_delays`).
 *
 * `city/message.c:363–370`: каждый `message_delay[i] > 0` уменьшен на 1;
 * нулевые не уходят в отрицательные.
 */
fun cityMessageDecreaseDelays() {
    for (i in 0 until MAX_MESSAGE_CATEGORIES) {
        if (MessageData.messageDelay[i] > 0) {
            MessageData.messageDelay[i]--
        }
    }
}

/**
 * Отмечает показ сообщения о населении (`city_message_mark_population_shown`).
 *
 * `city/message.c:372–392`: выбирает поле флага порога
 * (`population_shown.pop500` … `pop25000`) по значению [population] (500,
 * 1000, 2000, 3000, 5000, 10000, 15000, 20000, 25000; иначе возврат 0) и,
 * если флаг ещё не выставлен, выставляет его и возвращает 1; иначе 0.
 *
 * Отличие: C использует указатель `int *field` на поле флага; Kotlin-порт
 * выбирает поле двумя `when` (та же семантика).
 *
 * @param population Порог населения (500..25000)
 * @return 1, если сообщение ещё не показывалось; иначе 0
 */
fun cityMessageMarkPopulationShown(population: Int): Int {
    val shown = MessageData.populationShown
    val current = when (population) {
        500 -> shown.pop500
        1000 -> shown.pop1000
        2000 -> shown.pop2000
        3000 -> shown.pop3000
        5000 -> shown.pop5000
        10000 -> shown.pop10000
        15000 -> shown.pop15000
        20000 -> shown.pop20000
        25000 -> shown.pop25000
        else -> return 0
    }
    if (current == 0) {
        when (population) {
            500 -> shown.pop500 = 1
            1000 -> shown.pop1000 = 1
            2000 -> shown.pop2000 = 1
            3000 -> shown.pop3000 = 1
            5000 -> shown.pop5000 = 1
            10000 -> shown.pop10000 = 1
            15000 -> shown.pop15000 = 1
            20000 -> shown.pop20000 = 1
            25000 -> shown.pop25000 = 1
        }
        return 1
    }
    return 0
}

/**
 * Возвращает сообщение по идентификатору (`city_message_get`).
 *
 * `city/message.c:394–397`: C возвращает `const city_message *` — указатель
 * на элемент глобального массива; Kotlin-порт возвращает тот же `var`-объект
 * [MessageData.messages] — мутации результата видны через массив.
 *
 * @param messageId Идентификатор сообщения
 * @return Сообщение (тот же экземпляр, что в массиве)
 */
fun cityMessageGet(messageId: Int): CityMessage {
    return MessageData.messages[messageId]
}

/**
 * Устанавливает текущее сообщение (`city_message_set_current`).
 *
 * `city/message.c:399–402`: C возвращает присвоенное значение
 * (`return data.current_message_id = message_id`); Kotlin-порт возвращает
 * [messageId] после записи.
 *
 * @param messageId Идентификатор сообщения
 * @return Присвоенное значение [messageId]
 */
fun cityMessageSetCurrent(messageId: Int): Int {
    MessageData.currentMessageId = messageId
    return messageId
}

/**
 * Помечает сообщение прочитанным (`city_message_mark_read`).
 *
 * @param messageId Идентификатор сообщения
 */
fun cityMessageMarkRead(messageId: Int) {
    MessageData.messages[messageId].isRead = 1
}

/**
 * Удаляет сообщение (`city_message_delete`).
 *
 * `city/message.c:409–413`: обнуляет `message_type` слота и вызывает
 * [cityMessageSortAndCompact] (сортировка + компактизация).
 *
 * @param messageId Идентификатор сообщения
 */
fun cityMessageDelete(messageId: Int) {
    MessageData.messages[messageId].messageType = 0
    cityMessageSortAndCompact()
}

/**
 * Возвращает число сообщений в журнале (`city_message_count`).
 *
 * @return `total_messages`
 */
fun cityMessageCount(): Int {
    return MessageData.totalMessages
}

/**
 * Возвращает число областей проблем (`city_message_problem_area_count`).
 *
 * @return `problem_count`
 */
fun cityMessageProblemAreaCount(): Int {
    return MessageData.problemCount
}

/**
 * Проверяет, есть ли у сообщения область проблем
 * (`has_problem_area`) — static-хелпер.
 *
 * `city/message.c:425–441`: DISASTER — всегда 1; INVASION — 1, если
 * `formation_grid_offset_for_invasion(param1)` найден, иначе проверка
 * «следующий месяц» (формации ещё не обновлены, вторжение всегда начинается
 * в конце месяца): `(month + 1) % 12 == game_time_month() && year + (month +
 * 1) / 12 == game_time_year()`; иначе 0.
 *
 * @param msg Сообщение
 * @param langMsgType Lang-тип сообщения
 * @return 1, если сообщение — область проблем
 */
private fun hasProblemArea(msg: CityMessage, langMsgType: LangMessageType): Int {
    if (langMsgType == LangMessageType.DISASTER) {
        return 1
    }
    if (langMsgType == LangMessageType.INVASION) {
        if (formationGridOffsetForInvasion(msg.param1) != 0) {
            return 1
        }
        // Formations have not been updated yet because the invasion just started.
        // Invasions always start at the end of the month: return true when we're in
        // the next month
        return if ((msg.month + 1) % 12 == gameTimeMonth() &&
            msg.year + (msg.month + 1) / 12 == gameTimeYear()
        ) 1 else 0
    }
    return 0
}

/**
 * Возвращает grid offset следующей области проблем
 * (`city_message_next_problem_area_grid_offset`).
 *
 * `city/message.c:443–494`: сбрасывает `problem_index`, если с последнего
 * клика прошло > 3000 мс; пересчитывает `problem_count` по сообщениям года
 * ≥ `game_time_year() − 1` (цикл `i < 999` — C-quirk); ротирует
 * `problem_index` при повторных кликах и возвращает `param2` найденной
 * области (для INVASION — grid offset формации вторжения, если найден).
 *
 * C-quirk'и (перенесены дословно): оба цикла — `i < 999` (не `MAX_MESSAGES`);
 * окно кликов 3000 мс.
 *
 * @return Grid offset области проблем или 0
 */
fun cityMessageNextProblemAreaGridOffset(): Int {
    val now = timeGetMillis()
    if (now - MessageData.problemLastClickTime > 3000) {
        MessageData.problemIndex = 0
    }
    MessageData.problemLastClickTime = now

    cityMessageSortAndCompact()
    MessageData.problemCount = 0
    for (i in 0 until 999) {
        val msg = MessageData.messages[i]
        if (msg.messageType != 0 && msg.year >= gameTimeYear() - 1) {
            val langMsg = langGetMessage(cityMessageGetTextId(msg.messageType))
            val langMsgType = langMsg.messageType
            if (hasProblemArea(msg, langMsgType) != 0) {
                MessageData.problemCount++
            }
        }
    }
    if (MessageData.problemCount <= 0) {
        MessageData.problemIndex = 0
        return 0
    }
    if (MessageData.problemIndex >= MessageData.problemCount) {
        MessageData.problemIndex = 0
    }
    var index = 0
    val currentYear = gameTimeYear()
    for (i in 0 until 999) {
        val msg = MessageData.messages[i]
        if (msg.messageType != 0 && msg.year >= currentYear - 1) {
            val textId = cityMessageGetTextId(msg.messageType)
            val langMsgType = langGetMessage(textId).messageType
            if (hasProblemArea(msg, langMsgType) != 0) {
                index++
                if (MessageData.problemIndex < index) {
                    MessageData.problemIndex++
                    var gridOffset = msg.param2
                    if (langMsgType == LangMessageType.INVASION) {
                        val formationGridOffset = formationGridOffsetForInvasion(msg.param1)
                        if (formationGridOffset != 0) {
                            gridOffset = formationGridOffset
                        }
                    }
                    return gridOffset
                }
            }
        }
    }
    return 0
}

/**
 * Сбрасывает позицию скролла журнала (`city_message_clear_scroll`).
 */
fun cityMessageClearScroll() {
    MessageData.scrollPosition = 0
}

/**
 * Возвращает позицию скролла журнала (`city_message_scroll_position`).
 *
 * @return `scroll_position`
 */
fun cityMessageScrollPosition(): Int {
    return MessageData.scrollPosition
}

/**
 * Устанавливает позицию скролла журнала (`city_message_set_scroll_position`).
 *
 * @param scrollPosition Позиция скролла
 */
fun cityMessageSetScrollPosition(scrollPosition: Int) {
    MessageData.scrollPosition = scrollPosition
}

/**
 * Сохраняет состояние сообщений в буферы (`city_message_save_state`).
 *
 * `city/message.c:511–544`: раскладка на сообщение — 16 байт: i32 param1,
 * i16 year, i16 param2, i16 message_type, i16 sequence, u8 is_read, u8 month,
 * i16 padding; затем extra (3 × i32: sequence, total, current id), counts и
 * delays (20 × i32 каждый), population (u8-заглушка + 9 флагов порогов).
 *
 * Дефект Buffer-заглушки: `checkSize` в `core/Buffer.kt` затеняет свойство
 * `size` — многострочный обмен не заработает до переноса `core/buffer.c`
 * (раскладка пишется, но не сохраняется).
 *
 * @param messages Буфер сообщений
 * @param extra Буфер дополнительных счётчиков
 * @param counts Буфер счётчиков категорий
 * @param delays Буфер задержек категорий
 * @param population Буфер флагов порогов населения
 */
fun cityMessageSaveState(messages: Buffer, extra: Buffer, counts: Buffer, delays: Buffer, population: Buffer) {
    for (i in 0 until MAX_MESSAGES) {
        val msg = MessageData.messages[i]
        messages.writeI32(msg.param1)
        messages.writeI16(msg.year)
        messages.writeI16(msg.param2)
        messages.writeI16(msg.messageType)
        messages.writeI16(msg.sequence)
        messages.writeU8(msg.isRead)
        messages.writeU8(msg.month)
        messages.writeI16(0)
    }

    extra.writeI32(MessageData.nextMessageSequence)
    extra.writeI32(MessageData.totalMessages)
    extra.writeI32(MessageData.currentMessageId)

    for (i in 0 until MAX_MESSAGE_CATEGORIES) {
        counts.writeI32(MessageData.messageCount[i])
        delays.writeI32(MessageData.messageDelay[i])
    }
    // population
    population.writeU8(0)
    population.writeU8(MessageData.populationShown.pop500)
    population.writeU8(MessageData.populationShown.pop1000)
    population.writeU8(MessageData.populationShown.pop2000)
    population.writeU8(MessageData.populationShown.pop3000)
    population.writeU8(MessageData.populationShown.pop5000)
    population.writeU8(MessageData.populationShown.pop10000)
    population.writeU8(MessageData.populationShown.pop15000)
    population.writeU8(MessageData.populationShown.pop20000)
    population.writeU8(MessageData.populationShown.pop25000)
}

/**
 * Загружает состояние сообщений из буферов (`city_message_load_state`).
 *
 * `city/message.c:546–579`: зеркало [cityMessageSaveState] — на сообщение
 * i32 param1, i16 year, i16 param2, i16 message_type, i16 sequence, u8
 * is_read, u8 month, `buffer_skip(2)` (padding); затем extra (3 × i32),
 * counts/delays (20 × i32), population (`buffer_skip(1)` + 9 флагов).
 *
 * Дефект Buffer-заглушки: см. [cityMessageSaveState].
 *
 * @param messages Буфер сообщений
 * @param extra Буфер дополнительных счётчиков
 * @param counts Буфер счётчиков категорий
 * @param delays Буфер задержек категорий
 * @param population Буфер флагов порогов населения
 */
fun cityMessageLoadState(messages: Buffer, extra: Buffer, counts: Buffer, delays: Buffer, population: Buffer) {
    for (i in 0 until MAX_MESSAGES) {
        val msg = MessageData.messages[i]
        msg.param1 = messages.readI32()
        msg.year = messages.readI16()
        msg.param2 = messages.readI16()
        msg.messageType = messages.readI16()
        msg.sequence = messages.readI16()
        msg.isRead = messages.readU8()
        msg.month = messages.readU8()
        messages.skip(2)
    }

    MessageData.nextMessageSequence = extra.readI32()
    MessageData.totalMessages = extra.readI32()
    MessageData.currentMessageId = extra.readI32()

    for (i in 0 until MAX_MESSAGE_CATEGORIES) {
        MessageData.messageCount[i] = counts.readI32()
        MessageData.messageDelay[i] = delays.readI32()
    }
    // population
    population.skip(1)
    MessageData.populationShown.pop500 = population.readU8()
    MessageData.populationShown.pop1000 = population.readU8()
    MessageData.populationShown.pop2000 = population.readU8()
    MessageData.populationShown.pop3000 = population.readU8()
    MessageData.populationShown.pop5000 = population.readU8()
    MessageData.populationShown.pop10000 = population.readU8()
    MessageData.populationShown.pop15000 = population.readU8()
    MessageData.populationShown.pop20000 = population.readU8()
    MessageData.populationShown.pop25000 = population.readU8()
}

