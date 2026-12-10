# Prism Visuals (Fabric 1.21.4)

Меню: правый Shift. ЛКМ включает модуль, ПКМ открывает настройки.

## Сборка через GitHub Actions
1. Новый репозиторий, залить всё содержимое этой папки.
2. Проверить, что есть файл .github/workflows/build.yml (веб-загрузка может пропустить папки с точкой:
   тогда Add file -> Create new file, имя .github/workflows/build.yml, вставить содержимое).
3. Вкладка Actions -> build -> дождаться зелёной галочки -> Artifacts -> prism-visuals.
4. jar без "-sources" положить в mods вместе с Fabric API.
