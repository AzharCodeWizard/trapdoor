# Trapdoor

Lightweight Kotlin Multiplatform HTTP interception, live response mocking, JSON patching, fault injection, and cassette replay library—inspired by Chucker, built to mock flows cleanly before responses reach your repository layer.

## Modules

- `trapdoor-core` (Android, iOS, JVM) — canonical HTTP models, priority mock rule engine (sequences, one-shot rules, fault injection, partial JSON patching), sensitive header/JSON redactor, bounded transaction buffer, cURL/Kotlin snippet generator, and unit-test cassette codec.
- `trapdoor-ktor` (Android, iOS, JVM) — `TrapdoorKtorPlugin` for Ktor Client (`3.6.3`) with live interception, response mocking/patching, and in-flight override support.
- `trapdoor-okhttp` (Android, JVM) — `TrapdoorOkHttpInterceptor` for OkHttp (`5.5.1`) and Retrofit apps.
- `trapdoor-ui` (Android, iOS, JVM) — Compose Multiplatform inspector (`TrapdoorHost`, `TrapdoorInspector`) with Traffic list/detail, one-tap Live to Mock editor, Rules manager, and Cassette export/import styled with Warm Drafting Slate (`IBM Plex Sans` + `JetBrains Mono`).
- `trapdoor-no-op` (Android, iOS, JVM) — zero-overhead release stub matching the `trapdoor-core` public API.
- `sample:shared`, `sample:androidApp`, `sample:desktopApp` — runnable demo app exercising live, mocked, patched, and fault-injected Ktor calls.

## Quick Start

```kotlin
Trapdoor.addMockRule {
    name("Retry checkout")
    post(path = "/v1/checkout")
    priority(10)
    respondSequence(
        MockResponseSpec(statusCode = 503, body = """{"error":"busy"}"""),
        MockResponseSpec(statusCode = 200, body = """{"ok":true}""")
    )
}

Trapdoor.addMockRule {
    name("Force Pro user")
    get(path = "/v1/profile")
    respondPatch(set = mapOf("isPro" to "true"))
}

val ktorClient = HttpClient {
    install(TrapdoorKtorPlugin)
}

val okHttpClient = OkHttpClient.Builder()
    .addInterceptor(TrapdoorOkHttpInterceptor())
    .build()

@Composable
fun App() {
    TrapdoorHost(showEdgeHandle = true) {
        MyAppContent()
    }
}
```

On desktop JVM, press `Ctrl + Shift + D` (or `Cmd + Shift + D` on macOS) or call `Trapdoor.open()` to toggle the inspector.

## Run Sample

- Desktop: `./gradlew :sample:desktopApp:run`
- Android: `./gradlew :sample:androidApp:installDebug`

## License

Apache License 2.0. See [LICENSE](LICENSE).
