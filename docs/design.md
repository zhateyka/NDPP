# Устройство справочника «НИССА» 1.2

## Компоненты

```mermaid
flowchart TB
    A["MainActivity · список, фильтры, карточка"]
    B["Person · проверка полей, инициалы, поиск"]
    C["Directory · загрузка и избранное"]
    D[("SQLite · directory.db")]
    E["assets/people.json"]
    F["Android · набор номера и почта"]
    A -->|matches| B
    A -->|чтение и toggle| C
    C -->|создание записи| B
    E -->|импорт| C
    C <-->|people и stars| D
    A -->|Intent| F
```

[Исходный код компонентов](../app/src/main/java/ru/study/ndpp/). Интерфейс работает с загруженным списком. При каждом изменении поисковой строки повторное чтение файла не требуется.

## Модель данных

```mermaid
erDiagram
    PEOPLE ||--o| STARS : "отметка"
    PEOPLE {
        INTEGER id PK
        TEXT name
        TEXT dep
        TEXT job
        TEXT phone
        TEXT email
    }
    STARS {
        INTEGER id PK
    }
```

В таблице people одна строка соответствует сотруднику. Наличие того же id в stars обозначает избранное. Например, для Власовой используется id 11. Связь логическая, ограничение FOREIGN KEY в SQL не объявлено. Уникальность отметки обеспечивает первичный ключ. Отдельной таблицы отделов нет, название хранится в dep.

## Сценарий 1. Запуск без сети

```mermaid
sequenceDiagram
    participant A as MainActivity
    participant D as Directory
    participant DB as SQLite
    participant P as Person
    A->>D: Открыть справочник
    D->>DB: Создать таблицы при необходимости и узнать версию
    alt Версия данных ниже 3
        D->>D: Прочитать people.json
        D->>DB: Начать транзакцию и очистить people
        loop Каждая запись
            D->>P: Проверить поля
            D->>DB: Вставить допустимую запись
        end
        alt Импорт завершён
            D->>DB: Удалить устаревшие отметки, записать версию 3 и подтвердить
        else Ошибка в транзакции
            D->>DB: Откатить изменения
            D->>D: Установить stale
        end
    end
    D->>DB: Прочитать people и stars
    DB-->>D: Список и идентификаторы
    D-->>A: Данные для экрана
```

Версия 3 обозначает формат и состав встроенного набора. Номер приложения — 1.2. Если чтение файла прерывается до начала транзакции, база не изменяется. Приложение сообщает об ошибке обновления.

## Сценарий 2. Поиск и выбор способа связи

```mermaid
sequenceDiagram
    actor U as Сотрудник
    participant A as MainActivity
    participant P as Person
    participant O as Android
    U->>A: Выбрать отдел и ввести запрос
    loop Каждая запись списка
        A->>P: matches с учётом фильтров
        P-->>A: Подходит или нет
    end
    alt Найдены записи
        A-->>U: Показать результаты
        U->>A: Открыть карточку и выбрать действие
        A->>O: ACTION_DIAL или ACTION_SENDTO
        alt Обработчик отсутствует
            O-->>A: ActivityNotFoundException
            A-->>U: Предложить скопировать контакт
        else Обработчик доступен
            O-->>U: Открыть набор номера или письмо
        end
    else Совпадений нет
        A-->>U: Предложить сброс фильтров
    end
```

Для телефона используется схема tel, для почты — mailto. Через Uri.fromParts передаётся только соответствующий контакт. Пользователь сам подтверждает звонок или отправку письма. Открытие почтового клиента без настроенного аккаунта ещё не подтверждает заполнение поля адресата.

## Сценарий 3. Избранное

```mermaid
sequenceDiagram
    actor U as Сотрудник
    participant A as MainActivity
    participant D as Directory
    participant DB as SQLite
    U->>A: Нажать звезду
    A->>D: toggle с идентификатором сотрудника
    alt Отметка уже есть
        D->>DB: DELETE из stars по id
        D->>D: Исключить id из множества
    else Отметки нет
        D->>DB: INSERT в stars
        D->>D: Добавить id в множество
    end
    A->>A: Обновить список и счётчик
    A-->>U: Показать новое состояние звезды
```
