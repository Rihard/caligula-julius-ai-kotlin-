package com.bsl90.exp.julius.city

import com.bsl90.exp.julius.building.RESOURCE_MAX
import com.bsl90.exp.julius.building.buildingCountIndustryTotal
import com.bsl90.exp.julius.empire.empireCityCountWineSources
import com.bsl90.exp.julius.empire.empireCityGenerateTrader
import com.bsl90.exp.julius.game.RESOURCE_MIN

/**
 * Морская и сухопутная торговля города — порт `city/trade.c` (+ `city/trade.h`).
 *
 * Модуль владеет торговыми путями города в подструктуре `city_data.trade`
 * ([CityDataTrade]): суточный пересчёт путей и сортов вина
 * ([cityTradeUpdate]), счётчики сухопутных/морских путей (add/has),
 * длительности проблем торговли (start/has), циклический выбор ресурсов
 * импорта/экспорта караваном и докером (current/next). Состояние вина —
 * в `city_data.resource.wine_types_available` ([CityDataResource]).
 *
 * C-потребители (`figuretype/trader.c`, `figuretype/docker.c`, `city/gods.c`,
 * `empire/city.c`, `game/tick.c`, `scenario/random_event.c`) не перенесены;
 * Kotlin-потребитель — `city/Gods.kt` (приватный `performLargeCurse` —
 * [cityTradeStartSeaTradeProblems]).
 */

/**
 * Суточный пересчёт торговли (`city_trade_update`).
 *
 * Порт `trade.c:8–29`: сброс счётчиков морских и сухопутных путей; пересчёт
 * доступных сортов вина — 1 при наличии завода вина
 * (`building_count_industry_total(RESOURCE_WINE) > 0`), плюс источники вина
 * империи ([empireCityCountWineSources] — **заглушка**) при статусе импорта
 * вина; дословный декремент длительностей проблем сухопутной/морской
 * торговли (при `> 0`, иначе явный сброс в 0 — C-структура `else` сохранена);
 * запуск торговца империи ([empireCityGenerateTrader] — **заглушка**).
 */
fun cityTradeUpdate() {
    cityData.trade.numSeaRoutes = 0
    cityData.trade.numLandRoutes = 0
    // Wine types
    cityData.resource.wineTypesAvailable =
        if (buildingCountIndustryTotal(ResourceType.WINE.value) > 0) 1 else 0
    if (cityData.resource.tradeStatus[ResourceType.WINE.value] == TRADE_STATUS_IMPORT) {
        cityData.resource.wineTypesAvailable += empireCityCountWineSources()
    }
    // Update trade problems
    if (cityData.trade.landTradeProblemDuration > 0) {
        cityData.trade.landTradeProblemDuration--
    } else {
        cityData.trade.landTradeProblemDuration = 0
    }
    if (cityData.trade.seaTradeProblemDuration > 0) {
        cityData.trade.seaTradeProblemDuration--
    } else {
        cityData.trade.seaTradeProblemDuration = 0
    }
    empireCityGenerateTrader()
}

/**
 * Добавляет сухопутный торговый путь (`city_trade_add_land_trade_route`).
 *
 * Порт `trade.c:31–34`: инкремент `city_data.trade.num_land_routes`.
 */
fun cityTradeAddLandTradeRoute() {
    cityData.trade.numLandRoutes++
}

/**
 * Добавляет морской торговый путь (`city_trade_add_sea_trade_route`).
 *
 * Порт `trade.c:36–39`: инкремент `city_data.trade.num_sea_routes`.
 */
fun cityTradeAddSeaTradeRoute() {
    cityData.trade.numSeaRoutes++
}

/**
 * Есть ли сухопутный торговый путь (`city_trade_has_land_trade_route`).
 *
 * Порт `trade.c:41–44`.
 *
 * @return 1 — есть сухопутный путь (`num_land_routes > 0`); 0 — нет
 */
fun cityTradeHasLandTradeRoute(): Int =
    if (cityData.trade.numLandRoutes > 0) 1 else 0

/**
 * Есть ли морской торговый путь (`city_trade_has_sea_trade_route`).
 *
 * Порт `trade.c:46–49`.
 *
 * @return 1 — есть морской путь (`num_sea_routes > 0`); 0 — нет
 */
fun cityTradeHasSeaTradeRoute(): Int =
    if (cityData.trade.numSeaRoutes > 0) 1 else 0

/**
 * Запускает проблемы сухопутной торговли на заданную продолжительность
 * (`city_trade_start_land_trade_problems`).
 *
 * Порт `trade.c:51–54`: запись
 * `city_data.trade.land_trade_problem_duration = duration`.
 *
 * @param duration Продолжительность проблем сухопутной торговли (в днях)
 */
