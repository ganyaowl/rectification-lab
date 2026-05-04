# Rectification Lab

Нативное Android-приложение на Kotlin + Jetpack Compose:
«Виртуальная лаборатория: Ректификационная колонна».

В приложении есть:

- теория по ректификационной колонне;
- лабораторная работа;
- ввод параметров смеси;
- расчёт D, B, Nmin, Nreal, L, V и Qc;
- карточки результатов;
- график концентрации лёгкого компонента по тарелкам;
- автоматически сформированный отчёт.

## Сборка

Проект использует Android SDK:

```properties
sdk.dir=/home/ganyaowl/Android/Sdk
```

Debug APK:

```bash
./gradlew :app:assembleDebug
```

Готовый файл:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Расчётная модель

```text
D = F * (zF - xB) / (xD - xB)
B = F - D
Nmin = log((xD / (1 - xD)) * ((1 - xB) / xB)) / log(alpha)
Nreal = Nmin / eta
L = R * D
V = D * (R + 1)
Qc = V * r
```

По умолчанию `r = 35000 кДж/кмоль`.
