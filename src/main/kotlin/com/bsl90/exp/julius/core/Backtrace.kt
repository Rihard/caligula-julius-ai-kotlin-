package com.bsl90.exp.julius.core

/**
 * Печать стека вызовов — перенос `core/backtrace.c` + `core/backtrace.h`.
 *
 * C-потребитель: `platform/julius.c:82` — обработчик сигнала `handler`
 * вызывает `backtrace_print()` перед `exit(1)` (диагностика падения).
 *
 * Последствие заглушки [logInfo] (`core/Log.kt:24`): кадры стека не
 * пишутся никуда до переноса `core/log.c` — реальная реализация C пишет
 * сообщения в игровой журнал.
 */

/**
 * Печатает стек вызовов текущего потока в игровой журнал (`backtrace_print`,
 * `backtrace.c:12–22`).
 *
 * В C — пара `backtrace`/`backtrace_symbols` из `<execinfo.h>`: до 100
 * кадров, каждый печатается вызовом `log_info("", stack[i], 0)`
 * (`backtrace.c:19–21`). Условная компиляция C (`backtrace.c:5–11,24–26`:
 * `#if` GCC + `<execinfo.h>`, `#else` no-op на MinGW/OpenBSD/vita/Switch/
 * Android/Haiku/Emscripten/Cygwin и macOS < 10.5) — платформенное
 * ограничение glibc; на JVM стек вызовов доступен всегда, поэтому порт
 * безусловен.
 *
 * Расхождения с C:
 * - Формат кадра: JVM `class.method(file:line)` против
 *   `backtrace_symbols` `module(func+off)[addr]` — оба формата
 *   человекочитаемы, назначение модуля — диагностика.
 * - C `backtrace()` включает собственный кадр `backtrace_print`; JVM-снимок
 *   включает кадр вызова `backtracePrint` — поведение эквивалентно: кадр
 *   текущей функции в обоих случаях первый.
 */
fun backtracePrint() {
    // C: void *array[100]; int size = backtrace(array, 100);
    val frames = Thread.currentThread().stackTrace.take(100)
    // C: for (int i = 0; i < size; i++) log_info("", stack[i], 0);
    for (frame in frames) {
        logInfo("", frame.toString(), 0)
    }
}