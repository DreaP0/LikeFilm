## 🔑 Ключ TMDB и безопасность

Приложение использует бесплатный read-only API TMDB.

- Токен **не хранится в репозитории**: он лежит в `local.properties` (в `.gitignore`) и пробрасывается в `BuildConfig` при сборке.
- В демо-APK из Releases включён бесплатный read-only ключ TMDB, чтобы приложение можно было проверить без настройки. Ключ будет перевыпущен после проверки проекта.
- В продакшене ключ следует выносить за бэкенд-прокси, чтобы он не попадал в клиентский бинарник.

### Собрать со своим ключом
1. Получи токен: TMDB → Settings → API → Read Access Token.
2. Добавь в `local.properties` строку:
   ```properties
   TMDB_BEARER=твой_токен
   ```
3. Sync → Run.

## ⚖️ Атрибуция
This product uses the TMDB API but is not endorsed or certified by TMDB.
