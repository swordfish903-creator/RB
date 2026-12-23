# RentBox 2.2

Учёт поступлений за аренду кладовок. Тёмный интерфейс, вкладки по кладовкам,
оплата в один тап, ежедневные напоминания об оплате, экспорт в CSV.

## Сборка APK через GitHub (без Android Studio)

1. Зарегистрируйтесь на https://github.com
2. Создайте репозиторий: https://github.com/new — имя любое, публичный (Public).
3. На странице репозитория нажмите "uploading an existing file" и перетащите
   СОДЕРЖИМОЕ папки RentBox (внутри должны лежать app/, .github/, build.gradle и др.).
4. Нажмите Commit changes — сборка запустится сама.
5. Вкладка Actions → нажмите на запуск "Build APK" → раздел Artifacts →
   скачайте RentBox-APK, распакуйте, внутри app-debug.apk.

## Сборка в Android Studio

File → Open → папка проекта. Если Studio попросит gradle-wrapper.jar —
убедитесь, что в настройках Gradle выбран Gradle 8.6, либо собирайте через
GitHub Actions.

## Данные

База Room хранится локально на телефоне. Экспорт CSV — в папку Загрузки.
