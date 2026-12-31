# Fork notes

**English summary.** [bezeza/Kilonova](https://github.com/bezeza/Kilonova) is a fork of [tanujnotes/Supernova](https://github.com/tanujnotes/Supernova). Fork `main` carries the fork's own merged work and takes upstream by merge commit in a separate sync PR (last: v0.3.2, merge of tags `v0.3.1` and `v0.3.2`, branch sync-v0.3.2); a fast-forward is no longer possible. Fork features are on `main` (the old `translations-uk-ru-odesa` line is merged). CI, Dependabot, and the Gradle wrapper checksum came in with [PR #2](https://github.com/bezeza/Kilonova/pull/2) (merged 2026-11-21); do not add those files again. New fork behavior belongs in `com.supernova.launcher.fork`, entered by `ForkHooks.attach(this)` at the end of `LauncherActivity.onCreate`; a few more small delegate calls in upstream files are marked `Fork` (about 160 marks; keep them on a sync). Do not change `namespace`, `applicationId`, or the icon-pack intent action and extra strings. The map of `LauncherActivity.kt` is [docs/architecture/LauncherActivity-map.md](docs/architecture/LauncherActivity-map.md). Line numbers there are for `5b63c43` and will drift.

## Що це за форк

Репозиторій `bezeza/Kilonova` — форк `tanujnotes/Supernova` (GitHub: `fork: true`, `parent: tanujnotes/Supernova`). Застосунок той самий: Android-лаунчер Supernova, Kotlin, пакет `com.supernova.launcher`.

`main` форка несе власні злиті зміни (переклади, категорії й плитки, CI) поверх upstream; upstream зливається в нього merge-комітом (востаннє v0.3.3). Власний код лежить у пакеті `com.supernova.launcher.fork`, а в файлах upstream лише малі виклики, позначені `Fork`.

Карта `LauncherActivity.kt` і правила, чого в ній не чіпати: [docs/architecture/LauncherActivity-map.md](docs/architecture/LauncherActivity-map.md).

## Як синкати `main` (лише fast-forward)

> **Застаріло.** `main` уже має власні коміти, тож fast-forward не проходить. Чинна процедура: розділ «Синхронізація з оригіналом (upstream)» нижче.

Перевірено 2026-11-21: `git ls-remote` для `refs/heads/main` у `tanujnotes/Supernova` і `bezeza/Kilonova` дає один SHA, `5b63c43b9e0f61a3efd9755bd2f1f1a92a091294`.

```bash
git remote add upstream https://github.com/tanujnotes/Supernova.git   # один раз
git fetch upstream
git checkout main
git merge --ff-only upstream/main
git push origin main
```

`--ff-only` проходить, лише поки в `origin/main` немає комітів, яких немає в upstream. Якщо команда відмовляється, `main` уже не чисте дзеркало: його не переписують force-push-ем і не ребейзять «щоб наздогнати». Тоді рішення за власником репозиторію.

Інші гілки цим кроком не оновлюються. Вони розійшлися з upstream ще на v0.2.4 або v0.2.6 (див. карту нижче) і самі по собі fast-forward до сьогоднішнього `main` не лягають.

## Синхронізація з оригіналом (upstream)

Тут і далі `origin` — це `bezeza/Kilonova`, `upstream` — `tanujnotes/Supernova`.

1. **Синхронізуємо регулярно, бажано щотижня.** Чим рідше, тим більше конфліктів: на `LauncherActivity.kt` upstream робить по 10–15 комітів у піковий день.
2. **Fast-forward більше не працює**, бо `main` має власні коміти. Кнопку «Sync fork» на GitHub не використовуємо, якщо вона пропонує discard commits: вона знищила б наші зміни.
3. **Кроки:**

   ```bash
   git remote add upstream https://github.com/tanujnotes/Supernova.git   # один раз
   git fetch upstream
   git checkout -b sync/upstream-YYYY-MM-DD origin/main
   git merge upstream/main
   ```

   Конфлікти розв'язуємо так: **логіка береться з upstream, наші зміни (переклади, `ForkHooks`, CI, docs) зберігаємо.** Найімовірніші місця конфліктів: `LauncherActivity.kt`, `values*/strings.xml`, `build.gradle` (`build.gradle.kts`).
4. **Нові рядки з upstream `values/strings.xml` перекладаємо** через `tools/gen_locale.py`. Джерела перекладів лежать у `tools/uk.txt` і `tools/ru.txt` (формат `ім'я|текст`, множини в чотирьох формах). Новий рядок спершу додаємо туди, а не лише в XML, потім:

   ```bash
   python3 tools/gen_locale.py x tools/uk.txt values-uk
   python3 tools/gen_locale.py x tools/ru.txt values-ru
   ```

   Скрипт повідомляє про відсутні й зайві рядки та про розбіжності плейсхолдерів (`theme_schedule_range` і `notification_access_restricted` дають відомі хибні попередження про `\u` — їх можна ігнорувати).
5. **Пушимо гілку й відкриваємо PR у `bezeza/Kilonova`** (НЕ в `tanujnotes`). Чекаємо, поки CI (lint, detekt, assembleRelease) стане зеленим. Локально перед пушем: `./gradlew testDebugUnitTest detekt lintDebug assembleDebug`.
6. **Мерджимо лише після OK власника.** Перед мерджем вручну перевіряємо головне за [docs/testing/manual-test-plan.md](docs/testing/manual-test-plan.md).
7. **Нічого не пушимо в upstream `tanujnotes/Supernova`.** Ключі й секрети не комітимо (`keystore.properties`, `*.jks`, `*.keystore` уже в `.gitignore`).

## Карта гілок

Станом на 2026-11-21, порівняння GitHub `main...гілка` (`ahead` — коміти гілки, яких немає в `main`; `behind` — коміти `main`, яких немає в гілці).

| Гілка | Кінець | Відносно `main` | База | Призначення |
|---|---|---|---|---|
| `main` | `5b63c43` | збігається з upstream | — | Дзеркало upstream. Сюди не кладуть форк-фічі, доки `main` має лишатися fast-forward. |
| `translations-uk-ru-odesa` | `e620219` | diverged, +12 / −74 | `1bf20b8`, v0.2.4 | Українська, російська й одеська локалі (`values-uk`, `values-ru`, `values-b+ru+Cyrl+UA+odesa`), вибір мови, далі теки шухляди, трансліт пошуку, док до 7 сторінок. У `main` цих перекладів немає: на `main` лише `values` і `values-night`. |
| `feature/more-dock-pages-and-reset-folder-order` | `b4583d5` | diverged, +8 / −74 | той самий `1bf20b8` | Перші 8 комітів лінії перекладів, від «Add Ukrainian, Russian and Odesa translations…» до «Move apps within a drawer folder». Вони входять у `translations-uk-ru-odesa`. Назва гілки ширша за вміст: комітів про 9 сторінок дока і «скинути порядок папки» на ній немає. |
| `cursor/dock-pages-and-folder-order-0a37` | `443a1d8` | diverged, +10 / −74 | той самий `1bf20b8` | Гілка [PR #1](https://github.com/bezeza/Kilonova/pull/1) «Більше сторінок дока (до 9) і „Скинути порядок папки“». Відкритий, база PR — `translations-uk-ru-odesa`. Два коміти понад `feature/…`: `109407f` (док до 9 сторінок) і `443a1d8` (скидання ручного порядку теки). Цих двох комітів у поточному `translations-uk-ru-odesa` немає; там замість них інший коміт, `48b7eef` («Dock up to 7 pages…»). |
| `dev` | `7e86f2f` | behind, +0 / −56 | кінєць гілки і є предок `main` | Призначення в репозиторії не записане. Фактично це зріз upstream «Privacy policy» (2026-11-18). Власних комітів немає, `main` попереду на 56. |
| `ccr-c6390468-djw86f` | `98584d4` | diverged, +18 / −25 | `f547998`, v0.2.6 | Назва `ccr-*` у репозиторії не розшифрована. Коміти поверх лінії перекладів: merge upstream v0.2.6, `.github/workflows/build-apk.yml`, збірка підписаного release APK, потім slim-збірка (en/ru, `armeabi-v7a` + `arm64-v8a`, xxhdpi). У `main` цього workflow немає. |
| `ci-dependabot-gradle-checksum` | `7c2b9f5` | ahead, +1 / −0 | прямо на `main` | [PR #2](https://github.com/bezeza/Kilonova/pull/2), відкритий, чекає мерджу. Один коміт: `.github/workflows/ci.yml`, `.github/dependabot.yml`, `distributionSha256Sum` для Gradle 9.7.1. Перевірка `build` на `7c2b9f5` завершилась `success` (run `44957860794`). Цих файлів на `main` ще немає; другий раз їх не додають. |

Інших гілок `feature/*` і `ccr-*` на origin немає.

## Фічі на `translations-uk-ru-odesa`

Цього на `main` (v0.2.8) немає. Перевірено дерево `e620219` і README цієї гілки.

- Переклади інтерфейсу: українська (`values-uk`), російська (`values-ru`). Одеський варіант російської (`values-b+ru+Cyrl+UA+odesa`) на цій гілці був, з `main` його прибрано 2026-11-22, плюс `xml/locales_config.xml`.
- Теки шухляди: «Move up» / «Move down», «Move to folder…» (`move_to_folder`), ручний порядок усередині теки (`manualOrder`), «Reset order» (`reset_folder_order`), «Merge into…» (`merge_folder`).
- Автосортування нових застосунків за вмістом власних тек і підказка покласти щойно встановлене в теку, яка пасує (`suggest_folder`: «%1$s fits the folder %2$s», дія `suggest_folder_action`: «Put it there»).
- Пошук із чужою розкладкою клавіатури і за вимовленим ім’ям. У `AppMatcher` є пара `"вайбер" to "viber"` (і «вибер», «телеграм» та інші).
- Док до 7 сторінок: `Pref.DOCK_PAGES_MAX = 7`. [PR #1](https://github.com/bezeza/Kilonova/pull/1) піднімає стелю до 9 (`DOCK_PAGES_MAX = 9` на `443a1d8`). Цей коміт у кінець гілки перекладів не входить: там окремий коміт `48b7eef` («Dock up to 7 pages…»).
- README гілки пише «Smaller release build (R8 and resource shrinking)». Виміру «5 МБ замість 28 МБ» у git немає. На `main` v0.2.8 `isMinifyEnabled` і `isShrinkResources` уже увімкнені; diff `app/build.gradle.kts` проти цієї гілки — лише `versionCode` / `versionName`. Профіль `-Pslim` (en/ru, `armeabi-v7a` + `arm64-v8a`, xxhdpi) є на `ccr-c6390468-djw86f`, не на гілці перекладів.

## Стиль меню «Категорії»

Налаштування → Меню → Стиль меню → **Категорії** (як App Library в iOS і HyperOS). За замовчуванням лишається `VERTICAL_GRID`.

**Вигляд.** Плитки-категорії по 2 в ряд (на широкому екрані, в ландшафті чи на планшеті, більше: плитка не ширша за 200 dp), кругле напівпрозоре тло, підпис під плиткою. У плитці 3 великі іконки (тап запускає застосунок) і кут із 4 мініатюрами (тап відкриває категорію через наявний `FolderPopup`). Довге натискання на плитку дає меню папки, на іконку меню застосунку. Бейджі сповіщень лишаються на великих іконках (на мініатюрах їх нема: надто дрібні). Зверху необов'язковий рядок «Нещодавно встановлені» (4 іконки, за `installTime`), перемикач у налаштуваннях.

**Дані.** Категорії це наявні FOLDER-групи (розумні й користувацькі), у тому ж порядку, що й плитки папок у звичайному меню. Порядок застосунків у плитці дає `viewModel.drawerFolderApps`, тобто поточне `DrawerSort` (або ручний порядок папки). Застосунки поза папками (без `keepInMain` це решта) йдуть нижче під заголовком «Інші застосунки» сіткою на 4 колонки, щоб жоден застосунок не зник із меню.

**Як вбудовано.** Категорії малюють окремий `RecyclerView` у `drawerListContainer`, поверх звичайного списку. Він видимий, лише коли стиль Категорії, відкрита вкладка «Усі» і поле пошуку порожнє. Пошук і вкладки лишаються звичайними списками меню. Для решти коду `DrawerController` стиль Категорії це `VERTICAL_GRID` (`currentStyle`), тож розкладка, колонки, швидка прокрутка й тло працюють як раніше.

**Вигляд.** Підпис плитки по центру під нею, без значка (значок вмикається перемикачем «Показувати значки категорій», типово вимкнений; діє й на назву на екрані категорії). Заливка плитки: колір тексту меню з прозорістю, що йде за прозорістю фону меню (`CategoryTint`: 15% на суцільному меню до 25% на прозорому), тож крізь неї видно шпалери. «Пошук унизу» (типово вимкнений) ставить рядок пошуку внизу меню лише в стилі Категорії, окремо від загального налаштування рядка пошуку; сховане загальним налаштуванням лишається сховане. Налаштування: `categoriesShowIcons`, `categoriesLaunchLarge`, `categoriesSearchBottom` (Pref.kt, Models.kt).

**Налаштування категорії (PR A).** Довге натискання на плитці відкриває аркуш категорії (`CategoryOptionsDialog`): «Сортування всередині» (як у меню / вручну / за абеткою / за частотою запуску), «Приховати категорію» і «Меню папки…» (звичайне меню папки). Сортування змінює і великі іконки плитки, і екран категорії. Прихована категорія зникає з плиток, її застосунки лишаються в пошуку; унизу списку рядок «Приховані категорії: N» повертає їх. Вибір великих іконок ставить сортування «вручну», бо інакше сортування скасувало б вибір. Усе зберігається в одному налаштуванні `categoriesOptions`: JSON за id папки (`CategoryOptionsStore`), типові значення не пишуться, невідоме читається як типове, формат `DrawerGroup` не змінено. «Скільки нових застосунків» (`categoriesRecentCount`, 2–8, типово 4) керує рядком нещодавніх.

**Розмір плитки і великі іконки (PR B).** В аркуші категорії два нові рядки (поля `size` і `large` у `categoriesOptions`, типові «звичайна» і 3). Розмір: звичайна (квадрат на дві колонки), подвійна, у налаштуваннях і в коді `WIDE` («2×»: завширшки з дві звичайні, чотири колонки, і заввишки з одну; сім великих іконок і кут із чотирма малими: `TileSlots.double`, плитка та сама `CategoryTileCard`), висока `TALL` («1×2»: як звичайна завширшки й завдовшки з дві: сім великих і кут з чотирма малими, `TileSlots.tall`), велика `LARGE` («2×2»: квадрат завбільшки з чотири звичайні: п'ятнадцять великих і кут з чотирма малими, `TileSlots.big`), маленька (одна колонка, сітка 2×2 малих іконок). `TALL` і `LARGE` додані в кінець `CategorySize`, старі бекапи читаються. Розкладка плиток, зміна розміру кутовою дугою й перетягування: див. «Мозаїка плиток» нижче (пар малих плиток і блоків більше немає). Великих іконок на звичайній плитці 3, 1 або 0 (0: сітка 3×3 малих; 1: одна велика і до 12 малих); розкладку задає `TileSlots`, яку малює `CategoryTileCard`. Кутик має окрему ціль, коли поряд із ним три й більше великих (звичайна й подвійна). Для подвійної й маленької число великих не питається.

**«+» і папки на весь екран (PR D).** У шапці екрана категорії кнопка «+» відкриває вибір застосунків папки (`GroupChecklist`, як пункт «Вибрати застосунки» в меню папки). Перемикач «Папки на весь екран» (`folderScreen`, типово вимкнений; у стилі Категорії його немає, бо там папка завжди екран) відкриває папку меню в інших стилях на тому самому екрані замість вікна: `DrawerController.onFolderTap` і `CategoriesController.openScreen(standalone = true)`, поки відкритий екран, список меню під ним схований (`screenOverList`), пошук чи перехід на іншу вкладку його закривають; на вкладці, де папку натиснули, екран лишається (раніше будь-яка вкладка закривала його одразу, і папка у вкладці не відкривалась). Вікно папки (`FolderPopup`) і папки головного екрана не змінено: «+» у самому вікні та налаштування для кожної папки потребували б правок у `showFolderPopup` / `showDrawerFolderPopup`, а це заборонено цим файлом.

**Компактне меню плитки.** Меню плитки в категоріях: два ряди значків (розмір із назвою вибраного і вигляд) та чотири дії: «Додати на головний екран», «Назва й застосунки», «Налаштування категорії», «Розставити плитки» (у «Частих» замість двох середніх «Повернути прибрані»; в «Інших застосунків» немає першої). «Відкрити» прибрано (це звичайний тап), «Нова категорія» й «Прибрати проміжки» лишилися в меню порожнього місця. Меню стоїть поруч із плиткою, а якщо місця немає, принаймні не закриває кутик, за який тягнуть розмір; воно не ширше за екран (з великим шрифтом назви переносяться) і за потреби прокручується (`fork/categories/TileMenu.kt`, `MenuSpot.kt`). Поки меню відкрите, все, крім самої плитки, розмите й бліде (`TileFocus.kt`, Android 12+; на старіших без змін).

**Налаштування окремої папки (PR C).** У «Змінити папку» (і для папок головного екрана, і для папок меню) додано рядки: «Колонки у вікні», «Прозорість вікна», «Назва у вікні» (показувати чи приховати) і «Іконка папки» (як у налаштуваннях / 2 × 2 / 3 × 3 / лише перший застосунок). Усе зберігається в `folderOptions`: JSON за id папки (id елемента на головному екрані або id групи меню), типові значення не пишуться. Як це працює: вікно папки не знає, яка це папка, тому активність називає її перед відкриттям. Єдині гачки в `LauncherActivity`: по одному рядку `ForkFolders.opening(...)` на початку `showFolderPopup` і `showDrawerFolderPopup` (помічені `Fork:`; дозволено власником, лише делегат у fork-код). Далі `FolderPopup.show` бере назву через `ForkFolders.take()` (діє 1 с, потім застаріває) і міняє колонки, прозорість поверхні й показ назви; `ItemIcons` (`previewMembers`, `composedFolderIcon`) бере вигляд іконки за id; `FolderEditSheet` додає рядки через `ForkFolderRows.add`; ключ підпису сторінки в `WorkspacePagerAdapter` знає про `folderOptions`. Код у `fork/folders` (`FolderOptions`, `ForkFolders`, `ForkFolderRows`).

**Розумні папки й вкладки.** Застосунки з власної вкладки, яка прибирає їх з головного списку, розумні папки більше не забирають (раніше лише з власних папок, тож поряд із вкладкою «Ігри» з’являлась друга «Ігри» з тими самими застосунками): `fork/categories/SmartClaims.kt`, один виклик у `LauncherViewModel.regenerateSmartFolders`. Вкладка, що лишає застосунки в головному списку, нічого не займає.

**Екран категорії.** Перемикач «Тап по великій іконці» (`categoriesLaunchLarge`, типово ввімкнений, як в iOS): тап по великій іконці плитки запускає застосунок (довге натискання дає його меню), а тап по кутику з малими іконками, по тлу чи підпису відкриває категорію; ціль кутика більша за його клітинку (`TileGeometry`) і лежить над сусідніми великими іконками. Вимкнений: будь-який тап по плитці відкриває категорію, а застосунки запускаються з її екрана. Довге натискання на тлі дає меню папки. Тап по плитці відкриває категорію на весь екран меню: зверху стрілка назад і назва зі значком, нижче сітка застосунків тим самим `AppDrawerAdapter`, що й меню (другий екземпляр `categoryAdapter` з тими самими іконками, підписами, бейджами, тапом і довгим натисканням; колонки, ширина плитки і відступи копіюються з меню). Свайп вліво між вкладками меню працює і на плитках, і на екрані категорії (там лише вперед: свайп вправо це Назад); для цього `addTabSwipe` вішає той самий `TabSwipeDrag` на списки Категорій. Назад ведуть: жест чи кнопка «Назад» (через `clearQuery()`, який меню і так викликає першим), стрілка і свайп вправо. Екран закривається, коли меню ховається, коли плитки зникають (пошук, вкладка, інший стиль) і коли категорію видалено. Кнопка в шапці екрана «Вибрати великі іконки»: по черзі тапаєте до трьох застосунків, і вони стають першими в ручному порядку папки (`moveAppInFolder` до початку в зворотному порядку); Поки йде вибір, під шапкою стоїть смуга в акцентному кольорі «Оберіть велику іконку 1 з 3» з кнопкою «Скасувати» (`PickBar`), а обрані застосунки мають рамку акценту й бейдж 1/2/3 (`PickMarks`, `ItemDecoration` поверх сітки, адаптер меню не зачеплено); повторний тап по обраному знімає вибір (`LargePicker.unpick`, наступні зсуваються на місце); після останнього вибору короткий тост «Великі іконки обрано». Назад під час вибору, як і «Скасувати», лише скасовує вибір. Меню довгого натискання застосунка тут не розширювалось, бо це потребувало б правок `LauncherActivity`. `showFolderPopup` й інші стилі меню не змінені.

**Сторінка категорій на головному екрані.** Перемикач «Сторінка категорій» (розділ «Головний екран», типово вимкнений; префс `categories_home_page`). Коли він увімкнений, останньою позицією пейджера (після слота «+» у режимі редагування) стає сторінка з плитками категорій, як у шухляді Категорій: плитки, вибір розміру, перетягування й впорядкування, «Нещодавно встановлені». Тап по плитці відкриває повноекранний екран категорії (`CategoryPage` у `CategoryScreen`) над сторінкою, не `FolderPopup`; Back закриває екран чи впорядкування. Застосунки поза папками — однією плиткою «Інші застосунки» в кінці, лише коли такі є (id `fork:other-apps`: її параметри, порядок і «+» не зберігаються, вибір великих іконок і меню папки для неї вимкнені). З нескінченною прокруткою сторінка в колі, як і сторінки. Кількість сторінок, модель і бекапи не змінено, лише новий префс. Кольори плиток беруться зі стилю головного екрана (поверх шпалер читаються гірше за стиль шухляди, це видно на світлих шпалерах). На сторінці дотики належать списку плиток: жести головного екрана (свайп вгору до шухляди, вниз до шторки) там не діють; це ціна вертикального списку в пейджері.

**Файли форку:** `fork/categories/` (`CategoryLayout` розкладка 3+4 і «нещодавні», `CategoriesController`, `CategoriesAdapter`, `CategoryTileCard`, `EditableCard`, `CategoryIcons`, `CategoryGlyphs`, `CategoriesPreview`, `CategoriesModels`, `CategoryScreen` (повноекранний хост), `CategoryPage` (вміст екрана категорії: шапка, сітка, вибір великих; і повноекранний екран, і сторінка пейджера), `CategoryHeader` («+»), `TileSlots`, `CardGeometry`, `CategoryOptions`, `CategoryOrder`, `CategoryReorder`, `CategoryOptionsDialog`, `CategoryScreenState`, `LargePicker`, `CategoryTint`, `TileGeometry`, мозаїка: `CellGrid`, `CellFlow`, `MosaicRects`, `MosaicLayoutManager`, `MosaicDrag`, `CornerArc`, `MenuSpot`, `TileMenu`, `TileResize`, `TileArranger`, `PinnedDoneBar`, `Wobble`, `RecentLayout`, `BottomClearance`), `fork/ForkHooks.kt`, `ui/settings/ForkSettings.kt` (перемикач), `res/values*/strings_fork.xml` (en, uk, ru; генератор `gen_locale.py` їх не чіпає). Тести (папки: `fork/folders/FolderOptionsStoreTest`): у `fork/categories/` по одному тесту на чисту логіку кожного файла вище (`CellGridTest`, `CellFlowTest`, `MosaicRectsTest`, `TileResizeTest`, `RecentLayoutTest`, `CategoryOptionsCellsTest`, `CategoryOptionsStoreTest`, `TileSlotsTest`, `CardGeometryTest`, `MenuSpotTest` та інші).

**Іконки категорій.** Двадцять затверджених категорій (Соцмережі, Месенджери, Банки й фінанси, Держава і зв’язок, Покупки, Транспорт, Кіно і відео, Музика і аудіо, Фото і монтаж, Ігри, Робота і пошта, ШІ, Медицина, Годинники, Теми і віджети, Мережа і VPN, Інструменти, Системні, Навчання, Інше) мають значок: `res/drawable/ic_fork_cat_*.xml` (groups, chat, account_balance, badge, shopping_bag, directions_car, movie, music_note, photo_library, sports_esports, work, smart_toy, medical_services, watch, palette, vpn_lock, build, settings, school, apps). Це [Material Symbols Outlined](https://github.com/google/material-design-icons) (Google, ліцензія Apache 2.0), 24 dp. Значок шукається за назвою категорії (`CategoryGlyphs`), білий, фарбується кодом з кольору меню. Показується дрібним значком перед назвою плитки й у вкладці з такою назвою (якщо в неї немає свого значка й вона не збігається з розумною категорією). Теку з іншою назвою значок не отримує.

**Мозаїка плиток.** Плитки категорій стоять у клітинках сітки з чотирьох колонок (`CellGrid`, `CellFlow`, `MosaicRects`, `MosaicLayoutManager` замість `GridLayoutManager`): кожна плитка має клітинку (`col`, `row` у `categoriesOptions`, JSON читається й пишеться в обидва боки; без клітинки плитка стоїть у порядку папок), рядок мозаїки такий низький, наскільки потрібні плитки, між плитками можуть лишатися дірки, а «Ущільнити» (`CellGrid.compact`) їх прибирає. Розміри (нові додаються в кінець `CategorySize`, старі збірки читають невідоме як звичайну): мала 1×1, `HALF` 2×1 (півплитка: дві великі іконки в ряд), звичайна 2×2, висока 2×4, подвійна 4×2, смуга `STRIP` 4×1 (4 або 5 великих іконок), велика 4×4. Довге натискання на плитці (краще на підписі, щоб не зачепити іконку) відкриває меню (`TileMenu`): ряд значків розмірів (набір SVG власника, 32 dp у кнопці 48 dp) з підписом «назва · клітинки», ряд кількості великих іконок, «Відкрити», «Налаштування…», «Меню папки…», «Ущільнити» і «Розкласти плитки»; поки меню відкрите, у куті плитки є дуга (`CornerArc`), яку тягнуть, і розмір стрибає до найближчого з шести (`TileResize.sizeForCells`). Палець, що рушив із плитки, бере її на перетягування (`MosaicDrag`): плитки під нею каскадом зсуваються вниз, клітинка пишеться, коли палець відпущено. Чотири малі плитки, що стоять квадратом 2×2, тягнуться разом як один блок (`CellGrid.block`, `CellGrid.dropGroup`, вибір групи `DragGroup`): береш одну, їдуть усі чотири; у режимі «Розкласти плитки» кожна мала йде по одній (так її можна витягти з блоку); мала плитка поза повним квадратом тягнеться окремо; те саме на сторінці категорій на столі (пейджер там не перехоплює рух). «Розставити плитки» (`TileArranger`): плитки гойдаються (`Wobble`), тап по плитці відкриває те саме меню, угорі смуга з підказкою й «Готово» (`PinnedDoneBar`); Back закриває меню, а потім режим. Порядок папок пишеться з клітинок (`CellGrid.order`, `CategoryReorder.merged`: папки без плитки, приховані й порожні, лишаються на своїх місцях), тож сторінка «Групи меню» й інші стилі читають його. Ряд «Нещодавно встановлені» не плитка й клітинки не має: розміри 4×1 (як було), 2×2 (картка ліворуч) і 4×2, меню довгим натисканням на картці, розмір під зарезервованим ключем `fork:recent` (`RecentLayout`; `CategoryOptionsStore.encode` лишає цей запис і на типових значеннях категорії). Висоту рядка мозаїка міряє один раз за його видом, тому кожен розмір ряду «нещодавні» це окремий вид (`kindAt`). Колонки відкритої категорії: налаштування «Колонки в категорії» (`categoriesColumns`, у розділі меню застосунків; `CategoryColumns`, `CategoryColumnsLayout`): «Авто» (до 9 застосунків 3 колонки, 10–16 це 4, більше беруться з меню), «Як у меню» (як було: колонки й розмір іконок копіюються з меню), 3, 4 або 5. Іконка росте разом із колонкою (приблизно 60% її ширини, не менша за меню, не більша за вдвічі); якщо застосунків менше за колонки, колонка лишається такої ж ширини, а блок центрується по горизонталі; неповний останній ряд лишається ліворуч. Рахується при відкритті категорії в `DrawerController.categoryLook` і наново, коли застосунків побільшало чи поменшало при відкритій категорії (додали через «+»: `ScreenLook.relook`); адаптер `AppDrawerAdapter` не змінено (його публічні `setDisplay`, `tileWidthPx`, `tileHeightPx`). Підписи застосунків на сторінці категорії на столі беруть колір назви на ній (`AppDrawerAdapter.labelTextColor`, гачок з позначкою `Fork:`; колір підписів, заданий власником, перемагає): колір шухляди вдень темний і тоне на шпалерах. Прибрано те, що стояло до мозаїки: пари й блоки малих плиток (`TilePairs`), ручку зміни розміру й шестерню на плитці (`EditMarks`, `EditGestures`) і перетягування через `ItemTouchHelper`.

**Файли автора, зачеплені гачками.** Тут чекати конфліктів при синхронізації:

| Файл | Що змінено |
|---|---|
| `ui/AppDrawerAdapter.kt` | `labelTextColor` і `styleLabel` (колір підписів застосунків на сторінці категорії на столі); чотири виклики `LabelStyler.apply` у `bind` замінені на `styleLabel`. Позначено `Fork` |
| `ui/DrawerConfig.kt` | `CATEGORIES` доданий у **кінець** `DrawerStyle` (старі бекапи читаються). Не переставляти |
| `ui/DrawerController.kt` | імпорти `fork.*`; поля `categoryAdapter`, `categories` і `categoriesStyle` після `val adapter`; `openCategoryScreen` (тап по плитці), `onFolderTap`, `addAppsToCategory`, `screenOverList`, `onCategoryAppClick` і `placeCategoryLarge` (вибір великих), `changeCategoryOptions`, `changeCategoryOrder` (порядок плиток після перетягування) і порядок/приховування в `submitCategories`, параметр `onCellClick` у `newCellAdapter`; перший рядок `clearQuery()` і `resetSearch()` закривають екран категорії; `searchAtBottom` і ключ `applyStyle` знають про `categoriesSearchBottom`; у `applyStyle` `currentStyle` для Категорій дорівнює `VERTICAL_GRID`; гілка `when (currentStyle)` розширена до `VERTICAL_GRID, CATEGORIES`; `applyListVisibility` (видимість списку); виклики `applyListVisibility()` у обробнику тексту пошуку й у скиданні пошуку; блок `categories.submit` в кінці `submit()`; `categories.rebind()` у `notifyContentChanged()` і при зміні іконок в `onState`. Усі місця позначені `Fork`; сторінка категорій головного екрана: `homeCategories`, `newHomeCategories`, `submitHomeCategories` (дані як для стилю Категорії, але завжди з вкладки «Усі», кольори з стилю головного екрана, плитка «Інші застосунки»), `homeCategoriesBack`, `closeHomeScreens`, `categoriesData` (спільна збірка даних), `showCategoryScreen` приймає контролер і адаптер |
| `data/Models.kt` | поле `LauncherPrefs.categoriesShowRecent` (за замовчуванням `true`), після `autoSortNewApps` |
| `data/Pref.kt` | запис `val categoriesShowRecent = bool("categories_show_recent")`, після `autoSortNewApps` |
| `ui/settings/EnumLabels.kt` | підпис `style_categories` для `DrawerStyle.CATEGORIES` |
| `ui/settings/preview/SettingsPreviewView.kt` | гілка `else if` у `buildDrawer`: прев'ю двох плиток |
| `ui/TabIcons.kt` | `groupGlyph`: перед буквою вкладка пробує значок категорії (`CategoryGlyphs`) |
| `ui/WorkspacePagerAdapter.kt` | поле `categoriesPage` і `categoriesPageFactory`: ще одна позиція в кінці пейджера (після слота «+»), `isCategoriesPage`, `pageSpan`, тип рядка `TYPE_CATEGORIES`, `logicalPage` (позиція сторінки категорій зсувається, коли слот «+» з'являється чи зникає), порівняння в `refresh()`; сторінок у моделі це не додає. Позначено `Fork` |
| `LauncherActivity.kt` | `categoriesPageFactory` у `onCreate`, `newCategoriesPage`, `categoriesPageInView` (на сторінці категорій дотики належать списку плиток, жести головного екрана не діють), `backOnCategoriesPage`, гілки в `onPageSelected`, `workspaceCanScroll` і `emptyPagesRemovable`. Позначено `Fork` |
| `ui/settings/ForkSettings.kt` | перемикач «Сторінка категорій» у розділі «Головний екран», після «Нескінченної прокрутки» |

## «Часті» (PR 1 — ядро, PR 2 — плитка)

Статус: MVP готовий (PR #42 і #43 злиті, перевірено на телефоні). Відкладено: одноразовий банер, «Оновити зараз», повний список прихованих із «Повернути», «Очистити статистику», статистика в бекапі.

Пакет `fork/frequent`. Запуск рахується в `LauncherViewModel.noteLaunch` (рядок `Fork`), лише коли `frequentEnabled` увімкнено (типово вимкнено) або в доці ввімкнені часті застосунки (`ForkExtras.dockFrequent`), і застосунок не з приватного простору. Рахуються тільки запуски через `launchApp`, тобто з шухляди, дока, столу, папок і пошуку; сповіщення, віджети й посилання не враховуються.

- Формула: `score = score * 2^(-dt/H) + 1` при запуску, `score * 2^(-dt/H)` при перерахунку, `H` = 6 діб. Гістерезис `gamma` = 1,25, поріг кандидата 2, прогрів 12 запусків у 3 застосунках або 24 години й 6 запусків. Усі числа лише в `FrequentConfig`.
- Склад топу рахується при відкритті шухляди (не частіше ніж раз на 24 години), а показується при наступному відкритті. Порядок місць не перераховується: новачок стає на місце того, хто вибув. Виключення користувача й видалені застосунки прибираються з показаного одразу.
- Статистика лежить в окремому файлі DataStore `fork_frequent` (`FrequentStore`), поза бекапом і поза скиданням налаштувань. У бекап ідуть лише `frequentEnabled` і `frequentExcluded` (в `LauncherPrefs`).
- Усе рахується в чистих функціях (`FrequentScore`, `FrequentWarmup`, `FrequentSelection`, `FrequentEngine`, `FrequentCodec`) з юніт-тестами в `test/.../fork/frequent`; час береться лише з `FrequentClock`.
- Перевірка на телефоні: у debug-збірці годинник «Частих» (не системний) зсувається на +24 години командою `adb shell am broadcast -n com.supernova.launcher.debug/com.supernova.launcher.fork.frequent.FrequentShiftReceiver` (`--ei hours N` іншого кроку, `--ez reset true` повертає реальний час). Приймач лежить у `src/debug`, у release його немає.

## Часті застосунки в доці

Док-панель → «Часті програми в доці» (вимкнено, 1, 2 або 3): лише малюються в порожніх місцях (`fork/frequent/DockFrequent`), нічого в доку не зберігається й не зсувається. Список перераховується на поверненні додому (`onResume`). Крапка під значком відрізняє їх від своїх. Вони стоять лише на головній сторінці доку. Прев'ю в налаштуваннях доку теж малює їх: останній список головного екрана, а поки його нема — будь-які програми. З островками (`DockIslands`) місця дістають відступи від країв островка й ширший розрив, а значок дока трохи меншає (`slotWidth`). Крайні островки закінчуються там само, де рядок пошуку. Коли місце вузьке (менше 68 dp), підписи всього доку малюються меншими, до 75 % (`DockLabels`). Довгий дотик: «Закріпити в доці» або «Не пропонувати» (спільний з «Частими» Pref `frequentExcluded`).

## Свайп вгору від дока

Налаштування → Жести → «Свайп від дока відкриває застосунки» (типово вимкнено, `ForkExtras.dockSwipeDrawer`): свайп вгору, що почався на доці або нижче, відкриває шухляду, а жест «Свайп вгору» діє вище дока (як у Nova). Значки дока зі своїм свайпом вгору зберігають його.

## Правила форка

Код фіч форка живе в пакеті `com.supernova.launcher.fork`. Пакет уже є (`fork/ForkHooks.kt`).

Єдина точка входу — останній рядок `LauncherActivity.onCreate`, після реєстрації `screenOffReceiver` (зараз функція закінчується на рядку 727, коміт `5b63c43`):

```kotlin
com.supernova.launcher.fork.ForkHooks.attach(this)
```

Виклик іде ще з `onCreate`, тобто до стану `STARTED`, тож з `attach` можна і підписатися на lifecycle, і викликати `registerForActivityResult`. Далі форк слухає `onStart` / `onResume` / `onDestroy` і `viewModel.state` сам. Окремі рядки в ці методи не додають. Пакет і виклик уже в коді.

Другий і третій гачки — лише якщо без них фічу не зробити, і лише одним рядком на початку функції, делегатом у `fork`:

- перший рядок `dispatchTouchEvent` (зараз рядок 1055);
- перший рядок `onNewIntent` (зараз рядок 2757), одразу після `super`.

UI форка додають кодом у корінь розкладки, не правками `app/src/main/res/layout/activity_launcher.xml` і не новими гілками в `applyDockChrome`.

Не змінювати:

- `namespace` у `app/build.gradle.kts`: `com.supernova.launcher`.
- Рядки intent-ів іконпаків. Їх читають чужі паки й шаблони. У `AndroidManifest.xml`: дії `org.adw.launcher.THEMES`, `com.gau.go.launcherex.theme`, `com.supernova.launcher.APPLY_ICON_THEME`, `com.anddoes.launcher.SET_THEME`, `org.adw.launcher.SET_THEME`. У `ApplyIconPackActivity` extra: `com.supernova.launcher.extra.ICON_THEME_PACKAGE`, `com.anddoes.launcher.THEME_PACKAGE_NAME`, `org.adw.launcher.theme.NAME`, `icon_pack_package`, `packageName`. У `IconPackRepository` ті самі theme-дії для пошуку паків.
- Гарячі місця `LauncherActivity` зі списку нижче. Номери рядків — на `5b63c43`; після синку upstream їх треба перечитати по карті, а не переносити механічно.

Не чіпати в `LauncherActivity.kt`, якщо завдання не є свідомим портом саме цієї поведінки upstream:

- порядок у `dispatchTouchEvent` (1055–1139) і `trackDrawerPull` (1199–1266);
- back-callback в `onCreate` (677–697);
- `observeState` і поріг `iconsReady` (1865–1973);
- `onNewIntent`, `resetToHome`, `pressedOnHome`, `keepPageForHomePress`, `screenOffReceiver`;
- `renderDock`, `dockSignature`, `applyDockChrome`, `sharedRowPx` і константи дока в `companion`;
- `showFolderPopup`, `showDrawerFolderPopup` і слот `activeFolderPopup`;
- `viewForItem` і `handleDropToDock`;
- сигнатури конструкторів `DrawerController`, `SearchController`, `FeedController`, `LiveDragController`.

Чому так: на цьому файлі 135 комітів з 2026-10-14 по 2026-11-21, у пікові дні по 10–15. Винесення функцій або правка їхнього тіла конфліктить майже на кожному підтягуванні upstream. Деталі зон і ранжир винесення — у карті.

PR маленькі: одна тема на один PR. Перед PR:

```bash
./gradlew testDebugUnitTest detekt lintDebug
```

На `main` ці команди — поріг. На `translations-uk-ru-odesa` `lintDebug` зараз не зелений (див. нижче), тож PR з тієї гілки цей пункт не закриє, доки lint не полагоджено.

## Відомі проблеми
Факти на 2026-11-22.

- **Одеську локаль прибрано з `main` (2026-11-22)**: теку `values-b+ru+Cyrl+UA+odesa`, `tools/make_odesa.py`, `tools/odesa*.txt`, пункт у виборі мови (`AppLanguage`) і запис у `locales_config.xml`. Хто мав її обраною, при запуску отримує українську: `AppLanguage.migrateRemoved()`, один виклик у `SupernovaApp.onCreate`. У бекапі налаштувань мови немає (вона зберігається як локаль застосунку), тож старі бекапи цього не зачіпають. Відновити можна з історії git (коміт перед цією зміною) або з гілки `translations-uk-ru-odesa`.

- **`main` більше не чисте дзеркало upstream.** У ньому вже власні коміти: CI ([PR #2](https://github.com/bezeza/Kilonova/pull/2)), ці нотатки ([PR #3](https://github.com/bezeza/Kilonova/pull/3)), переклади й фічі гілки перекладів ([PR #5](https://github.com/bezeza/Kilonova/pull/5)). Тож `git merge --ff-only upstream/main` з розділу про синк більше не пройде, поки upstream не зрушить далі; підтягувати його доведеться звичайним merge з розв'язанням конфліктів. Розділи вище описують стан до цих PR і ще не переписані.
- **Той самий `applicationId`, що в upstream:** `com.supernova.launcher` (`app/build.gradle.kts`). Debug-збірка додає суфікс `.debug`, тож debug ставиться поруч. Release-ідентифікатор збігається з F-Droid/upstream збіркою.
- **Фічі форка лежать поза пакетом `fork`.** Код із PR #5 (`search/AppQuery.kt`, `ui/settings/ForkSettings.kt`, `data/FolderAutoSort.kt`, меню папок у `LauncherActivity`) з'явився до правила про `com.supernova.launcher.fork`. Новий код пишуть через `ForkHooks` ([PR #4](https://github.com/bezeza/Kilonova/pull/4), злито).
- **Перевірки.** На `main` проходить `./gradlew testDebugUnitTest detekt lintDebug assembleDebug` без змін baseline. Нові файли форка пройшли detekt без baseline; не додавайте записів у `detekt-baseline.xml` і `lint-baseline.xml`, а виправляйте код. Release-збірка (R8) збирається; на пристрої нічого з фіч форка не запускалось.
- **«Скинути порядок папки» дублюється.** На `main` вона вже є з PR #5 (простий варіант). Коміт `443a1d8` з [PR #1](https://github.com/bezeza/Kilonova/pull/1) (живе оновлення картки, Undo) з нею конфліктує у 7 файлах і змінює `detekt-baseline.xml`; рішення за власником.

## Іконки меню

Іконки меню (контекстні меню застосунку, папки, віджета, вкладки, порожнього місця й пошуку, шапка екрана категорії, панель цілей перетягування) замінено на **Material Symbols Outlined, вага 300**: тонкі контурні, 24dp, `VectorDrawable`. Файли в `res/drawable` лишились під своїми іменами (`ic_menu_*`, `ic_fork_add`, `ic_fork_pick_large`), тож код меню не змінювався; єдиний виняток: новий `ic_menu_settings` для п'яти рядків меню «Налаштування» (старий `ic_tab_settings` лишається в налаштуваннях і чипах пошуку). Колір дає сама меню (`imageTintList` у `SupernovaPopupMenu`), у файлах заливка біла.

Відповідність: `add` (додати, `ic_fork_add`), `edit`, `info`, `visibility` / `visibility_off` (показати / сховати), `checklist` (лише «Вибрати застосунки»; раніше був «список із плюсом»), `folder_copy` («Об'єднати папки», окремий `ic_menu_merge_folder`), `drive_file_move` («В папку…», окремий `ic_menu_move_to_folder`), `do_not_disturb_on` (Видалити), `close` (скинути, хрестик панелі), `delete` (видалити застосунок), `open_in_full` (розмір), `padding`, `sort`, `flip_to_front` / `flip_to_back`, `widgets`, `upload` (експорт, у шухляду), `download` (зберегти APK), `open_in_new`, `notifications`, `content_paste`, `restart_alt`, `close` (закрити застосунок), `settings`, `photo_size_select_large` (великі іконки).

**Ліцензія.** Іконки: Material Symbols © Google, [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0), репозиторій [google/material-design-icons](https://github.com/google/material-design-icons) (`symbols/android/<ім'я>/materialsymbolsoutlined/<ім'я>_wght300_24px.xml`, завантажено 2026-11-23). У кожному файлі є рядок-коментар із назвою символу. Логотипи (`ic_play_store`) і значки категорій плиток (`ic_fork_cat_*`) не змінювались.

## Відкладене

Пауза на нові функції знята власником (2026-11-23). Нижче те, що відкладено на потім: кожен пункт починається лише після ОК власника на попередній PR. Рефакторинг `CategoryScreen` і сторінка категорій на робочому столі зараз у роботі двома етапами (другий лише після ОК на перший), тому з цього розділу підуть, коли вийдуть.

- **Рефакторинг `CategoryScreen` у `fork`** (без зміни поведінки): екран категорії виноситься з `DrawerController`, щоб його використовували меню й робочий стіл.
- **Сторінка категорій на робочому столі.** Перемикач у налаштуваннях робочого столу, типово вимкнений. Додаткова кінцева позиція пейджера за зразком слота «+» (кількість сторінок, модель і бекапи не змінюються). Повноекранний екран категорії, не `FolderPopup`. «Інші застосунки» однією плиткою в кінці, лише якщо такі є. Нескінченна прокрутка як у робочого столу.
- **Більше колонок у ландшафті.** В альбомній орієнтації сітка категорій лишається в 4 колонки, і плитки виходять дуже великими (звичайна ~900 px завширшки на емуляторі 2400×1080, велика 2×2 займає весь рядок). Брати більше колонок за шириною екрана. Це зручність, не поломка; знайдено емуляторним прогоном.
- **Назви малих плиток усередині картки.** Зроблено в PR #23 (`category-edit`): назва зверху в картці дрібним шрифтом, зовнішнього підпису немає, пара малих плиток рівно дорівнює за висотою картці звичайної.
- **Ряд «Часто використовувані»** (пропущено перед першим релізом, 2026-11-25): те саме вже дають док, великі іконки, сортування за частотою й пошук.
- **Картка «Категорія» у Стрічці (Feed)** (ідея власника, 2026-11-24; станом на 2026-12-01 upstream у v0.3.0 переробив картки Стрічки: розмір і повний екран, тож ідея чіпляється за рухомий код і перед початком її варто оцінити заново; після прогалин мозаїки, релізу й плиток на столі, разом із ними). У налаштуваннях Стрічки → «Картки» новий пункт: вибрати одну чи кілька категорій; кожна показується в Стрічці як плитка з мозаїки (ті самі розміри й меню довгого натискання), тап відкриває категорію. Ідея: одна спільна плитка (`CategoryTileCard` і її розкладка) для сторінки категорій, столу й Стрічки, без копій коду; плитки на столі й ця картка діляться тим самим кодом. Зберігання: у налаштуваннях Стрічки (потрапляє в бекап), старі збірки мають пропускати невідоме. Перед кодом: план і діаграма, потім слово власника.

## Що лишилось

- **Розширені налаштування категорій і папок (затверджено власником), стан.** A (налаштування категорії, PR #18), B (розмір плитки, великі іконки, PR #19), D (PR #20, «+» і «папки на весь екран» на екрані категорії) і C (налаштування окремої папки, PR #21) зроблено, чекають перевірки на пристрої. Не зроблено з C: сортування для кожної папки окремо (для категорій воно є в PR A), «+» у самому вікні папки. Червоні крапки сповіщень на плитках окремим PR.
- **Ландшафт: більше колонок (на потім, 2026-11-23).** В альбомній орієнтації сітка категорій лишається в 4 колонки, тож плитки виходять дуже великими (звичайна ~900 px завширшки на емуляторі 2400×1080, велика 2×2 займає весь рядок). Це зручність, не поломка: у ландшафті брати більше колонок за шириною екрана. Знайдено емуляторним прогоном.
- Док до 9 сторінок уже на `main`: [PR #9](https://github.com/bezeza/Kilonova/pull/9), коміт `03b78a6` (`DOCK_PAGES_MAX = 9`). Це була перша половина PR #1.
- Вирішити долю PR #1: його «скидання порядку» вже частково на `main`, див. вище.
- Дати форку власний `applicationId`, щоб release не збігався з upstream.
- Прибрати зайві гілки. `dev` повністю входить у `main`. `feature/more-dock-pages-and-reset-folder-order` і `translations-uk-ru-odesa` тепер у `main` через PR #5 (squash). Назва `ccr-*` у репозиторії не розшифрована. Видаляти гілки лише після підтвердження власника.

Заплановане місце для нового коду форка — пакет `com.supernova.launcher.fork` і один виклик `ForkHooks.attach(this)`, описані вище. Виклик `ForkHooks.attach(this)` уже стоїть наприкінці `LauncherActivity.onCreate`.

### Плитка (PR 2)

Плитка `fork:frequent` (4×4 за замовчуванням) — віртуальна група, як `fork:other-apps`: складається в `DrawerController.categoriesData`, її розмір і клітинку зберігає `categoriesOptions` (ключ у `KEPT_KEYS`). Склад топу рахується при відкритті шухляди (`prepareContent` → `openFrequent`), а показується при наступному. Поки топу нема, плитка пише «Збираю статистику…» або «Поки що немає даних». Перше ввімкнення (запису плитки ще нема) один раз ставить її нагору 4×4 і зсуває інші вниз (`placeFrequentFirst`); далі вона не рухається сама, повторне ввімкнення лишає її там, де вона була. Перемикач — у «Шухляда» (`ForkSettings.frequentRow`). У меню плитки: «Скинути приховані» (з підтвердженням). У меню застосунка на екрані «Часті»: «Не показувати в Частих» (`FrequentMenu`, один делегат у `showDrawerItemMenu`, позначено `Fork`). Виключені застосунки — Pref `frequentExcluded` (йде в бекап).

## «Додати в категорію…» (меню застосунка в шухляді)

Рядок меню застосунка (раніше «У папку…», один вибір) тепер відкриває `fork/categories/CategoryPicker`: усі папки з галочками, застосунок може бути в кількох. Переміщення — зняти галочку зі старої. `LauncherViewModel.setAppFolders` пише все одним записом через `CategoryMembership.apply`; змінена розумна папка стає користувацькою. Вкладки не чіпаються.

## «Змінити стиль» (майстер першого запуску)

Рядок нагорі вкладки «Стиль» запускає той самий майстер, що й «Швидкий старт» у бекапі (`actions.quickStart`, `EXTRA_RERUN`). У бекапі лишається теж.

## Свайп вкладок у режимі «Категорії»

Сусідня вкладка, що їде за пальцем (upstream v0.3.0), — це звичайний список; коли вкладка «Усі» — плитки, їде їхня картинка (`fork/categories/TileSnapshot`, знімається при виході з плиток). Поки знімка нема (шухляду відкрито на іншій вкладці), вкладка перемикається при відпусканні, як було.

## Нещодавно встановлені: статус і «Не показувати тут» (B1)
- Ряд показується завжди, коли він увімкнений. Порожній: підпис «Тут з'являтимуться щойно встановлені застосунки».
- Довгий тап по іконці в ряду → меню застосунка з «Не показувати тут» (`Pref.recentExcluded`, ключ застосунка як у «Частих»).
- Довгий тап по картці ряду → «Скинути приховані» (з підтвердженням), коли є що скидати.
- Код: `fork/categories/RecentMenu.kt` (делегат у `showDrawerItemMenu`), `CategoryRow.Recent.note`, `CategoryEdits.onRecentApp/onRecentReset`.

## Перший запуск і оновлення: коротка картка «Що нового»

Свіжа установка й оновлення тепер бачать один раз (на кожне підвищення `WelcomePlan.NEWS`) коротку картку «Що нового» з кнопкою «Показати тур». Довгий тур сам більше не відкривається: він за кнопкою на картці й у «Про форк». Текст — `fork_changes` у `strings_fork.xml`.

## Debug-збірка: нові фішки ввімкнені

При першому запуску debug-збірки (`.debug`) `fork/debug/DebugDefaults` один раз вмикає стиль «Категорії», сторінку категорій на головному екрані та плитку «Часті» (потім усе лишається як ти поставив; новий список → підняти `VERSION`). У релізі нічого не робить (перевірка FLAG_DEBUGGABLE).

## Значки рядка стану: типово «Автоматично»
Типове значення «Колір іконок рядка стану» — за шпалерами (`StatusBarIcons.WALLPAPER`), а не за темою: на темних шпалерах зі світлою темою годинник і значки не читались (відгук власника). Хто сам вибрав інше значення, у того воно лишається. Кнопки навігації не змінені.


## Готові категорії в «Нова категорія»
«Нова категорія» (меню плитки, долгий тап по порожньому місцю плиток) спершу показує список: «Своя назва…» і стандартні категорії (Ігри, Соцмережі тощо) з кількістю знайдених застосунків. Вибрана одразу створюється з ними як власна категорія. Розкладання те саме, що в smart folders (`AppCategories` + `ForkSmartApps`); застосунки з власних папок не забираються; назви, які вже є, і порожні категорії не пропонуються. Код: `fork/categories/ReadyCategories.kt`.


## Кнопка «+ Нова категорія» під плитками
Відгук власника: де створити категорію, не видно (були лише довгі тапи й налаштування). Тепер під плитками рядок-кнопка на всю ширину (`CategoryRow.NewCategory`): назва → список застосунків; нічого не відмічено → категорії не буде. Те саме в «Додати в категорію…» (меню застосунка): кнопка зберігає галочки, створює категорію з цим застосунком і відкриває вибір решти (він уже відмічений); пункт є й тоді, коли категорій ще немає.


## Плитка категорії на робочому столі (D1)
- Довгий тап по плитці категорії в меню → «На робочий стіл»: плитка 2×2 на поточній сторінці, інакше на першій з місцем, інакше на новій. Тап по великій іконці запускає застосунок, тап по назві, куту чи тлу відкриває картку категорії; довгий тап — меню («Прибрати») і перетягування.
- Дані: `LauncherItem` типу FOLDER з необов'язковим `categoryId`, без власних членів, `spanX = spanY = 2` (механіка великого значка). Старий бекап без поля читається. Плитки-сироти (`categoryId` неіснуючої категорії) прибираються під час запуску лаунчера; до того така плитка показує «Порожньо».
- У плитку нічого не кладеться, у док і теки вона не йде. Видалення категорії прибирає її плитки, «Скасувати» повертає (`fork/categories/HomeTileKeeper`).
- Код: `fork/categories/HomeTiles.kt`, `HomeTileView.kt`, `HomeTileKeeper.kt`; хуки в upstream-файлах позначені `Fork`.
- Поки немає значків сповіщень на плитці.

## Плитка категорії: 4×2 і додавання зі столу (D2)
- Довгий тап по порожньому місцю столу → режим редагування → кнопка «Категорія» (поруч зі шпалерами й налаштуваннями) → список категорій; плитка 2×2 на поточній сторінці. Перший рядок «＋ Нова категорія»: готова або своя (назва → застосунки; нічого не відмічено — нічого не створюється), і її плитка одразу стає на стіл.
- Меню плитки: ті самі сім розмірів і вибір кількості великих іконок, що в меню плитки праворуч (`TileMenu.choices`, `TileChoices`): 1×1, 2×1, 2×2, 2×4, 4×2, 4×1, 4×4; пропонуються ті, що вміщаються в сітку. Розмір читається з `spanX/spanY`, кількість великих — `LauncherItem.tileLarge`. Місце: на тому ж, якщо вільно; інакше сусіди відсуваються; інакше найближче вільне на сторінці. На сітці вужчій за 4 колонки пункту нема, а широка плитка там стає 2×2.
- `LargeIcons` не змінювався: плитка зі `spanX = 4` проходить як великий значок, а прямокутність враховано в `WorkspaceGeometry.refit` і в приземленні після перетягування.

## Плитка «Часті» на робочому столі (D3)
- «На робочий стіл» у меню плитки «Часті», а також «Часті» першим рядком у списку кнопки «Категорія» (коли «Часті» ввімкнені). 2×2 або 4×2.
- Це та сама плитка з `categoryId = fork:frequent`. Список той самий, що в меню: він перераховується, коли відкривають меню застосунків, плитка лише читає його (`FrequentStore.changes`).
- Тап по назві, куту чи тлу відкриває меню з екраном «Часті».
- «Часті» вимкнули → плитка прибирається, як при видаленні категорії.

## «Нещодавно встановлені»: обрізані значки
Висота рядка мозаїки запам'ятовується за «видом» рядка. Якщо її вперше виміряно, поки застосунки не завантажились (у рядку лише підпис), значки, що з'явились потім, обрізались (відгук власника, сторінка категорій на столі). Тепер рядок із підписом і рядок зі значками — різні види (`RecentLayout.kind`).

## Розмір плитки перетягуванням за кут (стіл)
- Довгий тап по плитці категорії на столі → меню, а в куті картки дуга (та сама `CornerArc`, що й праворуч). Палець на дузі й рух: контур показує розмір і місце, які дістане плитка (`HomeTiles.resized`, найближчий із семи, що вміщаються в сітку), відпущено — записано. Меню не лягає на дугу (`MenuSpot`). Під замкненим столом дуги нема.
- Код: `fork/categories/HomeTileCorner.kt`; хуки з позначкою `Fork`: `LiveDragController.routeGesture` (один виклик), `SupernovaPopupMenu` (`keepClear`, `doOnClosed`). `dispatchTouchEvent` в `LauncherActivity` не змінено.

## Реліз v0.3.0-fork.1
Версія в коді (`versionCode 3001`), нотатки `fastlane/metadata/android/{en-US,uk,ru-RU}/changelogs/3001.txt`, картка «Що нового» (`fork_changes`, `WelcomePlan.NEWS = 3`). APK підписує й публікує власник; перед публікацією перевірити оновлення поверх v0.2.9-fork.1.

## «Куди покласти?» на щойно встановленому (B2)
- У ряду «Нещодавно встановлені» застосунок, якого ще ніде нема (ні в категорії, ні на столі, ні в доку), має значок «+» біля іконки. Тап по «+» → галочки: «На головний екран» (якщо стіл не замкнений) і категорії, кнопка «＋ Нова категорія». Після вибору «+» зникає. Тап по самій іконці, як і раніше, запускає застосунок. Для приватного простору «+» нема.
- Код: `fork/categories/WhereToPut.kt`, значок у `CategoriesAdapter.RecentHolder`; в upstream-файлі лише `DrawerController` (позначено `Fork`).

## Плитка на тісній сітці
Плитка категорії, якій на сторінці нема місця у своєму розмірі (сітку зменшили, бекап з іншої сітки), показується меншою (найбільший із менших розмірів, що вміщається), а не лягає поверх значків. Плитки розставляються після значків, бо тільки вони вміють стискатись. Збережений розмір не міняється, доки стіл не відредагували. Якщо нема жодної вільної клітинки, поведінка як в оригіналі. Код: `HomeTiles.shapesOn`, `WorkspaceGeometry.refit` (позначено `Fork`).

## Картка плитки на столі займає всі свої клітинки
Раніше картка мала власну форму (квадрат тощо) і стояла посередині клітинок, тож на сітці з високими клітинками під нею лишалась смуга, яка виглядала вільною, але належала плитці. Тепер картка така, як її клітинки (мінус назва), значки по центру. Тільки стіл (`HomeTileView`, `CategoryTileCard.fillHeight`); мозаїка в меню застосунків не мінялась.

На високій картці (клітинки вищі за форму розміру в 1,2 раза й більше) значки розкладаються за формою картки (`HomeSlots`): пів клітинки стола на колонку, рядів скільки влазить, великі (2×2) зверху, кожна інша клітинка теж запускає застосунок, а якщо всі не влазять, остання клітинка — куточок із чотирьох малих. Розмір 1×1 і картки звичайної форми не мінялись.

## Будь-який розмір плитки на столі
Дуга дає будь-яку кількість цілих клітинок, від 1×1 до всього стола (`TileResize.cellsFor`, `HomeTiles.resizedTo`); у меню лишаються сім розмірів і «На весь стіл», а нестандартний розмір підписано як «3×3». Значки нестандартної плитки розкладаються за формою картки (`HomeSlots`); вузька (1 клітинка в ширину чи висоту) без великих значків, доки їх не вибрати. 1×1 на високій клітинці показує більше мініатюр (до 12), тап відкриває категорію. На меншій сітці плитка стискається до найбільшого меншого прямокутника. Бекап: ті самі `spanX/spanY`; стара версія покаже нестандартний розмір як звичайну картку посередині своїх клітинок. `LargeIcons.isLargeIcon` враховує плитку 1×N (позначено `Fork`). Мозаїка в меню застосунків не мінялась.
Дуга біля краю екрана виключена з системного жесту «Назад» (`systemGestureExclusionRects`), інакше широку плитку не стиснути.

## Реліз v0.3.0-fork.2
Версія в коді (`versionCode 3002`), нотатки `fastlane/metadata/android/{en-US,uk,ru-RU}/changelogs/3002.txt`, рядок `fork_changes` (перший пункт: будь-який розмір плитки). `WelcomePlan.NEWS` лишається 3: картка «Що нового» вдруге не показується. У випуск входять PR #65–#68: «Куди покласти?», плитка на тісній сітці, картка займає свої клітинки, будь-який розмір плитки й виправлення жесту «Назад» біля правого краю. APK підписує й публікує власник.

## Тести на емуляторі (CI, `ui-tests`)
Друга задача CI запускає `app/src/androidTest` на свіжому емуляторі (API 34). З 2026-12-07 її збій робить увесь запуск CI невдалим (`continue-on-error` прибрано). Тести перед початком завершують перший запуск і позначають картку «Що нового» баченою (`FirstRun.kt`), бо інакше UiAutomator бачить вікно картки, а не стіл. На телефоні в роботі це нічого не пише. Швидкість відпускання тягнення шухляди на емуляторі читається як 0: події приходять рідше ніж раз на 40 мс, і `VelocityTracker` вважає, що палець зупинився. Тому тест тягне за середину екрана (шухляда відкривається за відстанню, а не за швидкістю). Повільний емулятор може давати збої; такий тест треба виправляти, а не пропускати.

## Гонка при старті: `appListCache` (2026-12-02)
`LauncherViewModel.appListCache` (upstream, «Performance batch 3») був оголошений нижче за `init`-блоки, які запускають стартове сканування на робочому потоці. Якщо потік діставався поля раніше, ніж конструктор, виходив `NullPointerException` у `runStartupScan` і падіння на старті; рідко, але CI-емулятор його зловив. Поле переставлено вгору, над `init` (позначено `Fork`). **При синхронізації з upstream:** якщо поле знову опиниться нижче за `init`, поставити його назад; якщо upstream виправить це сам, прибрати наш рух.

## Кеш іконок віддається при нестачі пам'яті (2026-12-02)

`fork/memory` (`TrimPolicy`, `MemoryTrim`). Кеш іконок у `AppCatalog` займає до восьмої частини купи (до 64 МБ), і його ніщо не звільняло: лаунчер, що живе позаду інших застосунків, тримав усе. Тепер `MemoryTrim`, один раз на `Application` (з `ForkHooks.attach`), слухає `onTrimMemory`. Просто сховане вікно (`UI_HIDDEN`) нічого не коштує: іконки лишаються, повернення миттєве. Справжній тиск зменшує кеш: `RUNNING_LOW` лишає половину, `RUNNING_CRITICAL` і `MODERATE` чверть, `COMPLETE` нічого. Скинуте малюється знову за потреби.

В upstream-файлі одна зміна: метод `AppCatalog.trimIconCache(keepFraction)` (позначений `Fork`). Він лише викликає `LruCache.trimToSize`, на відміну від `clearIconCache` не чіпає ні пак іконок, ні дисковий кеш. Правило рівнів у чистій функції `TrimPolicy` з тестом.

## Реліз v0.3.0-fork.3

`versionCode` 3003, `versionName` `v0.3.0-fork.3`. Лише стабільність, нових функцій немає: виправлена гонка при старті (`appListCache`, PR 75) і кеш іконок, який віддається при нестачі пам'яті (`fork/memory`, PR 78). Зміни для fastlane лежать у `changelogs/3003.txt` (en-US, uk, ru-RU). Збірку підписує власник ключа, ключ у репозиторій не потрапляє.

## Своє сховище F-Droid (2026-12-02)

`tools/fdroid` (`make_repo.sh`, `README.md`, `metadata`). Форк не може потрапити в головний F-Droid (той самий ідентифікатор пакета, що й в оригіналу), тож є власне сховище на GitHub Pages: `docs/fdroid/repo`. APK лишаються з підписом релізу, ключ сховища (лише індекс) лежить у `~/fdroid-supernova`, поза репозиторієм. Посилання з відбитком і порядок нового релізу в `tools/fdroid/README.md`. Саме сховище публікується окремим PR після `v0.3.0-fork.3`.

## Назва: Kilonova (2026-12-02)

Застосунок і проєкт тепер називаються **Kilonova** (форк Supernova, автор оригіналу tanujnotes). Змінено лише те, що бачить користувач: `app_label` і `app_name` у `strings.xml`, рядки англійською, українською й російською (116 рядків, у тому числі `tools/uk.txt` і `tools/ru.txt`, щоб генерація не повернула стару назву), заголовок README, `fastlane/en-US/title.txt`, опис сховища F-Droid, шаблон повідомлення про помилку. Згадки оригіналу лишені як були: «На основі Supernova v0.3.0», `Оригінал: tanujnotes/Supernova`, посилання на PRIVACY оригіналу, імпорт копії «Kilonova чи Supernova».

**Не змінено навмисно:** `applicationId` і `namespace` `com.supernova.launcher` (оновлення поверх і дані користувачів), рядки іконпаків, ключ підпису, теги журналу `Supernova`, посилання на репозиторій `bezeza/Kilonova` (до самого перейменування на GitHub; воно потім лишить перенаправлення). Файли копій із 2026-12-11 називаються `Kilonova_<версія>_<дата>.json` і `kilonova-weekly-<дата>.json` (копія впізнається за вмістом, тож старі файли відновлюються; старі щотижневі `supernova-weekly-*` і далі прибираються за датою). Під час синхронізації з upstream нові рядки з назвою `Supernova` у `strings.xml` та `tools/*.txt` треба міняти на `Kilonova` вручну.

## Своя іконка застосунку (2026-12-02)

Біла іскра на чотирьох плитках мозаїки (синя, червона, бірюзова, бурштинова) замість червоно-синьої іскри оригіналу. Шари адаптивної іконки: `ic_launcher_fork_bg`, `ic_launcher_fork_fg`, `ic_launcher_fork_mono` (для тем Android 13+). В upstream-файлі змінено лише `mipmap-anydpi/ic_launcher.xml` (три посилання). Старі `ic_launcher_spark` і `ic_launcher_spark_mono` лишені без змін (позначені `tools:ignore="UnusedResources"`), щоб синхронізація йшла чисто. Значок налаштувань (`ic_launcher_settings`, шестерня) і логотип майстра першого запуску не чіпані. У `fastlane` оновлено `en-US/images/icon.png`.

## Тести на емуляторі: головний екран «не малюється» (2026-12-02)

Приблизно кожен третій запуск `ui-tests` втрачав перший тест (`LayoutEditTest.anIconDragsToAFreeCell`, «the home screen didn't draw»). Збої були й до кеш-тріммінгу, тож він ні до чого. З logcat збійного запуску видно: лаунчер намалювався за ~1 с (`Displayed`, `Fully drawn`), а `workspacePager` тест не бачив і через 90 с, навіть після повторного запуску. Тож це не повільний холодний старт, а щось, що закриває вікно чи не потрапляє в дерево UiAutomator (причину не з'ясовано). Тому: очікування 45 с, `launchHome` у `FirstRun.kt` посилає запуск ще раз, а на збої повідомлення містить `describeScreen`: активний пакет, пакети й тексти з дерева вікон. Наступний збій у звіті CI покаже, що було на екрані. Лише тести, застосунок не змінено.

## Тести на емуляторі: «Pixel Launcher isn't responding» (2026-12-02)

Знайдено справжню причину збоїв `ui-tests`. Діагностика з попереднього PR у звіті CI показала екран: `foreground=android, packages=[android, com.android.systemui]`, тексти «Pixel Launcher isn't responding», «Close app», «Wait». Штатний лаунчер емулятора CI від повільності зависає, а системний діалог закриває будь-яке вікно, зокрема наше; лаунчер при цьому намальований за ~1 с, тест його просто не бачить (тому ні 20, ні 45, ні 90 с не допомагали). На емуляторі `launchHome` вимикає діалоги помилок (`settings put global hide_error_dialogs 1`), а якщо діалог усе ж з'явився, тисне «Wait». На телефоні нічого не пишеться. Лише тести, застосунок не змінено.

## Репозиторій: bezeza/Kilonova (2026-12-02)

Репозиторій перейменовано з `bezeza/Supernova` на `bezeza/Kilonova` (він, як і раніше, форк `tanujnotes/Supernova`). GitHub перенаправляє старі адреси репозиторію, релізів і git (301), тож старі посилання й remote працюють. Адреса GitHub Pages змінилась на `https://bezeza.github.io/Kilonova/`; стара `.../Supernova/` більше не відповідає. Тому сховище F-Droid перезібране з новою адресою (APK і ключ сховища ті самі, відбиток не змінився), а посилання в README, презентації, довідці в застосунку, AGENTS.md і `tools/fdroid` оновлено. Команди `gh` тепер з `-R bezeza/Kilonova`.

## Власний пакет: io.github.bezeza.kilonova (2026-12-02)

`applicationId` форка тепер `io.github.bezeza.kilonova` (debug: `.debug`). Оригінальний Supernova (`com.supernova.launcher`) і Kilonova можна тримати на одному телефоні. `namespace` (імена класів) лишається `com.supernova.launcher`, як і рядок іконпаків `com.supernova.launcher.APPLY_ICON_THEME`. Для Android це новий застосунок: оновлення поверх форка до `v0.3.0-fork.4` не буде, дані переносяться експортом і імпортом копії (див. README і `docs/testing/manual-test-plan.md`, розділ 7). У коді змінено лише `applicationId` у `app/build.gradle.kts` (все інше береться з `${applicationId}`). Метадані сховища F-Droid перейменовано на `tools/fdroid/metadata/io.github.bezeza.kilonova.yml`.

## Док до 15 значків (2026-12-02)

Стеля повзунка «кількість у доку» з «Labs → Big grid size» піднята з 12 до 15 (`GridLimits.DOCK_BIG`): користувач 4PDA на широкому екрані ТВ-боксу просив 15. Без цього режиму максимум лишається 7. Ранги значків у доку зберігаються як сторінка × кількість + слот, тож підвищення стелі збережені розкладки не змінює. Тест `DockLimitTest`.

## Реліз v0.3.0-fork.4

`versionCode` 3004, `versionName` `v0.3.0-fork.4`. Перший реліз під назвою Kilonova і власним пакетом `io.github.bezeza.kilonova`: нова іконка й назва, док до 15 значків (Labs, Big grid size), стабільніші тести на емуляторі. Оновлення поверх форка до fork.4 не буде (інший пакет): експорт копії, встановлення Kilonova, імпорт, видалення старого. Опис змін у `fastlane/.../changelogs/3004.txt` (en-US, uk, ru-RU). Збірку підписує власник ключа або я за його дорученням без читання ключа.

## Сховище F-Droid під новий пакет (2026-12-02)

`docs/fdroid/repo` перезібране з APK `v0.3.0-fork.4` (пакет `io.github.bezeza.kilonova`, `versionCode` 3004, підпис релізу `8bb059fd…`, SHA-256 APK `83a8341c…dc42`). Старий пакет `com.supernova.launcher` (fork.3) зі сховища прибрано. Ключ сховища той самий, відбиток не змінився. PR зливається разом із публікацією релізу, бо після цього APK стає публічним.

## Значок налаштувань під нову іконку (2026-12-02)

`ic_launcher_settings` (запис «Налаштування» у меню застосунків і на свіжому столі) тепер біла шестерня на тих самих чотирьох плитках, що й іконка застосунку: шари `ic_launcher_fork_gear_fg` і `ic_launcher_fork_gear_mono` (для тем Android 13+), фон `ic_launcher_fork_bg`. Старий `ic_launcher_gear` (червоно-синя шестерня оригіналу) лишено без змін з `tools:ignore="UnusedResources"`, щоб синхронізація йшла чисто. В upstream-файлі змінено лише `mipmap-anydpi/ic_launcher_settings.xml`.

## Метадані для IzzyOnDroid і F-Droid (2026-12-02)

`fastlane/metadata/android`: власні `title`, `short_description` (до 80 знаків) і `full_description` для en-US, uk і ru-RU (раніше короткий і повний опис були копією оригіналу, а форк у IzzyOnDroid має мати свої), новий набір скрінів у `en-US/images/phoneScreenshots` (7 PNG 720×1440, співвідношення рівно 2:1: перевірка F-Droid вимагає не більше 2:1, наші попередні 540×1200 не проходили) і `featureGraphic.png` 1024×500. Старі скріни оригіналу (`1.jpg`, `2.jpg`) прибрано. Зображення збирає `tools/make_fastlane_images.py` з повнорозмірних знімків емулятора (обрізає рядок стану й панель навігації). Журнали змін (`changelogs/<versionCode>.txt`) не довші за 500 байт.

## Тести на емуляторі: опис екрана і в `SmokeTest` (2026-12-02)

Після вимкнення діалогу «isn't responding» `ui-tests` падають рідко (1 із ~11 запусків проти кожного третього). Єдиний збій після цього: `SmokeTest.aSwipeUpOpensTheDrawerAndBackClosesIt`, «the drawer didn't close» за 95 с, без опису екрана. Тепер і ці перевірки (меню відкрилось / закрилось, Налаштування відкрились) на збої пишуть `describeScreen`: активний пакет, пакети й тексти з дерева вікон. Лише тести.

## Логотип на першому екрані (2026-12-02)

Сторінка «Welcome to Kilonova» в майстрі першого запуску показувала логотип оригіналу (червоно-синя іскра з будиночком). Тепер це іконка Kilonova: чотири заокруглені плитки (синя, червона, бірюзова, бурштинова) з білою іскрою посередині. Змінено лише вміст `res/drawable/ic_onboarding_logo.xml`, розмітка не чіпана. Той самий логотип стоїть і над заголовком екрана вибору мови (`ForkLanguageActivity`), найпершого при першому запуску.

## Меню: зрозуміліші підписи й безпечніший порядок (2026-12-02)

Меню плитки в меню застосунків (порядок змінено 2026-12-11, див. «Компактне меню плитки»): **Open → Add to home screen → Tile settings → Category menu → New category → Close gaps → Reorder tiles** (у «Частих»: Open → Add to home screen → Restore removed apps → New category → Close gaps → Reorder tiles). Підписи (en / uk / ru): «Options…» стало «Tile settings / Налаштування плитки / Настройки плитки» (це діалог із сортуванням, розміром, великими іконками й приховуванням); «Folder menu…» стало «Category menu / Меню категорії / Меню категории» (звичайне меню групи з оригіналу, без трикрапки; кнопка ⋮ на екрані категорії тепер зветься «More options / Більше параметрів / Ещё», щоб дві різні дії не мали одну назву); «Compact» стало «Close gaps / Прибрати проміжки / Убрать промежутки» (прибирає порожні клітинки); «Arrange tiles» стало «Reorder tiles / Розставити плитки / Расставить плитки» (режим перетягування); «Do not show here» стало «Hide from this row / Прибрати з цього рядка / Убрать из этой строки» (лише з рядка нових); «Reset hidden» стало «Restore removed apps / Повернути прибрані / Вернуть убранные»; «Add to home screen» стало «Add to Home» (як у оригіналу, щоб один пункт не мав двох назв).

В меню застосунка в меню застосунків «Uninstall» тепер останній рядок, під «Edit», «Hide from drawer» і додатковими рядками (одна зміна в `LauncherActivity.showDrawerItemMenu`, позначена `Fork`). Решта порядку не змінена. Не чіпано: «Remove» першим у меню застосунка на столі (оригінал).

## Клавіатура не вискакує при відкритті меню (2026-12-02)

`drawerAutoKeyboard` за замовчуванням тепер `false` (`Models.kt`, позначено `Fork`): при відкритті меню застосунків пошук не отримує фокус і клавіатура не закриває пів мозаїки плиток. Увімкнути можна в налаштуваннях меню застосунків («Показувати клавіатуру при відкритті»). Збережене явне значення (в тому числі з імпортованої копії) діє як раніше; змінюється лише значення за замовчуванням для тих, хто його ніколи не чіпав. Оригінал мав увімкнено.

## Розміри плитки: одна система й зрозуміліше меню (2026-12-02)

Знайдено розходження: меню плитки писало «Big · 4×4» (клітинки дошки), а діалог «Tile settings» той самий розмір «Big (2×2): four tiles» (плитки), а «Tall» то 2×4, то (1×2); в uk/ru ще й різні назви в меню й діалозі («Мала» і «Маленька», «Широка» і «Подвійна»). Тепер скрізь **«назва · ширина×висота в клітинках дошки 4×4»**, назви як у меню. «Велика»/«Big» перейменовано на **«На всю ширину» / «Full width»**, щоб «велика» лишилось лише для іконок; підписи іконок: «Великих іконок: 3», «Без великих іконок», у смузі «Іконок у смузі: 4/5» (так само en і ru). Порядок піктограм за площею: **Small, Half, Normal, Strip, Tall, Wide, Full** (1, 2, 4, 4, 8, 8, 16 клітинок). Піктограми розмірів тепер із блідою сіткою 4×4, а заповнений відбиток плитки лягає рівно на клітинки. Під піктограмами показується назва тієї, на якій палець (для обох рядків), а після відпускання підпис знову такий, як у плитки. Змінено `TileMenu.kt`, `TileChoices.kt`, `strings_fork.xml` (три мови), сім піктограм `ic_fork_size_*`.

## F-Droid на видноті й стартова сторінка (2026-12-02)

README (три мови) і кнопки нагорі тепер ведуть на власне сховище F-Droid форка (`https://bezeza.github.io/Kilonova/fdroid/repo`) із відбитком ключа сховища; прямо сказано, що це не головний каталог F-Droid. Додано `docs/index.html` (корінь `bezeza.github.io/Kilonova/` раніше віддавав 404): коротка сторінка з посиланнями й переходом на презентацію. Поле Website і теми репозиторію на GitHub оновлені окремо (налаштування репозиторію, не в git).

## Донат: куди кинути на каву (2026-12-02)

`.github/FUNDING.yml` прийшов з форком і вів кнопку «Sponsor» на сторінці репозиторію до **автора оригіналу** (`github: tanujnotes`, `buy_me_a_coffee: tanujnotes`). Тепер там одне посилання: банка Monobank власника (`custom`). Те саме посилання додано в метадані сховища F-Droid (поле `Donate` у `tools/fdroid/metadata`), тож клієнт F-Droid показує кнопку «Пожертвувати»; у README воно було й раніше (рядок нагорі й розділ «Підтримати»). Автор оригіналу згаданий у подяках README; за бажанням його посилання можна додати другим у `custom` (там до чотирьох).

Крипто (2026-12-02): додано **USDT у мережі TRON (TRC-20)**, адреса власника `TPgnqxC4VuKwbFXtJAjd9JEarvongrYfuM` (структуру й контрольну суму base58check перевірено, QR розпізнається назад у ту саму адресу; належність гаманця перевірити неможливо, її підтверджує власник). Адреса стоїть у README (три мови, з першими й останніми шістьма символами для звірки) і на `docs/donate.html` разом із QR (`docs/donate/usdt-trc20.png`); кнопка «Sponsor» веде на банку й на цю сторінку. Якщо адресу колись змінюють, міняти в усіх трьох місцях і перегенеровувати QR.

## Нові скріни README й афіша (2026-12-02)

`docs/screenshots` перезнято на збірці Kilonova (нова іконка й шестерня видно в меню та на столі): `1-mosaic`, `2-tile-menu`, `3-open-category`, `4-pick-large-icons`, `5-home-tiles`, `6-home-tile-menu`, `7-beside-supernova` (системне вікно вибору домашнього лаунчера, де Kilonova й старий форк стоять поруч). Афішу `hero.png` зібрано `tools/make_hero.py` з п'яти з них. Презентація (`docs/presentation`) тепер бере `5-home-tiles.png`. У кадрах підписи debug-збірки («Kilonova Debug», «Debug Settings»), бо знято debug-пакет на емуляторі. Лише документи, застосунок не змінено.


## Реліз v0.3.0-fork.5

`versionCode` 3005, `versionName` `v0.3.0-fork.5`. Зібрано з PR 93–100: логотип на першому екрані й виборі мови, зрозуміліші підписи й порядок меню, клавіатура в меню застосунків вимкнена за замовчуванням, зрозуміліші розміри плиток, нові скріни й афіша, README з F-Droid і сторінка `docs/index.html`, донат (`docs/donate.html`). Нові функції не додавались. Опис змін у `changelogs/3005.txt` (en-US, uk, ru-RU). Рядок «Часто використовувані» лишається відкладеним (власник відмовився 2026-11-25).

## Меню порожнього місця на дошці (2026-12-03)

Довге натискання на порожньому місці серед плиток тепер відкриває коротке меню (`CategoriesController.openBoardMenu`, те саме `TileMenu` без розмірів): «Нова категорія» (плитка стає в натиснуту клітинку, як і раніше), «Розставити плитки», «Прибрати проміжки», «Налаштування лаунчера». Раніше натискання одразу починало нову категорію. Нових рядків і змін в upstream-файлах немає. Прохання власника, попри правило аудиту «без нових функцій».

## Реліз v0.3.0-fork.5.1

`versionCode` 3006, `versionName` `v0.3.0-fork.5.1`. Одна зміна після fork.5: меню на порожньому місці серед плиток (PR 104). Опис у `changelogs/3006.txt` (en-US, uk, ru-RU).

Нумерація (рішення власника 2026-12-03): дрібна зміна додає третє число (`fork.5.1`, `fork.5.2`), помітний набір змін піднімає `fork.N` (`fork.6`). `versionCode` росте на 1 з кожним релізом.

## Нові скріни (2026-12-03)

`docs/screenshots` і картинки fastlane перезнято на релізній збірці `v0.3.0-fork.5.1`: темна тема, повна дошка категорій різних розмірів, без підписів debug. `7-beside-supernova` прибрано. `hero.png` зібрано `tools/make_hero.py`. Лише документи, застосунок не змінено.

## Назва вкладки «Все» і розмір тексту вкладок (2026-12-03)

Прохання з 4PDA. У «Меню застосунків» два рядки: назва вкладки «Все» (порожня = перекладена) і розмір тексту вкладок (за замовчуванням, 12–20 sp). Одна настройка `drawerTabOptions` (JSON), код у `fork/tabs`. У файлах upstream лише короткі делегати з позначкою `Fork`.

## Реліз v0.3.0-fork.5.2

`versionCode` 3007. Назва вкладки «Все» і розмір тексту вкладок (PR 110). Опис у `changelogs/3007.txt`.

## Рівномірний док (2026-12-03)

Перемикач «Іконки доку рівномірно по ширині» (`dockSpread`, типово вимкнений). У спокої порожні місця доку ховаються (`GONE`), тож іконки ділять ширину порівну; під час перетягування всі місця повертаються. Збережені місця не міняються. У ландшафті на телефоні такий док має власний рядок на всю ширину, а пошук стає окремо. Код у `fork/dock`. Ідея з форка [toxictrace](https://github.com/toxictrace/Supernova) (AGPL-3.0); там іконки зсуваються через `translationX`, тут свій код.

## «Перейменувати» в меню вкладки «Все» (2026-12-03)

Утримання вкладки «Все» в меню застосунків відкриває її меню; там тепер є «Перейменувати» (той самий діалог, що й у налаштуваннях). Порожня назва повертає перекладену.
Також «Все» тепер стоїть першою в списку «Вкладки» на екрані груп меню: натискання перейменовує (`fork/tabs/AllTabHolder`).

## Надійність копій (2026-12-03)

Автокопія пишеться через `fork/backup/SafeWrite` (поряд, `fsync`, перейменування). У Android-бекап і перенесення на новий телефон не потрапляють `auto_backups/`, `weekly_backups/` і `supernova_crash.log`; самі налаштування й розкладка потрапляють, як і раніше. Проблеми знайдено, порівнюючи з форком toxictrace.

## Реліз v0.3.0-fork.5.3

`versionCode` 3008. Рівномірний док (PR 113), надійність копій (PR 114), перейменування вкладки «Все» там, де керують вкладками (PR 115). Опис у `changelogs/3008.txt`.

## Плитки без підкладки (2026-12-03)

Перемикач `tilesNoPlate` (типово вимкнений) у налаштуваннях меню, поруч з іконками категорій: плитки в меню та на столі малюються без сірої підкладки.

## «Налаштування віджета» в стрічці (2026-12-04)

Меню картки з віджетом має пункт «Налаштування віджета», якщо віджет підтримує переналаштування (як на робочому столі). Правки позначені `Fork` у `FeedCardRoutes` і `WidgetController`. З синхронізацією upstream v0.3.5 цей пункт прийшов з upstream (#417), тож власний код форку прибрано.

## Реліз v0.3.0-fork.5.4

`versionCode` 3009. Плитки без підкладки (PR 119) і «Налаштування віджета» в стрічці (PR 120). Опис у `changelogs/3009.txt`.

## Відступ під вкладками і стрибок при гортанні (2026-12-04)

Відгук із 4PDA. Без «Кнопок сортування» під верхньою панеллю вкладок лишається проміжок 12 dp. Сусідня вкладка під час свайпу тепер малюється з місцем під шапку, навіть якщо її ще не відкривали (`fork/tabs/TabHeader`); раніше значки з'являлись на 48 dp вище й стрибали вниз.

## Реліз v0.3.0-fork.5.4.1

`versionCode` 3010. Відступ під вкладками й виправлення стрибка (PR 123). Назву з четвертим числом обрав власник; перед поданням у офіційний F-Droid вираз `UpdateCheckMode` має її приймати: `^v[0-9.]+-fork(\.[0-9]+)+$`.

## Збій під час вибору мови (2026-12-04)

Звіт: OnePlus CPH2663, Android 16, fork.4: `LocaleManager.setApplicationLocales` кинув `IllegalStateException` і лаунчер впав на екрані вибору мови. Тепер усі три виклики йдуть через `fork/welcome/SafeLocales`: відмова записується в журнал, показується повідомлення, лаунчер працює далі. На такому телефоні не відтворено.

## Реліз v0.3.0-fork.5.4.1.1

`versionCode` 3011. Захист від падіння при виборі мови (PR 126).

## Назви: «Часті» і ряд зверху (2026-12-04)

`drawer_frequent_row` (рядок upstream «Top row») названо «Ряд застосунків зверху», плитку форка «Плитка «Часті»»; підписи кажуть, що це різні речі. При синхронізації з upstream не загубити ці назви (`strings.xml` трьох мов, `tools/uk.txt`, `tools/ru.txt`).

## Дрібні виправлення після аудиту (2026-12-04)

Залишки `.part` прибираються перед автокопією; назва вкладки не ріже емодзі; попередній перегляд враховує «Плитки без підкладки». Відомо: рядок «Вкладка за замовчуванням» замінюється своїм у `fork/tabs/DrawerTabRows`, тож зміни цього рядка в upstream треба переносити вручну при синхронізації.

## Синхронізація з upstream v0.3.1 і v0.3.2 (2026-12-06)

Гілка `sync-v0.3.2`: merge-коміти тегів `v0.3.1` і `v0.3.2` (v0.3.2 вийшов, поки йшла перша синхронізація), `versionCode` 3212 (код upstream 32, ×100, плюс номер форка 12), `versionName` `v0.3.2-fork.1`. Як розв'язано те, що не очевидне з коду:
- Іконки `ic_menu_*`: upstream тепер має власні контурні; взято їхні (12 конфліктних файлів).
- `backup_rules.xml` і `data_extraction_rules.xml`: upstream звузив `include` до одного файла `datastore/supernova_store.preferences_pb`; взято його. Наші `exclude` для `auto_backups/`, `weekly_backups/`, `supernova_crash.log` прибрано: з вузьким `include` вони зайві (ці теки й так не потрапляють у копію), а lint вважає такий `exclude` помилкою `FullBackupContent`. Результат той самий, що був задуманий у fork.5.3.
- Автокопія: пише upstream (`AtomicFile`, ім'я `layout-<мс>-<id>.json`). Лишилися виклик `SafeWrite.sweep` (залишки `.part`) і `autoBackups()` форка, що показує ще й тижневі копії. Ротація тепер іде окремою `rollingBackups()` (лише власні знімки), щоб тижневі копії не видалялись разом з ними.
- `SmartCategory` тепер має `key`; для `SHOPPING` і `GOVERNMENT` форка ключі `Shopping` і `Government`.
- `DrawerController`: свайп вкладок форка (`newTabSwipe`, плитки й екран категорії) дістав нові `holdSheet` і `putSheetBack` upstream.
- `SupernovaPopupMenu.show`: розміщення форка (`MenuSpot`) лишилося, анімація `MenuMotion` upstream обгортає показ.
- У меню застосунку в шухляді рядок «Додати до категорії» (рядок форка) лишився на місці, upstream цей рядок прибрав.
- Переклади: нові й змінені рядки (22) додані в `tools/uk.txt` і `tools/ru.txt`; російські взято з власного перекладу upstream, українські свої; `values-uk` і `values-ru` згенеровані наново.
- Список мов для налаштувань Android тепер генерує upstream (`generateLocaleConfig`), власний `xml/locales_config.xml` форка й атрибут `localeConfig` у маніфесті прибрано (разом вони ламають збірку, а lint вимагає всі мови). У `AppLanguage` upstream додано `uk`. Екран вибору мови форка лишився з трьома мовами (en, uk, ru).
- v0.3.2: вирівнювання сусідньої вкладки під час свайпу тепер робить upstream (`bindPeekHeader`, #464); власний `expectedTabHeaderPx` форка прибрано, `fork/tabs/TabHeader.GAP_DP` лишився для `DrawerSortBars`.
- v0.3.2 додав у налаштування «Мова» (`app_language`) і окремі рядки сітки для альбомної орієнтації; переклади (6 рядків) додані в `tools/uk.txt` і `tools/ru.txt`.

## Колір «Головний екран» і шпалери (2026-12-06)

Знахідка з телефона власника, відтворена на емуляторі: перший обраний колір малювався суцільним (прозорість 100%) і закривав шпалери, тож нові шпалери здавались не поставленими. Тепер перший колір має 50%, повзунок це показує (`StylePickerSheet.onPick`, позначка `Fork`). Чи це була причина «шпалери не ставляться» на самому телефоні, не перевірено.

## Значки рядка стану над меню застосунків (2026-12-06)

Знахідка з телефона власника: світле меню, відкрите під рядком стану, мало білі значки на білому. Оригінал виправив те саме в v0.3.3 (#502, `applyBarIcons`), тож наш `fork/chrome/DrawerBars` прибрано. Лишилась одна наша умова в `applyBarIcons` (позначена `Fork`): низьке меню стоїть нижче рядка стану, і його колір значків рядка стану не міняє.

## Тексти налаштувань: «Часті» і копії (2026-12-06)

Лише слова, поведінка та сама. Підпис плитки «Часті» каже, що її можна поставити й на робочий стіл. Рядок копії в «Резервні копії» називається «Зробити копію зараз» (`fork_backup_last`), підпис: «У застосунку й у вибрану теку. Остання: дата» (без теки: «У застосунку. Остання: дата», бере найновішу з двох; `ForkBackupRows.lastSummary`), у поясненні сказано, що копії в застосунку лишаються на телефоні. Рядки `fork_backup_in_app` і `fork_backup_in_folder` прибрано. Три мови: `strings_fork.xml` en, uk, ru.

## Плитка «1 велика + 5 малих» (2026-12-07)

Ще один вигляд звичайної плитки (меню плитки, ряд виглядів): сітка 3×3, великий значок на 2×2, чотири значки поруч запускають застосунки, п'ята клітинка з чотирма крихітними відкриває категорію. Зберігається як `large = 6` (`CategoryOptions.ONE_AND_FIVE`); старіша збірка прочитає це як 3. Зона дотику кутка тепер рахується від найменшої клітинки, що запускає (інакше вона накривала б малі значки); це стосується й високих плиток на столі з великими значками. На столі плитка звичайного розміру лишається 3×3 по центру навіть у високих клітинках (плитка власного розміру: один великий і решта клітинок запускають). «Вибрати великі іконки» в категорії, як і раніше, обирає перші три: великий і два праворуч.

## Пружні плитки (2026-12-07)

Плитка під пальцем трохи вдавлюється і пружно повертається; значок, що запускає застосунок, робить це сам, без плитки. Плитка, відпущена після перетягування в меню, сідає з легким «перельотом». Усе враховує анімації лаунчера (вимкнені: нічого не рухається; швидкість та сама). Код у `fork/categories/Jelly.kt` і `JellyIcon.kt`, upstream не зачеплений. Перетягування плитки на робочому столі лишилось, як було (його веде upstream).

Похитування під час перестановки прибрано. Натомість картка трохи відступає (0.95) і дістає тонкий край кольору свого тексту; під пальцем край виразніший, відпущена плитка пружно сідає. Кольорову кайму з бігаючим світлом і хвилю пробували й відкинули: власник хотів «простіше, але преміально» (`ArrangeLook`).

## «Додати на головний» зберігає вигляд плитки (2026-12-07)

Нова плитка на столі бере вибраний у меню категорій вигляд великих значків (і з «Додати на головний», і з вибору категорії на столі). Розмір не переноситься: на столі вона, як і раніше, 2×2. Уже поставлені плитки не змінюються (`HomeTiles.tile`).

## Плитки міняються місцями в меню категорій (2026-12-07)

Плитка, яку тягнуть на **одну** плитку такого самого розміру й накривають хоча б наполовину, міняється з нею місцями; решта стоїть (`CellSwap.drop`). Інакше, як і раніше: сусіди йдуть униз (`CellGrid.drop`, ним же «Часті» стає нагору). Квадрат із чотирьох малих і робочий стіл не змінені.

## Плитка під пальцем більше не відлітає (2026-12-07)

Коли перебудова сусідів переносила «місце» плитки, яку тягнуть, а палець стояв, вона малювалась убік від пальця (аж за край екрана). Тепер перед кожним кадром її ставлять назад під палець (`MosaicDrag.underFinger`). Було й до обміну місцями.

Ще: плитку, яку піднімають на нижню половину вищої, ставлять одразу в її ряд (`CellSwap.level`). Раніше вища на мить відлітала під ту, що в руці, і на наступному кроці поверталась (видно, коли внизу посередині одна, а вгорі дві).

Ще з ревізії: у режимі «Розставити плитки» відпущена плитка лишалась трохи більшою й блідішою, бо аніматор списку скасовував її «приземлення». Тепер розмір і прозорість повертає окрема анімація (`Jelly.settle`).

## Сусідні плитки переїжджають плавно (2026-12-07)

Поки плитку тягнуть, ті, що дають їй дорогу, їдуть на нове місце, а не з'являються там одразу (`TileGlide`). Вимкнені анімації лаунчера: як раніше. У режимі перестановки це робить аніматор самого списку.

## Підготовка релізу v0.3.2-fork.1 (2026-12-07)

`versionCode` 3212 (уже в коді після синхронізації). Опис змін у `changelogs/3212.txt` (en-US, uk, ru-RU), картка «Що нового» (`fork_changes`) з новими плитками й основою v0.3.2, `WelcomePlan.NEWS = 4`, тож після оновлення картка покажеться ще раз. APK підписує власник, публікація лише з його ок.

## README і скріни під v0.3.2-fork.1 (2026-12-07)

«Що вже зроблено» в README переписано трьома мовами, база v0.3.2. Нові знімки в `docs/screenshots`, афіша й картинки fastlane, зняті на релізній збірці. Набір для знімків робиться з власної копії лаунчера (правиться `model` і `prefs` у JSON та імпортується), без ручної розстановки.

## Аудит анімацій: екран категорії й вимикач (2026-12-07)

Знайдено на емуляторі кадрами: при закритті категорії плитки з'являлись під ще видимим екраном (накладання), а «Вимкнути анімації» не діяло на екран категорії та на сусідів у «Розставити плитки». Тепер рухається лише те, що приходить (`Jelly.arrive`), старе зникає одразу; режим розстановки й картинки туру слухають вимикач і швидкість.

## Тижневі копії: невдалий запис прибирається (2026-12-07)

Зовнішній аудит (пункт KIL-005). Копія всередині застосунку пишеться тим самим `SafeWrite`, що й інші автокопії (з `fsync` і прибиранням `.part`). Якщо запис у вибрану папку впав, новий порожній чи неповний файл видаляється, наскільки провайдер це дозволяє; відмова видалити потрапляє в журнал разом із причиною збою. Це не атомарний запис: якщо процес уб'ють посеред запису в папку, неповний `.json` лишиться і займатиме одне з чотирьох місць, доки не витісниться. Відновити з нього не вийде: імпорт спершу читає весь файл і на обірваному каже, що це не копія. Коли копію вже записано, збій переліку папки чи видалення старої копії лише пишеться в журнал: інакше запуск вважався невдалим і копія писалась знову й знову (`androidTest/.../fork/BackupFolderTest.kt`).

## Імпорт: ліміт на все, що розпаковується (2026-12-07)

Зовнішній аудит (KIL-001). У чужій копії з архіву кожен збережений файл мав свій ліміт, а всі разом ні: малий архів міг тримати лаунчер хвилинами й забити пам'ять. Тепер `fork/backup/UnpackBudget.kt` рахує все прочитане, зокрема пропущені записи: 512 МБ разом і 32 МБ на всі XML. У `data/imports/BackupFiles.kt` лише позначені `Fork` рядки, їх треба зберегти при оновленні з upstream. Цифри не звірені зі справжніми копіями інших лаунчерів.

## Витік пам'яті в налаштуваннях (2026-12-07)

LeakCanary: `ui/Steppers.kt` тримав кнопки «−»/«+» у статичній `WeakHashMap`, а значення посилалося на свій ключ, тож кожен закритий `SettingsActivity` лишався в пам'яті. Оригінал виправив те саме в v0.3.3 (#481, повтор тегом на кнопці), тож відтоді тут його файл без наших правок. Тест: `androidTest/.../fork/StepperLeakTest.kt`.

## APK без зайвих мов (2026-12-07)

Бібліотеки клали в APK тексти приблизно 85 мовами. `androidResources.localeFilters` у `app/build.gradle.kts` (позначено `Fork`) лишає мови самого лаунчера й тестові для debug: APK менший приблизно на 0,5 МБ. Новий переклад треба дописати в цей список, інакше він не потрапить в APK; це перевіряє `ForkLocaleFiltersTest`. Якщо мова телефону інша, службові написи бібліотек тепер англійські, як і тексти лаунчера.

## Висота шухляди (2026-12-07)

Прохання з 4PDA. Налаштування «Шухляда застосунків → Висота шухляди»: весь екран (як було), три чверті або половина, шухляда лишається знизу. Дотик вище неї закриває її. Клавіатура додає свою висоту, щоб обрана частина лишалась видимою, але під статус-бар коротка шухляда не заходить. Логіка в `fork/drawer`; у файлах оригіналу кілька позначених `Fork` рядків (`DrawerController`, `LauncherActivity.applySystemChrome`, `SettingsCatalogue`, `Models`, `Pref`), зберегти при оновленні з upstream. У короткій шухляді посторінковий вигляд робить лише стільки рядів, скільки влазить (інакше нижній обрізався), а сітка не стискає ряди. Картинка-приклад у налаштуваннях висоту не показує.

## Приклад категорій у налаштуваннях (2026-12-08)

Скарга з 4PDA: на ТВ-приставці приклад займав увесь екран і ховав пункти. Тепер плитка не ширша за 200 dp і за чверть висоти екрана (`CategoriesPreview.widthDp`). Заодно прибрано напис «У цій категорії ще немає застосунків», що лежав поверх значків прикладу.

## «Шестерня» Android відкриває налаштування (2026-12-08)

Скарга з 4PDA. Системна кнопка налаштувань біля типового лаунчера нічого не відкривала: у маніфесті не було `APPLICATION_PREFERENCES`. Фільтр додано на `SettingsLauncherAlias` (позначено `Fork`), зберегти при оновленні з upstream.

## Один застосунок у плитці (2026-12-08)

Якщо в категорії лише один застосунок, його іконка стоїть великою посередині плитки, а не в кутку (`LoneSlot`). Форма плитки не змінюється. Де є великі місця, тап по іконці запускає застосунок, як і раніше; у маленькій плитці й у розкладці без великих іконок тап відкриває категорію. Працює в шухляді й на робочому столі.

## Меню «⋮» на екрані категорії (2026-12-08)

Кнопку вибору великих іконок замінено на «⋮» (`CategoryMenu`): «Колонки (в усіх категоріях)», «Вибрати великі іконки», «Налаштування категорії» (те саме вікно, що з довгого натискання на плитці). У «Частих» та «Інших застосунках» і в папці, відкритій з іншого стилю, є лише те, що там діє. Колонки спільні для всіх категорій; окремих для кожної не робили (ніхто не просив). Підказку з довгим шляхом до налаштування колонок прибрано.

## Одне «Видалити» в меню застосунку (2026-12-08)

У v0.3.2-fork.1 меню застосунку в шухляді мало два рядки «Видалити»: після злиття з upstream v0.3.2 лишився старий форковий блок, хоча upstream уже сам ставить свій рядок останнім (`MenuPlace.REMOVE`) і приглушує його для системних застосунків. Форковий блок прибрано; при оновленні з upstream не повертати.

## Назви в меню (2026-12-08)

Після аудиту меню: вікно категорії з довгого натискання на плитці зветься «Налаштування категорії», як і в меню «⋮»; рядок upstream «Group settings» тут «Усі категорії та вкладки», бо відкриває список усіх груп (змінено в `values/strings.xml` з позначкою `Fork`, зберегти при оновленні); «На весь стіл» стало «На весь екран». У режимі редагування головного екрана підписи трьох кнопок зменшуються разом, коли найдовше слово не влазить (`HomeTileHome.shareWidth`), а не переносяться по літерах.

## Реліз v0.3.2-fork.1.1

`versionCode` 3213. Невеликий випуск (рішення власника 2026-12-08): PR #145–#158 після `v0.3.2-fork.1`. Нотатки `fastlane/metadata/android/{en-US,uk,ru-RU}/changelogs/3213.txt`. Картка «Що нового» вдруге не показується (`WelcomePlan.NEWS` не піднімали).

## Стрибок значків при гортанні вкладок (2026-12-08)

Список сусідньої вкладки, який видно під час гортання, не мав проміжку під верхньою смугою вкладок, коли кнопки сортування вимкнені: значки стояли вище й з'їжджали вниз після приземлення. Виправлення від 4 грудня загубилось під час синхронізації з v0.3.2 (upstream переписав заголовок сусіда). Тепер `peekStrip` у `DrawerController` малює ту саму смужку, що й справжній список (`underTopTabs`, позначено `Fork`); при синхронізації зберегти. Невживаний `TabHeader.expectedDp` прибрано.

## «Недавні застосунки» на кнопці «Додому» (2026-12-08)

На прохання користувача до дій кнопки «Додому» додано `RECENTS` (`HomeButtonAction.choices`, позначено `Fork`). Дія вже була в жестів і потребує служби спеціальних можливостей; без неї показується те саме пояснення, а попередження на екрані «Жести» тепер враховує й кнопку «Додому» (`PermissionPrompts.gesturesNeedAccessibility`). Upstream свідомо не пропонував тут таких дій; при синхронізації зберегти.

## Реліз v0.3.2-fork.1.2

`versionCode` 3214. Малий випуск (рішення власника 2026-12-08, того ж дня, що й fork.1.1): PR #161 і #162. Нотатки `fastlane/metadata/android/{en-US,uk,ru-RU}/changelogs/3214.txt`. Картка «Що нового» вдруге не показується (`WelcomePlan.NEWS` не піднімали).

## «Круг» з логотипами повного розміру (2026-12-08)

Користувач: з обраною формою «Круг» логотипи сучасних значків менші, ніж у системних. Ми виправляли це для `CIRCLE` у `fork/icons/CircleBleed`. Оригінал виправив це для всіх форм у v0.3.3 (#495, шари малюються з системним виходом 0.25), тож з v0.3.3 нашого коду для цього немає.

## Перемикач «Показувати приватний простір» (2026-12-08)

З 4PDA (vivo): у списку застосунків видно розділ приватного простору Android, і прибрати його нічим. Upstream ховає його лише коли простір замкнено, а система сховала вхід. Додано `drawerPrivateSpace` (типово увімкнено; рядок у налаштуваннях списку застосунків видно тільки на телефоні з приватним простором). Вимкнено: немає вкладки й розділу, а пошук не показує приватні застосунки та рядок простору. Дія жесту «Приватний простір» працює як раніше. Місця позначені `Fork` (`DrawerController.privateTabActive`, `LauncherViewModel.searchableApps`, `LauncherActivity.privateSpaceSearchLabel`, `fork/drawer/PrivateSpaceRow`). На справжньому приватному просторі не перевірено: емулятор API 34 його не має.

## Значки сповіщень не перечитуються з вимкненим екраном (2026-12-08)

Скарга на 4PDA на витрату батареї у фоні (оригінал, vivo). На емуляторі єдина фонова робота лаунчера: `SupernovaNotificationListener` на кожну зміну сповіщень перечитував їх усі, і з вимкненим екраном теж. Тепер із вимкненим екраном читання пропускається, а коли екран вмикається, робиться одне (`fork/badges/ScreenOffPause`, виклики позначені `Fork`). Чи це причина скарги, не доведено. При синхронізації зберегти.

## Екран не смикається, коли на краю є жест (2026-12-08)

З 4PDA: один робочий стіл, жест вліво виконується, але сторінка ще й тягнеться, ніби перегортається. Upstream вимикає розтягування лише на лівому краю (для стрічки). Тепер правий край теж тихий, коли на «свайп вліво» призначено дію (`fork/chrome/GestureEdge`, один виклик у `LauncherActivity`, позначений `Fork`); без жесту розтягування лишається. При синхронізації зберегти.

## Вужчі комірки папки з малими значками (2026-12-08)

З 4PDA: при масштабі значків 87% і 4 стовпцях у папці широкі проміжки. Комірка (76dp) не вужчала нижче 100% масштабу. Тепер вужчає разом зі значками, але не нижче 90% (68dp), щоб лишилось місце для назви (`FolderPopup.MIN_CELL_SCALE`, позначено `Fork`). При 100% і більше нічого не змінилось.

Без підписів (issue 168, «як у Nova») комірка ще вужча: значок і 16dp (`bareCellWidthPx`), вікно не вужче за 160dp, щоб лишалось місце для назви папки.

## Крапки сповіщень на плитках головного екрана (2026-12-08)

Плитка категорії на робочому столі не показувала значків сповіщень (у списку застосунків і в доку вони були). Тепер `HomeTileView` отримує той самий `ItemIcons.withBadge` (виклик у `LauncherActivity.categoryTileView`) і, поки вона на екрані, стежить за `badgeState`. Дрібні значки в плитці, як і в списку, без крапок.

## Реліз v0.3.2-fork.1.3

`versionCode` 3215. Малий випуск (власник 2026-12-08): PR #165, #166, #167, #169, #170, #171. Нотатки `fastlane/metadata/android/{en-US,uk,ru-RU}/changelogs/3215.txt`. Картка «Що нового» не показується вдруге (`WelcomePlan.NEWS` не піднімали). Проблему з батареєю з 4PDA виправленою не називаємо.

## Відступи в папці (issue 168, 2026-12-09)

Налаштування «Відступи в папці» (Папки): **Щільно**, **Звичайно** (типово, як було), **Просторо**. Діє на папки без підписів; з підписами рядок прихований, бо комірку там задає підпис. Щільно: 8dp скрізь (між рядами, між значками, від краю картки), як у Nova. Значення живуть у `fork/folders/FolderSpacing.kt`: проміжок між значками, поле картки (лише коли немає ні назви, ні підписів) і відступ плитки зверху й знизу. Вставки в чужі файли: `Pref.folderSpacing`, `LauncherPrefs.folderSpacing`, рядок у `SettingsCatalogue`, `FolderPopup` (`gridWidthPx`, поле картки), `FolderMemberAdapter.spacing` (відступ плитки), дві присвоєні в `LauncherActivity`, прев'ю налаштувань; усі позначені `Fork`. Чиста папка (без назви й ⋮) уже була: «Показувати назву папки» вимкнено.

Прев'ю папки в налаштуваннях тепер теж бере відступи з вибору (`fork/folders/FolderSpacingPreview.kt`: поле картки при побудові й на кожному тіку, відступ над значками й під ними на тіку). Раніше при «Щільно» поля картки в прев'ю були ширші, ніж у справжній папці.

## Синхронізація з upstream v0.3.3 (2026-12-09)

Гілка `sync-v0.3.3`: merge-коміт тегу `v0.3.3` (32 коміти). `versionCode` і `versionName` лишились з `v0.3.2-fork.1.3`: це не реліз. Оригінальні значки, лого й README не беремо (наші).

Upstream виправив те саме, що ми правили самі, тож наш код прибрано, лишився його:
- степпери без витоку пам'яті (#481): `Steppers.kt` тепер оригінальний, id `fork_tag_stepper_repeat` прибрано;
- значки рядка стану над меню (#502): прибрано `fork/chrome/DrawerBars`, у `applyBarIcons` лишилась одна наша умова про низьке меню;
- круглі значки в системному розмірі (#495): прибрано `fork/icons/CircleBleed`;
- мова на Android 12 і старіших: службу `AppLocalesMetadataHolderService` у маніфесті лишено одну (оригінальну).

Маніфест: `SettingsLauncherAlias` тепер без `LAUNCHER`-фільтра (#518), але лишається `exported` з нашим фільтром `APPLICATION_PREFERENCES`, щоб шестірня в системі працювала. Папки з відкриттям свайпом (#474) беруть перший значок, наші ключі `folder.id` для власного вигляду папки збережено. Переклади: `style_home_label_color`, `drawer_keyboard_turns_off_global`, `turn_on` (`tools/uk.txt`, `tools/ru.txt`).
- `appListCache` у `LauncherViewModel`: оригінал переніс його вище за `init` у v0.3.3 ("Startup scan no longer crashes on a not-yet-created app list cache"), тож наше дублювання прибрано. Запис від 2026-12-02 про цю гонку лишається історією.

CI (`.github/workflows/ci.yml`): upstream v0.3.3 не пускає `connectedDebugAndroidTest` без `-Pandroid.testInstrumentationRunnerArguments.supernovaDisposable=true` (після тестів застосунок видаляється, а це стирає домашній екран лаунчера). На одноразовому емуляторі CI цей прапорець передається; на телефоні ставити обидва APK і запускати `am instrument`.

## Реліз v0.3.3-fork.1

`versionCode` 3316 (код upstream 33, ×100, плюс номер форка 16). Помітний випуск: нова база upstream v0.3.3 (PR #176) і вибір відступів у папках (PR #174, #175). Нотатки `fastlane/metadata/android/{en-US,uk,ru-RU}/changelogs/3316.txt`. Картка «Що нового» не показується вдруге (`WelcomePlan.NEWS` не піднімали). У README база тепер v0.3.3. Перевірено на емуляторах Android 14 і 16; тап по віджету на Android 17 не перевірено (образи Android 17 на цьому ПК не запустились).

## Реліз v0.3.3-fork.1.1

`versionCode` 3317. Невеликий випуск виправлень: PR #180–#185 після `v0.3.3-fork.1` (кнопка «⋮» на екрані категорії, тремтіння іконок при швидкій анімації, папка у вкладці, дублі розумних папок, назва файлів копії, компактне меню плитки). Нотатки `fastlane/metadata/android/{en-US,uk,ru-RU}/changelogs/3317.txt`. Картка «Що нового» не показується вдруге (`WelcomePlan.NEWS` не піднімали).

## Реліз v0.3.3-fork.1.2

`versionCode` 3318. Терміновий випуск через падіння: з великим шрифтом меню плитки було ширше за екран (PR #188, там же дрібні поліпшення меню). Нотатки `fastlane/metadata/android/{en-US,uk,ru-RU}/changelogs/3318.txt`. Картка «Що нового» не показується вдруге (`WelcomePlan.NEWS` не піднімали).

## Реліз v0.3.3-fork.1.3

`versionCode` 3319. PR #191 (меню плитки з чотирьох рядків, розмиття довкола неї) і #192 (анімація «Пружина», сильніше натискання іконки). Нотатки `fastlane/metadata/android/{en-US,uk,ru-RU}/changelogs/3319.txt`. Картка «Що нового» не показується вдруге (`WelcomePlan.NEWS` не піднімали).

## Синхронізація з upstream v0.3.5 (2026-12-11)

Гілка `sync-v0.3.5`: merge-коміт тегу `v0.3.5` (49 комітів, v0.3.4 і v0.3.5). `versionCode` і `versionName` лишились з `v0.3.3-fork.1.3`: це не реліз. Новий шестипроменевий логотип прийшов ще з v0.3.3 і його не взято: значок і README наші. У README база тепер v0.3.5.

Що приходить: розмиття фону за меню, стрічкою, пошуком і папками (`WindowBlur`, `FolderBlur`, на Samsung `SamsungBlur`), «Скло» з матовістю й тонуванням для значків, рядків пошуку й папок, замок розкладки в режимі редагування з автоповторним блокуванням, док із кількома сторінками йде за пальцем, сповіщення в спливному меню змахуються, меню закривається за запущеним застосунком, анімації знову слухаються системного «Вимкнути анімацію», імпорт вигляду папок і папок у вкладках.

Конфлікти:
- **Розмиття меню плитки (PR #191) і розмиття upstream.** Вони не перетинаються в коді: upstream просить композитор розмити шпалери за вікном (`FLAG_BLUR_BEHIND`, без `RenderEffect`), а `TileFocus` ставить `RenderEffect` на view всередині вікна. Обидва можуть бути разом: шпалери за меню розмиті upstream, плитки довкола меню розмиті нами (перевірено на емуляторі). Узгоджено поведінку: `TileFocus` розмиває лише там, де телефон дозволяє розмиття (`isCrossWindowBlurEnabled`, як `WindowBlur`), а з вимкненим розмиттям (енергозбереження, опція розробника, слабкий телефон) решта екрана лише блідне.
- **Свайп між вкладками меню.** Upstream зробив `TabSwipeDrag` полем, щоб новий дотик завершував доведення свайпу (#542). У нас таких свайпів три (список, плитки категорій, екран категорії), тож фабрика `newTabSwipe` лишилась, а дотик завершує доведення всіх трьох (`tabSwipes`).
- **Відступ меню під рядком стану.** Upstream пускає список під рядок стану, коли над ним нічого немає (#513); наша «Висота меню» тримає коротке меню нижче рядка стану. Під рядок стану список іде лише в меню на весь екран (`listOnTop`), коротке лишається як було.
- **Налаштування віджета в стрічці.** Upstream додав той самий пункт (#417), тож наш (`isReconfigurableId`, другий `openWidgetSettings`) прибрано.
- **Кнопка «Додому».** Upstream пропонує всі дії жестів, крім тих, що потребують служби доступності (#504); «Останні застосунки» форку лишились, тест upstream поправлено (`Fork`).
- **Спливне меню.** `addPanel` форку і змахування сповіщень upstream стоять поруч; `refit` бере місце, куди меню поставив `MenuSpot`.
- Сповіщення: `screen.start()/stop()` форку поруч з `live` upstream. Папки: наші константи ширини клітинки поруч з `MIN_CELL_WIDTH_DP` upstream. Док: `DockSpread.watch` поруч з `dockSlide.afterRebuild`.

Рядки: питання про анімації в онбордингу й `remove_empty_pages_summary` upstream прибрав разом з кодом, прибрано і в uk/ru. Нові рядки перекладено (`tools/uk.txt`, `tools/ru.txt`); де російський переклад у нас уже був, лишився наш. Detekt: запис для `dispatchTouchEvent` у baseline (як `setupSearch` минулого разу: метод upstream на межі, наш рядок про сторінку категорій переводить його за неї).


## Реліз v0.3.5-fork.1

`versionCode` 3520 (код upstream 35, ×100, плюс номер форка 20). Помітний випуск: нова база upstream v0.3.5 (PR #197) і зрозуміліші нотатки v0.3.3-fork.1.3 (PR #196). Нотатки `fastlane/metadata/android/{en-US,uk,ru-RU}/changelogs/3520.txt`, у «Що нового у форку» база v0.3.5. Картка «Що нового» не показується вдруге (`WelcomePlan.NEWS` не піднімали).

## Значок застосунку в куті ярлика (2026-12-11)

Ярлик бота Telegram (і подібні) — кругла аватарка з логотипом застосунку над її правим нижнім краєм. `IconRenderer.renderPicture` збільшував круг, щоб він закрив форму іконки, і кут з логотипом зрізався. Тепер кругла картинка, у якої поза кругом зайнятий рівно один кут (`fork/icons/CornerBadge`), малюється цілою, як її намалював застосунок: кругла, з логотипом. Звичайна аватарка, квадратне фото й заокруглений квадрат заповнюють форму, як і раніше (`CornerBadgeTest`).

## Реліз v0.3.5-fork.1.1

`versionCode` 3521. Дрібний випуск: значок застосунку в куті ярлика не обрізається (PR #200). Нотатки `fastlane/metadata/android/{en-US,uk,ru-RU}/changelogs/3521.txt`. Картка «Що нового» не показується вдруге (`WelcomePlan.NEWS` не піднімали).

## Уведомления в меню однією карткою (2026-12-12)

Запит з 4PDA: у Nova Launcher у меню значка можна переглянути всі сповіщення застосунку, змахуючи непотрібні; у нас меню показувало не більше двох рядків (`PREVIEWS_PER_APP`), а змахнутий рядок просто зникав. Тепер у меню картка «Сповіщення» з кількістю і найновішим сповіщенням (`fork/notifications/NotificationCard`): змах убік прибирає його зі шторки, як рядок раніше, і показує наступне, тож можна пройти всі (до 50); те, що застосунок не дає прибрати, переходить у кінець черги (`NotificationQueue`). Дотик відкриває сповіщення. Картка стоїть там, де були рядки. Перемикач «Уведомления одной карточкой» (`popupNotificationCard`, увімкнено) на сторінці «Значки и подписи» після «Уведомления во всплывающем меню»; вимкнений повертає рядки. `SupernovaNotificationListener` тримає до 50 сповіщень на застосунок, `previewsFor` для рядків, як і раніше, віддає два. Превʼю в налаштуваннях показує картку.

## Реліз v0.3.5-fork.1.2

`versionCode` 3522. Дрібний випуск: сповіщення в меню значка однією карткою, як у Nova (PR #205). Нотатки `fastlane/metadata/android/{en-US,uk,ru-RU}/changelogs/3522.txt`. Картка «Що нового» не показується вдруге (`WelcomePlan.NEWS` не піднімали).

## Положення картки сповіщень (2026-12-12)

Запит з 4PDA: картка внизу меню, щоб дотягнутися одним великим пальцем, коли меню відкривається вгору над значком у доці. Налаштування «Положення картки сповіщень» (`popupNotificationCardPosition`: `NotificationCardPosition` TOP або BOTTOM, за замовчуванням BOTTOM) стоїть під перемикачем «Уведомления одной карточкой» і видно, поки той увімкнений. Знизу картка не ставиться одразу: `SupernovaPopupMenu.addNotificationPanel(panel, atBottom)` тримає її, а в меню вона потрапляє в `show()` і `previewView()` після всіх інших рядків, тож роздільник і плитка групи самі стають над нею. Після останнього змаху прибирається й нижній роздільник. Превʼю в налаштуваннях показує обране положення.

## Реліз v0.3.5-fork.1.3

`versionCode` 3523. Дрібний випуск: положення картки сповіщень у меню, вгорі або внизу, за замовчуванням внизу (PR #209). Нотатки `fastlane/metadata/android/{en-US,uk,ru-RU}/changelogs/3523.txt`. Картка «Що нового» не показується вдруге (`WelcomePlan.NEWS` не піднімали).

## Реліз v0.3.5-fork.1.4

`versionCode` 3524. Дрібний випуск: значки сповіщень у плитках-категоріях головного екрана більше не обрізаються (`CategoryTileCard.clipChildren = false`), довге натискання на порожньому місці з легким зсувом пальця відкриває меню, а не гортає сторінку (пейджер чекає `pagingTouchSlop`) (PR #212). Нотатки `fastlane/metadata/android/{en-US,uk,ru-RU}/changelogs/3524.txt`. Картка «Що нового» не показується вдруге.

## Реліз v0.3.5-fork.1.5

`versionCode` 3525. Дрібний випуск: стос сповіщень у меню іконки й постійні сповіщення без значка (PR #223), крапка замість білого квадрата в динамічному значку (PR #217), значок гасне після зниклого сповіщення (PR #215). Також без видимих змін: код «Категорій» перенесено у `fork/categories/` (PR #219–#222), без блокувального читання налаштувань у двох екранах (PR #216), інструментальні тести значків (PR #218). Док на всю ширину: «Іконки доку рівномірно по ширині» тепер розтягує док і на широкому екрані (планшет, ТВ-приставка), і перемикач діє одразу (PR #225, запит з 4pda; знімки з емулятора 1920×1080). Перевірено на емуляторі в GitHub Actions; на Nord 4 до випуску не перевіряли. Нотатки `fastlane/metadata/android/{en-US,uk,ru-RU}/changelogs/3525.txt`. Картка «Що нового» не показується вдруге.

## Реліз v0.3.5-fork.1.6

`versionCode` 3526. Дрібний випуск: значок сповіщення на сторінці категорій робочого столу гасне разом зі сповіщенням (PR #228). Сторінка видна, поки шухляда закрита, а зміна значка перемальовувала категорії лише при відкритій шухляді; тепер `DrawerController` перемальовує сторінку одразу, так само й перемальовані іконки. Перевірено тестом `HomeCategoriesBadgeTest` на емуляторі в GitHub Actions; на Nord 4 до випуску не перевіряли. Нотатки `fastlane/metadata/android/{en-US,uk,ru-RU}/changelogs/3526.txt`. Картка «Що нового» не показується вдруге.

## Робочий стіл їде разом зі Стрічкою (2026-12-14)

Стрічка виїжджала поверх столу, а стіл на місці тьмянів, тоді як сторінка категорій праворуч (звичайна сторінка пейджера) їде разом зі столом. Власник спитав, чому анімації різні. Тепер стіл, док, смужка пошуку й індикатор їдуть праворуч разом із краєм Стрічки (`FeedController.drawShown`, правка з позначкою `Fork`), а тьмяніння прибрано; розмиття шпалер лишилось. Старий вигляд (стіл тьмяніє на місці) лишився як вимкнений перемикач «Стіл їде разом зі стрічкою» на сторінці «Стрічка» (`feed_desk_slides`, типово ввімкнено). Скрізь, де Стрічка рухається (свайп, кнопка, Back), діє той самий розрахунок, тож усе збігається.
## Довге натискання на порожньому місці Стрічки (2026-12-14)

На столі довге натискання на порожньому місці вмикає режим правки, а на сторінці Стрічки воно не робило нічого. Тепер воно відкриває маленьке меню під пальцем: «Додати віджет», «Додати застосунки й ярлики», «Налаштування стрічки» (`fork/feed/EmptyFeedPress.kt`; у `FeedController` виклик з позначкою `Fork` і метод `Host.showEmptyMenu`, меню будує `LauncherActivity` з наявними `cards.addWidget`, `cards.edit(null)` і `openFeedSettings`, рядки вже були в трьох мовах). Спершу натискання вело просто в налаштування Стрічки, але власник сказав, що людина, яка хотіла лише додати віджет, потрапляла на довгу сторінку перемикачів. Натискання на картці лишається за карткою (перетягування, потім її меню); слухач не перехоплює дотик, тож прокрутка й свайп закриття сторінки як були. Режим правки столу на Стрічці не відкривається: там нема що правити.
## Скільки рядків тексту в сповіщенні (2026-12-14)

Картка сповіщень у меню іконки показувала текст завжди одним рядком. Тепер в налаштуванні «Рядків тексту сповіщення» (на сторінці спливного меню під положенням картки) можна вибрати «Сховати текст» (лишається тільки заголовок: відправник чи застосунок), 1 (як було, типово), 2, 3 або весь текст до 12 рядків (`NotificationTextLines`, `popup_notification_text_lines`, `fork/notifications/`). Заголовок лишається в один рядок. Ліміт у 12, бо довге повідомлення з месенджера інакше розтягнуло б меню на весь екран. Налаштування діє й на прев'ю в налаштуваннях.
## Точніші підписи значків сповіщень (2026-12-14)

У розділі «Значки й підписи» ползунок «Розмір значка» можна було прийняти за розмір іконки застосунку. Тепер `badge_size` і `badge_on_corner` кажуть «значка сповіщення» (en, uk, ru; рядки upstream у `values/strings.xml`, переклади в `tools/uk.txt` і `tools/ru.txt`). При синхронізації з upstream: якщо вони змінять ці два рядки, брати свої.

## Ефект «Куб» для Стрічки (2026-12-14)

Сторінка категорій праворуч — сторінка пейджера, тож обраний ефект сторінок (у власника «Куб») вона грає, а Стрічка, окрема панель, ковзала плоско. Тепер за ефекту «Куб» і ввімкненого «Стіл їде разом зі стрічкою» Стрічка й пейджер столу повертаються як дві грані одного куба: Стрічка ліворуч на петлі по правому краю, стіл праворуч на петлі по лівому, як `PageTransformers.cube` (`fork/feed/FeedCube.kt`, виклик з позначкою `Fork` у `FeedController.drawShown`). Повертається пейджер столу, а док, рядок пошуку й індикатор стоять на місці, як під кубом пейджера; Стрічка на час повороту обрізана по верхньому й нижньому краях пейджера (контур з тими ж заокругленими кутами, що й скло столу), щоб її грань була такої ж висоти, а в останні 15% шляху обрізка відкривається й док гасне (`FeedCube.restAlpha`). На час повороту Стрічка трохи прозорішає (до 40% посередині), щоб читалась як скло, як плитки категорій. Налаштування «Док у стрічці» (`feed_dock_stays`, типово ввімкнено) керує доком за ефекту «Куб»: вимкнено, док гасне наприкінці повороту, а панель Стрічки займає весь екран, як було. Матове скло однакове на обох гранях: прямі кути біля спільного ребра, зовнішні заокруглені, без тіні, обидві грані гаснуть однаково (1 − 0,4·sin(πp)). Панель Стрічки на час куба закінчується над доком (нижній відступ змінюється й повертається), а док завжди на місці, видимий і в відкритій Стрічці (`FeedCube.restAlpha`). До цього: на час повороту пейджер столу отримує позаду матове скло (блідо-білу заливку з тонкою світлою каймою, видиму в середині повороту), щоб у столу була видима грань, як у плит Стрічки (`FeedCube.glass`). Спершу повертався весь екран разом з доком, але це не збігалося з категоріями. Інші ефекти поки ковзають плоско, бо ті, що самі рухають панель убік, воюють з її паркуванням за лівим краєм; їх додаватимемо по одному.

## Довге натискання на іконці в плитці «Категорій» (2026-12-16)

У #256 довге натискання на іконці всередині плитки відкривало меню плитки. Власник на телефоні втратив меню застосунку (сповіщення Telegram, «Видалити» тощо) і попросив повернути. Тепер у `CategoryTileCard` довге натискання на іконці знову відкриває меню застосунку, а на решті плитки (фон, назва, вільні місця, кут «+») меню плитки. Рядок «Додати на головний екран» у меню застосунку лишається як у шухляді: він ставить на стіл застосунок, а не плитку. Плитки на самому столі (`HomeTileView`) не змінено: там довге натискання на іконці, як і раніше, відкриває меню плитки.
## Підказка про спецможливості більше не закриває лаунчер (2026-12-15)

Перевірка перед релізом «Баголов» на Android 9 (release-збірка, «Не зберігати дії», мавпа) упіймала падіння: свайп по головному екрану, прив'язаний до «Недавніх» чи «Швидких налаштувань» без увімкненої служби спецможливостей, відкривав пояснення, а `MaterialAlertDialogBuilder` кидав `IllegalArgumentException` («requires your app theme to be Theme.AppCompat»), і лаунчер закривався. На debug-збірці за тих самих умов (свіжий запуск, перебудована активність, нічний режим) воно не повторилось, тож точну причину, чому тема активності в ту мить була без кольорів AppCompat, не знайдено. Захист: `fork/dialogs/SafeAlert.create` будує діалог Material, а коли той відмовляється від теми, показує те саме пояснення звичайним діалогом системи; активності, що вже закривається, діалог не показує (виклик з позначкою `Fork` у `PermissionPrompts.explainAccessibility`). Спершу пробував просто підкласти діалогу тему `Theme.Supernova`, але тест показав, що Material і тоді відмовляється, тож тепер запасний шлях не залежить від теми. Тест `SafeAlertTest` (на емуляторі): контекст без кольорів AppCompat отримує системний діалог, справжній екран застосунку (налаштування) лишає діалог Material. `SourceRulesTest` дозволяє звичайний `AlertDialog.Builder` лише в `SafeAlert.kt`.
## Налаштування: розділ «Система й анімації» (2026-12-16)

Перший малий крок до впорядкування налаштувань. З розділу «Головний екран» винесено цілком дві групи, «Анімації» (вимкнути анімації, швидкість, анімація запуску) і «Система» (рядок стану, кнопки навігації, орієнтація), у новий розділ `fork_settings_section_system` («Система й анімації», іконка `ic_settings_system`). Групи перенесено разом, бо рядки залежать одне від одного (`waitsOn(disable_animations)`, `waitsOn(hide_status_bar)`), а така залежність діє лише в межах однієї сторінки. Ключі налаштувань не змінено, тож резервні копії й значення лишаються. У списку розділів новий пункт стоїть у картці «Налаштувати» після «Пошуку»; без запису в `ROOT_SECTIONS` і списку груп (дві позначки `Fork` у `SettingsActivity.kt`) пункт потрапив би в останню картку без іконки. У `SettingsCatalogue.kt` змінено лише місце двох блоків. Підписи розділу є англійською, українською та російською в `strings_fork.xml`; інші мови беруть англійський.

Ефект прокрутки сторінок лишився на своєму місці, у групі «Сторінки» Головного екрана: він про сторінки столу. Перемикач, від якого він залежить, тепер в іншому розділі, тож рядок сірий з поясненням (`blockedWhen`, рядок `fork_needs_animations_on`), а не чекає на рядок на тій самій сторінці.
## Ярлики застосунку в меню (2026-12-16)

У групі «Спливне меню» (Значки й підписи) з'явився перемикач «Чати й швидкі дії в меню» (`popup_shortcuts`, за замовчуванням увімкнений). Стоїть просто над «Сповіщення в меню». Вимкнений, він прибирає з меню іконки ярлики самого застосунку (чати Telegram, «Нова розмова»); сповіщення, «Змінити», «Видалити» та інше лишаються. Дія однакова в усіх трьох меню: шухляди, іконки на столі й члена папки. У `LauncherActivity` три виклики `appShortcuts` замінено на `menuShortcuts` (одна допоміжна функція з позначкою `Fork`).
## Дрібна полірування (2026-12-16)

- Іконка налаштувань на столі зветься «Kilonova: налаштування» (uk) і «Kilonova: настройки» (ru): слово Kilonova стоїть першим, тож у вузькій сітці обрізається кінець, а не початок.
- У майстрі uk «Сміливість» замінено на «Сміливий»: слово не вміщалося в плитку й переносилося по складах.
- Плашка «Утримуйте плитку» (`TilesHint`) зникає сама за 10 секунд і більше не показується, як і після «Зрозуміло».
## «Що нового» за версіями (2026-12-16)

«Про лаунчер → Що нового у форку» тепер показує нотатки всіх версій від новішої до старішої (`fork/about/ReleaseHistory`), мовою телефона: англійські лежать у корені assets (звідти їх читає і оригінальне «Що нового»), українські й російські Gradle копіює в `uk/` і `ru/` задачею `copyLocalizedChangelogs`. Нотатки пишуться один раз, у `fastlane/metadata/android/<мова>/changelogs/<versionCode>.txt`, і для магазину, і для застосунку. Картка новин після оновлення (`Welcome`) показує нотатки лише останньої версії. Старий текст `fork_changes` лишився запасним, якщо нотаток у збірці немає.

Оригінальний рядок «Що нового» (нотатки лише поточної версії, лише англійською) прибрано зі сторінки «Про лаунчер»: його місце займає рядок форка «Що нового» зі всіма версіями мовою телефона.

## Підписи при великому шрифті (2026-12-16)

За замовчуванням підпис іконки в один рядок («Один рядок для підписів»). При системному масштабі шрифту понад 1,3 такий рядок обрізається до кількох літер («Debug …»), тому тоді стіл і шухляда беруть число рядків самої поверхні, як із вимкненим перемикачем. Док лишається в один рядок, а явний вибір для поверхні має перевагу. Один блок у `LabelStyler.applyLines`, позначений `Fork`. Список «Інші застосунки» під плитками малює свої клітинки (`CategoriesAdapter.LooseHolder`) і при такому масштабі дає назві два рядки.
## Довгі нотатки «Що нового» (2026-12-16)

Магазин тримає нотатки до 500 знаків (`fastlane/.../changelogs/<код>.txt`), тому для застосунку є довший текст версії в `release-notes/<en|uk|ru>/<код>.txt` (за темами). Gradle копіює його в `assets/full/`, `ReleaseHistory` читає його першим, а за браком — короткий. Для версії без довгого тексту нічого не змінюється.

## Версія v0.3.5-fork.1.7 (2026-12-16)

`versionCode` 3527, `versionName` `v0.3.5-fork.1.7`. Нотатки: `fastlane/.../changelogs/3527.txt` (магазин, до 500 знаків) і `release-notes/<en|uk|ru>/3527.txt` (довгі, лише в застосунку). Після оновлення картка «Що нового» покаже їх. APK підписує власник, публікація лише з його ок.
## README і скріни під 1.7 (2026-12-16)

Перезняті англійською `1-mosaic`, `2-tile-menu`, `3-open-category`, `5-home-tiles`, `6-home-tile-menu` і афіша `hero.png` (`tools/make_hero.py`). Знято на емуляторі з debug-збіркою `main` і з вільними застосунками з F-Droid (Fossify, Thunderbird, Tasks, NewPipe, AntennaPod, Aegis, Breezy Weather, Amaze), тому іконки живі й без чужих торгових марок. Набір: JSON-копія в `files/auto_backups`, відновлення через «Резервна копія → Автоматичні копії». `4-pick-large-icons` і картинки fastlane не перезняті (потрібні кадри 1080×2400).

## Лічильник сповіщень у меню (2026-12-16)

Цифра в шапці «Сповіщення» була завузькою для пальця (22 dp). Тепер кнопки-таблетки по 30 dp, а саме слово «Сповіщення» теж торкається: дотик по ньому або по цифрі розкриває чи згортає список, «×» як було. Лише `NotificationCard`.

## Кнопка очищення сповіщень у меню (2026-12-16)

Замість «×» біля цифри в шапці «Сповіщення» стоїть слово «Очистити»; перший дотик змінює його на «Очистити всі», другий стирає все, як і було. Лише `NotificationCard`.

## Шапка сповіщень у меню, ще раз (2026-12-16)

Цифра більша (15 sp, напівжирна, таблетка 34 dp, насиченіший фон) і стоїть одразу за словом «Сповіщення»; «Очистити» окремо біля правого краю, простим текстом без таблетки. Лише `NotificationCard`.

## Кнопка сортування в рядку вкладок (2026-12-18)

Після #292 кнопка сортування стояла в окремому рядку під вкладками. Тепер, коли панель вкладок зверху над списком, кнопка сидить на її правому краю, на одному рівні з вкладками, а вкладки закінчуються перед нею (поле справа); окремого рядка нема. Без вкладок, з панеллю внизу або під час пошуку кнопка лишається в своєму рядку, як було. Мала правка в `DrawerSortBars` і три виклики `placeSortButton()` (позначені `Fork`) у `DrawerController`; тест `DrawerSortToolbarTest` оновлено.

**Правило, щоб іконки не стрибали (2026-12-20).** Зазор між вкладками й сіткою (`TabHeader.align`) завжди живе в заголовку списку (`listBar`), а не на панелі кнопки сортування: панель стоїть поза списком, що їде під час свайпу вкладок, і зазор, залежний від вкладки, на ній стояв би на місці, поки сусідня вкладка малюється зі старим, і при посадці іконки стрибали б (#296). Тому `DrawerSortBars.show` рахує зазор так само, коли кнопка в рядку вкладок (`inTabBar`), і `peekStrip` бере цей самий прапор. Будь-яка зміна кнопки чи панелі вкладок перевіряється свайпом між «Все» і сусідньою вкладкою, з пошуком угорі й унизу.

## Версія v0.3.6-fork.1.8 (2026-12-22)

`versionCode` 3628, `versionName` `v0.3.6-fork.1.8`. Основа: Supernova v0.3.6 без перейменування на Super Launcher і нових значків (#299). Від форка: переміщення застосунків у категоріях і вкладках та нове меню (#300, #301), куб зі скла (#290, #298), правки майстра першого запуску (#300), налаштування (#302). Нотатки: `fastlane/.../changelogs/3628.txt` і `release-notes/<en|uk|ru>/3628.txt`; `WelcomePlan.NEWS = 5`. APK підписує власник, публікація лише з його ок.

Після релізу: з `jwlei/nebula-launcher` (AGPL-3.0, указати автора) спершу таймери й будильники в пошуку, потім сторінки налаштувань телефона.

## Версія v0.3.6-fork.1.8.1 (2026-12-23)

`versionCode` 3629. Одне виправлення після 1.8: вузька плитка на столі з великими значками могла показати лише один застосунок (`HomeSpread`, #306). `WelcomePlan.NEWS` не піднімали. Випущено раніше тижневого дня на прохання власника.

## Куб у Стрічці знову лише за ефекту «Куб» (2026-12-23)

Правка 4f0a56b6 (Quantum Feed, #290) відв'язала куб Стрічки від ефекту сторінок, і він грав завжди, коли «Стіл їде разом зі стрічкою». Власник повернув старе правило (`FeedController.drawShown`); скло й глибина куба лишаються.

## Док капсулою (2026-12-23)

«Радіус фону» дока тепер до 60 (було 24): краї можна зробити повністю круглими. Зайвий радіус обрізає сама система. Щоб круглими були й нижні кути, увімкніть «Відступ фону від країв». Колір фону дока вже є: «Стиль → Док-панель».

## Невидимий док на екрані категорії не натискається (2026-12-23)

Власник: на екрані категорії внизу дока не видно, а дотик відкриває застосунок. `ScreenBackdrop` лише гасив док (`alpha = 0`), а прозорий вид приймає дотики. Тепер темна смуга лежить над доком, а не під ним, і забирає дотики.

Того ж дня власник попросив: дотик у цьому місці згортає категорію, як стрілка «назад».

## Скло на доці та пошук усередині (2026-12-23)

Два вимикачі під «Радіусом фону» дока. «Скляна кайма та відблиск» (`dock_glass`) кладе на фон дока світлу кайму й відблиск. «Рядок пошуку всередині панелі» (`dock_join_search`) тягне той самий фон так, щоб він лежав і за рядком пошуку над чи під доком (`fork/dock/DockPlate`). Поруч із доком (телефон боком) і з розмиттям Samsung панель не об'єднується; у перегляді налаштувань видно лише скло.

## Вигляд фону дока картками (2026-12-23)

Власник показав вибір фону з Vulcan. «Док-панель → Вигляд фону»: шість карток з картинками (Корпус, Скло, Немає, Прямокутник, Округлений, Картка). Картка лише виставляє звичайні налаштування дока (`fork/dock/DockStyle`), тож їх можна підправити далі. Нові: об'ємний край «Корпус» (`dock_housing`) і «Тінь фону» (`dock_shadow`), обидва в `DockPlate`. «Колір фону» відкриває той самий вибір, що «Стиль → Док-панель». Код Vulcan не брали.

## Літери збоку в меню застосунків (2026-12-23)

Власник попросив, як у Nebula: натиснув літеру — біля неї спливає острівець із застосунками на неї (острівець замість списку обрав власник) (код свій, `fork/drawer`). Налаштування «Літери збоку» (вимкнено за замовчуванням), вкладені «Де літери» (праворуч, ліворуч, або кирилиця й латиниця по різних боках), колонки, непрозорість і затемнення острівця. Латиниця та кирилиця окремо, перемикач A / Я зверху (власник обрав його з трьох варіантів); Ё рахується як Е; усе без літери під «#». Показує й ті застосунки, що лежать у папках. Острівець закривається дотиком повз нього, кнопкою «назад», разом із меню, вкладкою чи пошуком. Смуга заміняє швидке прокручування.
## Кнопки вікна категорій (2026-12-23)

Власник: у «Додати в категорію…» три кнопки ставали стовпчиком і панель кнопок прокручувалася. Коротка кнопка «＋ Нова» у вікнах і капсули (`ThemeOverlay.Fork.CapsuleDialog`).

## Вікно пошуку над меню непрозоре (2026-12-23)

Власник прийняв «Потягнути для пошуку» за друге меню: вікно пошуку було прозоре, і значки меню змішувалися з результатами. Коли вікно відкривається над меню, його тло суцільне.

Потягування для пошуку полегшене: 28dp замість 56dp (власнику було туго).

## Налаштування меню за групами (2026-12-23)

Власник: «щоб знайти можна». У «Меню застосунків» перед «Розкладкою» групи «Пошук» (рядок пошуку, клавіатура, «Потягнути для пошуку») і «Категорії»; «Папки на весь екран» переїхали в «Папки». Списки upstream не змінені, перестановка в `ForkSettings`.
## Перше відкриття категорії було темнішим (2026-12-23)

Смуга тла під екраном категорії рахувала висоту до першої розмітки екрана й накривала все вікно, тож затемнення лягало двічі. Тепер вона міряється після розмітки (`ScreenBackdrop`).

## Світле тло відкритої категорії (2026-12-23)

Власник: папка на столі світла, категорія темна, «має бути вибір». Перемикач у налаштуваннях категорій (вимкнено: темне, як було), `fork/folders/OpenTone`. Діє на екран категорії в меню, на сторінці столу і з плитки. `LauncherPrefs`: лишилось одне вільне місце.

Потягування для пошуку спрацьовувало саме: тепер лише жест, що почався вже в кінці списку, і 40dp.

Під смугою літер відступ 40dp: знак «#» унизу екрана не натискався. Від краю екрана 8dp.

Хвиля літер під пальцем (власник показав приклад з Volna): сусідні літери вигинаються до центру й ростуть, поки палець на смузі.

До хвилі: легка вібрація на кожній новій літері; затемнення острівця за замовчуванням 85% замість 60%.

У острівці шестерня: відкриває налаштування літер (власник їх не знаходив).

## Пошук за абеткою, перший захід (2026-12-23)

Власник: «Літери збоку» незрозуміло. Нові назви (зокрема сторін і абеток), рядки переїхали в групу «Пошук», «Де острівець» (біля літери, знизу, згори), ширша смуга з більшими літерами й тінню, підписи для TalkBack. Вікно з попереднім переглядом і кольорами: другий захід, після релізу.

## Док: виправлення за аудитом (2026-12-23)

Кути панелі не більші, ніж вміщає пошук усередині; світле тло дока перемикає підписи на темні; пошук видно в прев’ю; «Прямокутник» з пошуком до країв. Перемикач «Фон док-панелі» замінено рядком із готовими виглядами («Немає» серед них), налаштування фону під ним без згортання.

## Аудит дня 2026-12-23 і версія v0.3.6-fork.1.9 (3630)

Пошук у панелі дока звужується замість обрізання кутів (повзунок радіуса знову діє весь). Одягання дока винесено з LauncherActivity і прев’ю у fork/dock, правило протягування до пошуку у fork/drawer/PullRule з тестами. «Фон док-панелі» знаходиться пошуком налаштувань при вимкненому доці.

## Острівець як у «Волні» (2026-12-23)

За записом власника: літера й число застосунків на плашках, хрестик поряд із шестернею, тонка кольорова рамка, список позаду розмитий (Android 12+), обрана літера кольорова, хвиля м’якша. Типово 4 колонки й затемнення 60% (збережені налаштування не чіпаються).

## Пошук за абеткою, другий захід (2026-12-23)

Шестерня в острівці відкриває вікно з живим острівцем і налаштуваннями: анімація (плавна, пружина, каскад, вимкнена), колір, колонки, розмір значків, заокруглення, непрозорість, затемнення, підписи. Рух картки повторює запис власника: перетікає з розміру й місця однієї літери в наступну. Усе зберігається в тому ж рядку `drawerLetterOptions`.

## Аудит вікна острівця (2026-12-24)

Затемнення видно в передперегляді; дотик до передперегляду нічого не запускає; у вікні є місце острівця, бік літер і «Скинути вигляд»; розмір значків, заокруглення та підписи є й на сторінці налаштувань; каскад вкладається в ~0,4 с; після закриття вікна острівець повертається; кнопки й літери трохи більші; вікно тісніше на низькому екрані.

## Літери внизу (2026-12-24)

Варіант «Літери внизу»: смужки притиснуті до низу, під великий палець; клітинки нижчі (24dp замість 34dp), щоб було куди опуститися. Коли літер дуже багато, різниця мала.

Місце острівця: додано «У центрі екрана».

## Уся абетка на смужці (2026-12-24)

Варіант «Уся абетка»: A–Z і кирилиця мови застосунку (плюс усі літери, з яких щось починається) та #. Літери без застосунків бліді й не натискаються. Типово, як і було: тільки ті, де є застосунки.

## Знімки для крамниць і README (1.9)

Шість карток із підписами на en-US, uk та ru-RU в `fastlane/metadata/android/*/images/phoneScreenshots`, нова афіша й `featureGraphic.png`. Зняті на емуляторі лише з вільними застосунками (без значків Google, WhatsApp і кнопки Play Store), щоб не було претензій у F-Droid. Усе збирає `tools/make_store_images.py`.

## Значки дій у чотирьох кольорах (2026-12-26)

17 значків `res/drawable/ic_action_*.xml` (файли upstream) замість синьо-червоного зрізу мають чотири кольори плиток значка форка: синій, червоний, бірюзовий, жовтий, по чверті. Під час синхронізації з upstream зберегти; новий значок дії з upstream перефарбувати так само.

## Вкладки з компактним рядом (2026-12-26)

З «Компактний ряд зверху» верхній ряд «Усі» не має ні відступу над собою, ні власного поля 12 dp, а сусідні вкладки вирівнювалися так, ніби мав: значки на них стояли нижче. `DrawerController.tabAlign` тепер це враховує.

## Власна політика приватності (2026-12-26)

`PRIVACY.md` у форка своя, потрібна для Google Play; `about_privacy_url` у `strings.xml` веде на неї. Під час синхронізації з upstream не повертати їхній файл і посилання. Новий дозвіл чи нова передача даних мають бути дописані в таблицю.

## Узяте з Supernova v0.3.7 (2026-12-26)

Перенесено `cherry-pick -x`: вкладки налаштувань згортаються при прокручуванні, пошук лишається зверху (dd2e73c4, у `activity_settings.xml` збережено `tabMaxWidth=0dp`); клавіатура меню починає виїжджати на 25% відкриття (ef1487b7); «Колір підписів» перенесено в редактор стилю головного екрана (cf11e439). Решту 0.3.7 не взято: збірки online/offline, нова політика приватності, значок Play у README.

## Плитки за абеткою (2026-12-26)

Запит з 4PDA: «По алфавиту» в налаштуваннях плитки впорядковує застосунки всередині, а самі плитки доводилося ставити вручну. Тепер у меню плитки й порожнього місця є «Расставить по алфавиту» (`fork/categories/AlphaArrange`): разова дія з підтвердженням, розміри лишаються, «Часті» перші, «Інші» останні. Плитки на головному екрані не чіпає.

## Папки меню за абеткою (2026-12-26)

На сторінці «Групи меню застосунків» у картці папок є рядок «Розставити за абеткою» (коли папок більше однієї): порядок папок стає за назвами, унизу пропонується скасувати. Для тих, хто користується звичайними папками, а не плитками; плитки лишаються у своїх клітинках, вкладки не переставляються.
## Порожнє місце під «Частими» (2026-12-26)

На чистій установці «Часті» ще збирають статистику й показуються смужкою в один рядок, а клітинки під плитки збережені як під велику, тож до перших запусків між ними й категоріями стояли три порожні рядки. Тепер плитки підіймаються в те, чого показана менша плитка не займає (`CellGrid.leftBelow`, далі той самий `closeUp`); збережений розмір не змінюється.

## Кругла папка як у Nova (2026-12-26)
## Значок папки картинками (2026-12-26)

«Значок папки» показує вигляди й форми картинками під передпоказом, як у Nova (прохання з 4PDA): `fork/folders/LookTiles.kt`.
## Дві іконки в круглій папці (2026-12-26)

У «Ring» і «Dense ring» до шести застосунків стоять по колу без значка в середині, що менше їх, то більші; від семи — як було. `FolderIconDrawable.drawFew`.

## Форма папки «Полиця» (2026-12-26)

Низька полиця, на якій стоять застосунки (як «Платформа» в Nova), лише для папок: `IconShape.SHELF`, у значків застосунків її нема (`IconShape.forIcons`).

## Доробки папок (2026-12-26)

«Плотне кільце» з 2–6 застосунками має менші значки; на «Полиці» кільця ставлять значки рядком (три, у плотного чотири); у «Значку папки» спершу кілька форм і «Ще».

## Discover по свайпу (2026-12-26)

Google прибрав стрічку зі сторонніх лаунчерів, тому «Стрічка → Discover по свайпу» ставить жест «свайп вправо» на застосунок Google і вимикає власну стрічку та нескінченне гортання (`fork/feed/DiscoverSwipe.kt`).

## Розмиття шпалер (2026-12-30)

На екрані кадрування картинки з файлів є повзунок «Розмиття». Розмивається сама
картинка (`fork/wallpaper/WallpaperBlur.kt`), а не вікно, тому працює й там, де
система не вміє розмивати. Живі шпалери та вже встановлені шпалери так не
розмиваються: їх треба вибрати файлом.
## Крапки в довгих назвах (2026-12-30)

«Головний екран → Крапки в довгих назвах»: назва, що не вміщається, закінчується на «…», а не згасає. Вимкнено за замовчуванням; знак `.` у `ForkExtras`, малює `ui/FadingTextView.kt`.

## Розмиття в аркуші кольору меню (2026-12-31)

«Стиль → Меню застосунків → Фон»: під непрозорістю є «Розмиття фону» — те саме налаштування, що на сторінці меню (`fork/SheetBlurRow.kt`). Лише там, де телефон розмиває вікна; при 100% непрозорості сірий.

## Badge for ongoing notifications

A switch under Badges, off by default (asked on 4PDA for a VPN). On, an ongoing notification on a channel of
its own badges its app and shows in the menu's notification card, which is upstream's rule (#344). Off, no
ongoing one does. It is packed in `ForkExtras`; `fork/badges/OngoingSwitch` follows it in the listener.