fun cityTradeStartLandTradeProblems(duration: Int) {
    cityData.trade.landTradeProblemDuration = duration
}

/**
 * Запускает проблемы морской торговли на заданную продолжительность
 * (`city_trade_start_sea_trade_problems`).
 *
 * Порт `trade.c:56–59`: запись
 * `city_data.trade.sea_trade_problem_duration = duration`; вызывается из
 * приватного `performLargeCurse` модуля `city/Gods.kt` — большая порча
 * Нептуна ставит 80 (`city/gods.c:119`).
 *
 * @param duration Продолжительность проблем морской торговли (в днях)
 */
fun cityTradeStartSeaTradeProblems(duration: Int) {
    cityData.trade.seaTradeProblemDuration = duration
}

/**
 * Есть ли проблемы сухопутной торговли (`city_trade_has_land_trade_problems`).
 *
 * Порт `trade.c:61–64`.
 *
 * @return 1 — есть проблемы (`land_trade_problem_duration > 0`); 0 — нет
 */
fun cityTradeHasLandTradeProblems(): Int =
    if (cityData.trade.landTradeProblemDuration > 0) 1 else 0

/**
 * Есть ли проблемы морской торговли (`city_trade_has_sea_trade_problems`).
 *
 * Порт `trade.c:66–69`.
 *
 * @return 1 — есть проблемы (`sea_trade_problem_duration > 0`); 0 — нет
 */
fun cityTradeHasSeaTradeProblems(): Int =
    if (cityData.trade.seaTradeProblemDuration > 0) 1 else 0

/**
 * Текущий ресурс импорта каравана (`city_trade_current_caravan_import_resource`).
 *
 * Порт `trade.c:71–74`: возврат `city_data.trade.caravan_import_resource`
 * без мутации.
 *
 * @return Тип текущего ресурса импорта каравана
 */
fun cityTradeCurrentCaravanImportResource(): Int =
    cityData.trade.caravanImportResource

/**
 * Следующий ресурс импорта каравана (`city_trade_next_caravan_import_resource`).
 *
 * Порт `trade.c:76–83`: инкремент `caravan_import_resource`; при достижении
 * [RESOURCE_MAX] — сброс в [RESOURCE_MIN] (циклический выбор ресурса).
 *
 * @return Тип нового ресурса импорта каравана
 */
fun cityTradeNextCaravanImportResource(): Int {
    cityData.trade.caravanImportResource++
    if (cityData.trade.caravanImportResource >= RESOURCE_MAX) {
        cityData.trade.caravanImportResource = RESOURCE_MIN
    }
    return cityData.trade.caravanImportResource
}

/**
 * Следующий резервный ресурс импорта каравана
 * (`city_trade_next_caravan_backup_import_resource`).
 *
 * Порт `trade.c:85–92`: инкремент `caravan_backup_import_resource`; при
 * достижении [RESOURCE_MAX] — сброс в [RESOURCE_MIN].
 *
 * @return Тип нового резервного ресурса импорта каравана
 */
fun cityTradeNextCaravanBackupImportResource(): Int {
    cityData.trade.caravanBackupImportResource++
    if (cityData.trade.caravanBackupImportResource >= RESOURCE_MAX) {
        cityData.trade.caravanBackupImportResource = RESOURCE_MIN
    }
    return cityData.trade.caravanBackupImportResource
}

/**
 * Следующий ресурс импорта докером (`city_trade_next_docker_import_resource`).
 *
 * Порт `trade.c:94–101`: инкремент `docker_import_resource`; при достижении
 * [RESOURCE_MAX] — сброс в [RESOURCE_MIN].
 *
 * @return Тип нового ресурса импорта докером
 */
fun cityTradeNextDockerImportResource(): Int {
    cityData.trade.dockerImportResource++
    if (cityData.trade.dockerImportResource >= RESOURCE_MAX) {
        cityData.trade.dockerImportResource = RESOURCE_MIN
    }
    return cityData.trade.dockerImportResource
}

/**
 * Следующий ресурс экспорта докером (`city_trade_next_docker_export_resource`).
 *
 * Порт `trade.c:103–110`: инкремент `docker_export_resource`; при достижении
 * [RESOURCE_MAX] — сброс в [RESOURCE_MIN].
 *
 * @return Тип нового ресурса экспорта докером
 */
fun cityTradeNextDockerExportResource(): Int {
    cityData.trade.dockerExportResource++
    if (cityData.trade.dockerExportResource >= RESOURCE_MAX) {
        cityData.trade.dockerExportResource = RESOURCE_MIN
    }
    return cityData.trade.dockerExportResource
}