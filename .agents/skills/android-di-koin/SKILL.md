---
name: android-di-koin
description: |
  Koin dependency injection setup for Android - module definitions per layer, ViewModel injection, assembling modules in :app, WorkManager DI, and koinViewModel() in composables. Use this skill whenever setting up Koin, defining a DI module, providing a repository or ViewModel, injecting a dependency, or starting Koin from the Android Application class. Trigger on phrases like "set up Koin", "add a Koin module", "inject a dependency", "DI module", "koinViewModel", "provide a ViewModel", "startKoin", or "single/viewModel/factory".
---

# Android Dependency Injection (Koin)

## Principles

- One Koin module per feature layer — create it only if there are dependencies to provide.
- Modules are assembled in `:app`, never in feature modules themselves.
- Platform dependencies (`Context`, OkHttp engine, Room builder, DataStore path) are provided directly using `androidContext()`.
- In Compose root composables, always inject ViewModels via `koinViewModel()`.

---

## Dependencies

| Layer / Module | Artifact | Provides |
|---|---|---|
| Core / Data | `io.insert-koin:koin-core` | `module`, `singleOf`, `factoryOf`, `bind`, `startKoin` |
| Android | `io.insert-koin:koin-android` | `androidContext()`, `androidLogger()` |
| Presentation (Compose) | `io.insert-koin:koin-androidx-compose` | `koinInject()`, `koinViewModel()`, `viewModelOf` |
| Background (optional) | `io.insert-koin:koin-androidx-workmanager` | `workerOf`, `worker`, `workManagerFactory()` |

Imports:

```kotlin
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.viewModelOf        // viewModelOf / viewModel { }
import org.koin.androidx.compose.koinViewModel    // koinViewModel()
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
```

---

## Module Definitions

Prefer the constructor-reference overloads (`singleOf`, `viewModelOf`, `factoryOf`) — they are more concise and let Koin resolve parameters automatically. Only fall back to the lambda overloads (`single { ... }`, `viewModel { ... }`, `factory { ... }`) when constructor injection alone is not enough, e.g. when you need to call a factory method, pass a named/qualified dependency, or do post-construction setup.

### Data layer module

```kotlin
// feature:notes:data
val notesDataModule = module {
    singleOf(::RoomNoteRepository) { bind<NoteRepository>() }
}
```

### Presentation layer module

```kotlin
// feature:notes:presentation
val notesPresentationModule = module {
    viewModelOf(::NoteListViewModel)
    viewModelOf(::NoteDetailViewModel)
}
```

### Core data module (example)

```kotlin
// core:data
val coreDataModule = module {
    single<HttpClientEngine> { OkHttp.create() }
    single { createDataStore(androidContext()) }

    // singleOf works when the class has a single injectable constructor
    singleOf(::SessionPreferences)

    // Lambda overload needed here — calling a factory method, not a constructor
    single { HttpClientFactory.create(get()) }
}
```

---

## Assembly in `:app`

Start Koin once in your `Application` class's `onCreate()`:

```kotlin
// :app
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger()
            androidContext(this@App)
            modules(
                // core
                coreDataModule,
                // features
                notesDataModule,
                notesPresentationModule,
                authDataModule,
                authPresentationModule,
                // ...
            )
        }
    }
}
```

Register `App` in `AndroidManifest.xml` via `android:name=".App"`.

---

## Injecting in Composables

Always use `koinViewModel()` in Root composables:

```kotlin
@Composable
fun NoteListRoot(
    onNavigateToDetail: (String) -> Unit,
    viewModel: NoteListViewModel = koinViewModel()
) { ... }
```

Never pass ViewModels down the composable tree — inject at the Root level only.

`koinViewModel()` comes from `org.koin.androidx.compose` and a `SavedStateHandle` constructor parameter is resolved automatically by `viewModelOf`.

---

## Scoping Rules

| Scope | Preferred form | Fallback form | When to use |
|---|---|---|---|
| Singleton | `singleOf(::Impl) { bind<Interface>() }` | `single { ... }` | One instance for the app lifetime (repositories, HttpClient, DB) |
| ViewModel | `viewModelOf(::MyViewModel)` | `viewModel { ... }` | ViewModel instances scoped to their lifecycle |
| Factory | `factoryOf(::Impl)` | `factory { ... }` | New instance on every injection (rare — prefer singleton or ViewModel) |

Use the `*Of` constructor-reference form by default. Only use the lambda form when you cannot express the binding with a constructor reference (factory methods, named qualifiers, manual setup).

---

## Naming Conventions

| Thing | Convention | Example |
|---|---|---|
| Koin module | `<feature><Layer>Module` | `notesDataModule`, `notesPresentationModule` |

---

## Worker DI

WorkManager worker bindings (`workerOf(::MyWorker)` / `worker { }`) go into the feature's data module (or dedicated background module), and `workManagerFactory()` is called inside `startKoin { ... }` in `Application.onCreate()`. For full WorkManager setup, see the **android-background** skill.

---

## Checklist: Adding DI for a New Feature

- [ ] Define `val <feature>DataModule = module { ... }` in `feature:data`
- [ ] Define `val <feature>PresentationModule = module { ... }` in `feature:presentation`
- [ ] Register the modules in `:app`'s `startKoin { modules(...) }`
- [ ] Use `koinViewModel()` in all Root composables
