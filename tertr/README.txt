MoX Visual — Fabric-мод (клиент)

Меню: правый Shift (повторное нажатие закрывает).
Модули: Ватермарк, Координаты, Пинг, Время. Вкладка "Тема" — цвет оформления.

СБОРКА БЕЗ УСТАНОВКИ ЧЕГО-ЛИБО (через GitHub):
1) Зарегистрируйтесь на github.com, создайте новый репозиторий (New repository).
2) Нажмите "uploading an existing file" и перетащите ВСЁ СОДЕРЖИМОЕ папки MoXVisual
   (включая скрытую папку .github), затем Commit changes.
3) Откройте вкладку Actions, дождитесь зелёной галочки (2-5 минут).
4) Откройте последний запуск, внизу в Artifacts скачайте MoXVisual. Внутри будет jar.
5) Положите этот jar в папку mods вместе с Fabric API. Нужны Fabric Loader 0.16.14+ и Java 21.

СБОРКА ЛОКАЛЬНО: JDK 21 + Gradle, затем: gradle build  ->  build/libs/MoXVisual-1.0.0.jar
