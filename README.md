# Личные финансы

Учебное веб-приложение на Java для учёта доходов и расходов, контроля бюджетов,
просмотра статистики, ведения инвестиционного портфеля и расчёта финансовых целей.

Репозиторий: https://github.com/tylennegr/java-course

## Зависимости

- Git для получения исходников.
- JDK 21 или новее (именно JDK, не только JRE); переменная `JAVA_HOME` должна
  указывать на каталог JDK, а `JAVA_HOME/bin` должен быть добавлен в `PATH`.
- Apache Maven 3.9.x, команда `mvn` должна быть доступна в `PATH`.
- Apache Tomcat 10.1.x: скачайте и распакуйте дистрибутив сервера.
  Tomcat 9 не подходит, поскольку приложение использует Jakarta Servlet 6.0.
- MySQL Server 8.0.16 или новее из ветки 8.x (например, 8.4) и клиент `mysql`
  в `PATH`. Служба MySQL должна быть запущена; в инструкции используется порт 3306.
- Интернет при первой сборке для загрузки зависимостей Maven.
  Получение списка инструментов и котировок требует доступа сервера к
  `https://iss.moex.com` (MOEX ISS); API-ключ не нужен.

Maven автоматически скачивает HikariCP 7.1.0, MySQL Connector/J 8.0.33,
JSTL API 3.0.2 и реализацию JSTL 3.0.1, а также их транзитивные зависимости,
и включает их в WAR. Servlet API 6.0.0 предоставляет Tomcat.
Отдельно скачивать JAR-файлы и копировать драйвер в Tomcat не требуется.

## Запуск вне IDE с новой базой

### 1. Получить проект и проверить инструменты

```text
git clone https://github.com/tylennegr/java-course.git
cd java-course
java -version
mvn -version
mysql --version
```

Далее выполняйте команды из корня проекта. В выводе `mvn -version`
убедитесь, что Maven использует JDK версии 21 или новее.

### 2. Создать базу данных и пользователя приложения

Подключитесь к локальному MySQL с административными правами:

```text
mysql -h 127.0.0.1 -P 3306 -u root -p
```

Введите пароль администратора по запросу. В консоли MySQL выполните:

```sql
SOURCE database/schema.sql;
CREATE USER 'finance_app'@'127.0.0.1' IDENTIFIED BY 'CHANGE_ME_local_password';
GRANT SELECT, INSERT, UPDATE, DELETE ON finance_course.* TO 'finance_app'@'127.0.0.1';
EXIT;
```

Замените `CHANGE_ME_local_password` собственным паролем и используйте его
в `DB_PASSWORD` ниже. Скрипт создаёт базу `finance_course` и все таблицы;
предварительно создавать базу вручную не нужно. Если MySQL не находит файл,
укажите после `SOURCE` абсолютный путь с прямыми слешами, например
`SOURCE D:/projects/java-course/database/schema.sql;`.
Инструкция рассчитана на новую установку, где пользователь `finance_app`
ещё не создан.

Проверьте доступ пользователя приложения:

```text
mysql -h 127.0.0.1 -P 3306 -u finance_app -p finance_course
```

Выполните `SHOW TABLES;`: должны отображаться семь таблиц, включая
`users`, `accounts`, `finance_transactions` и `positions`. Выйдите командой `EXIT;`.

### 3. Собрать WAR

```text
mvn clean package
```

При успешной сборке Maven выведет `BUILD SUCCESS` и создаст
`target/finance.war`. Библиотеки будут находиться внутри `WEB-INF/lib` этого архива.

### 4. Настроить подключение и запустить Tomcat

Примеры рассчитаны на распакованный Tomcat с настройками по умолчанию,
где `CATALINA_BASE` совпадает с `CATALINA_HOME`. Замените путь к Tomcat
на свой. Если сервер уже запущен, сначала остановите его.

Windows PowerShell:

```powershell
$env:CATALINA_HOME = 'C:\tools\apache-tomcat-10.1.x'
$env:CATALINA_BASE = $env:CATALINA_HOME
$env:DB_URL = 'jdbc:mysql://127.0.0.1:3306/finance_course'
$env:DB_USER = 'finance_app'
$env:DB_PASSWORD = 'CHANGE_ME_local_password'
Copy-Item .\target\finance.war "$env:CATALINA_BASE\webapps\finance.war" -Force
& "$env:CATALINA_HOME\bin\catalina.bat" run
```

Linux/macOS (терминал):

```sh
export CATALINA_HOME="$HOME/tools/apache-tomcat-10.1.x"
export CATALINA_BASE="$CATALINA_HOME"
export DB_URL='jdbc:mysql://127.0.0.1:3306/finance_course'
export DB_USER='finance_app'
export DB_PASSWORD='CHANGE_ME_local_password'
cp target/finance.war "$CATALINA_BASE/webapps/finance.war"
sh "$CATALINA_HOME/bin/catalina.sh" run
```

Переменные нужно задавать в том же терминале, из которого запускается Tomcat.
Если Tomcat работает как системная служба, настройте эти переменные в окружении
службы и перезапустите её. Файл `.env` приложение автоматически не читает.
При другом адресе или порте MySQL измените `DB_URL`.

### 5. Открыть приложение

Дождитесь сообщения Tomcat о завершении запуска, затем откройте
http://localhost:8080/finance/login. Введите корректный email и пароль
не короче восьми символов и нажмите «Зарегистрироваться».
Готового пользователя в новой базе нет. После регистрации откроется страница
операций; создайте счёт и категории, затем добавьте доход или расход.

Чтобы остановить Tomcat, нажмите `Ctrl+C` в терминале сервера.
Данные сохраняются в MySQL между перезапусками приложения.

## Если приложение не запускается

- `java` или `mvn` не найдены: проверьте `JAVA_HOME` и `PATH`, откройте новый терминал.
- `release version 21 not supported`: Maven запущен со старым JDK;
  проверьте `mvn -version` и исправьте `JAVA_HOME`.
- Ошибка подключения к БД: проверьте, что MySQL запущен, и повторите подключение
  через клиент из шага 2 с теми же адресом, пользователем и паролем.
  После изменения переменных окружения перезапустите Tomcat.
- Ошибка `Public Key Retrieval is not allowed` при локальном подключении MySQL:
  для локальной учебной установки можно задать
  `DB_URL=jdbc:mysql://127.0.0.1:3306/finance_course?allowPublicKeyRetrieval=true&sslMode=DISABLED`.
  При удалённом подключении настройте TLS вместо отключения шифрования.
- HTTP 404: проверьте имя `finance.war`, версию Tomcat и сообщения развёртывания
  в терминале и каталоге `CATALINA_BASE/logs`.
- Порт 8080 занят: освободите его или измените порт HTTP-коннектора в
  `CATALINA_BASE/conf/server.xml`, затем используйте новый порт в адресе приложения.
- Котировки не загружаются: проверьте доступ к MOEX ISS из сети сервера.

## Обновление существующей базы

Для новой базы достаточно `database/schema.sql`. Для существующей базы
используйте подходящие скрипты миграции из каталога `database`, соблюдая указания
в их комментариях. Перед миграцией остановите приложение и сделайте резервную
копию базы. `schema.sql` не заменяет миграции уже созданных таблиц.

Если в существующей базе есть таблица `quotes`, выполните
`database/migrate-quotes-into-assets.sql` перед развёртыванием новой версии.
Скрипт подходит и для базы с историей котировок: переносит последнюю положительную
цену и её время в поля `price` и `quoted_at` таблицы `assets`, затем удаляет `quotes`.