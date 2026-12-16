# qjs4j

[![Build and Test](https://github.com/caoccao/qjs4j/workflows/Build/badge.svg)](https://github.com/caoccao/qjs4j/actions) [![Maven Central](https://img.shields.io/maven-central/v/com.caoccao.qjs4j/qjs4j)](https://central.sonatype.com/artifact/com.caoccao.qjs4j/qjs4j) [![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](https://opensource.org/licenses/Apache-2.0)

qjs4j is a native Java implementation of QuickJS - a complete reimplementation of the QuickJS
JavaScript engine in pure Java, with zero external dependencies.

### Features Beyond QuickJS

qjs4j includes features not present in the original QuickJS:

- **Float16Array**: IEEE 754 half-precision (16-bit) floating point typed array support
- **ES2024 Features**: Promise.withResolvers, Object.groupBy, Map.groupBy
- **ShadowRealm (runtime-gated)**: Proposal feature support for test262 compatibility, enabled via `JSRuntimeOptions.setShadowRealmEnabled(true)`
- **Module System**: ES6 modules with dynamic `import()` — see the limitation below. Modules are
  located and read only through the host hook `JSRuntimeOptions.setModuleLoader(IJSModuleLoader)`;
  a runtime without a loader loads no module, so scripts get no file-system access by default.
  `JSFileSystemModuleLoader` loads from disk, and `new JSFileSystemModuleLoader(root)` refuses
  anything whose real path is outside `root`. The command-line interpreter installs an unrestricted
  file-system loader.
- **Microtask Queue**: Full ES2020-compliant microtask infrastructure
- **Internationalization (Intl)**: `Collator`, `DateTimeFormat`, `DisplayNames`, `DurationFormat`,
  `ListFormat`, `Locale`, `NumberFormat`, `PluralRules`, `RelativeTimeFormat`, `Segmenter`
- **Temporal (runtime-gated)**: enabled via `JSRuntimeOptions.setTemporalEnabled(true)`
- **Top-level await**: `await` at module scope

## Documentation

- **[Tutorials](docs/tutorials/README.md)**: Learn to embed JavaScript in Java, from a first expression to a checkout built with ES modules
- **[Features](docs/migration/FEATURES.md)**: Complete list of implemented JavaScript features

## Installation

### Gradle (Kotlin DSL)

```kotlin
dependencies {
    implementation("com.caoccao.qjs4j:qjs4j:0.2.0")
}
```

### Gradle (Groovy DSL)

```groovy
dependencies {
    implementation 'com.caoccao.qjs4j:qjs4j:0.2.0'
}
```

### Maven

```xml
<dependency>
    <groupId>com.caoccao.qjs4j</groupId>
    <artifactId>qjs4j</artifactId>
    <version>0.2.0</version>
</dependency>
```

## Quick Start

### Android 10 (API 29)

This fork includes Android compatibility changes on top of upstream `98b90156` (0.3.0).
Build this checkout with `./gradlew jar` and use the resulting `build/libs/qjs4j-0.3.0.jar`;
the Maven Central versions above do not include these fork changes.

Android applications must use a toolchain that supports Java 17 bytecode and core library
desugaring. The optional `android-smoke` module uses AGP 9.5.3 and the following configuration:

```kotlin
android {
    defaultConfig { minSdk = 29 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }
}

dependencies {
    implementation(files("libs/qjs4j-0.3.0.jar"))
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
}
```

Desugaring supplies the newer collection, string and time APIs used by the engine, as well
as Java language support. Raw Java 17 class files cannot be loaded directly by Android.
Atomic operations use locks on all platforms, and `Atomics.isLockFree()` returns `false`.
Intl and Temporal use platform locale, calendar and time-zone data, so formatted output can
differ from a desktop JDK.

With Android SDK platform 35 installed and `ANDROID_HOME` configured, build both the DEX
application and its instrumentation tests:

```bash
./gradlew -PandroidSmoke=true :android-smoke:assembleDebug :android-smoke:assembleDebugAndroidTest
./gradlew -PandroidSmoke=true -PandroidSmokeBuildType=release :android-smoke:assembleRelease :android-smoke:assembleReleaseAndroidTest
```

On an API 29 device or emulator, run `:android-smoke:connectedDebugAndroidTest` with
`-PandroidSmoke=true`. For the R8-optimized build, run `:android-smoke:connectedReleaseAndroidTest`
with both `-PandroidSmoke=true` and `-PandroidSmokeBuildType=release`. The module is excluded
from normal desktop builds. On Windows, use `gradlew.bat` for these commands.

### Java

```java
import com.caoccao.qjs4j.core.*;

// Create a JavaScript runtime and a context in it; closing them releases what they hold
try (JSRuntime runtime = new JSRuntime(); JSContext context = runtime.createContext()) {
    // Evaluate JavaScript code
    JSValue result = context.eval("2 + 2");
    System.out.println(result); // 4

    // Work with objects
    JSValue obj = context.eval("({ name: 'qjs4j', version: '1.0' })");
    if (obj instanceof JSObject jsObj) {
        JSValue name = jsObj.get("name");
        System.out.println(name); // qjs4j
    }

    // Use modern JavaScript features
    JSValue promise = context.eval("Promise.resolve(42)");
    // Process microtasks to settle promises
    context.processMicrotasks();
}
```

## Building from source

```bash
./gradlew build
```

Java formatting is enforced by Spotless with Eclipse JDT. Run `./gradlew spotlessApply` to format sources and sort members, or `./gradlew spotlessCheck` to verify them without editing files. Both `build` and `check` include the formatting check. The formatter uses four-space indentation and the member order `SF,SI,F,I,C,M,SM,T`, with field sorting enabled; its settings are in `build.gradle.kts` and `config/eclipse-java-formatter.properties`.

The Gradle toolchain compiles and tests against JDK 17 wherever the build is launched from, so a
JDK 17 installation must be discoverable (Gradle will provision one if it is not). The Gradle 9.9.2
wrapper runs on JDK 17 through 27. Set `JAVA_HOME` to a supported JDK when launching the build.

Test JVM: `./gradlew test -PtestJavaVersion=21` runs the suite on JDK 21 instead of 17, and
`-PtestJavaVersion=25` on JDK 25. Atomic operations use the same lock-based implementation
across supported JDKs and Android.

## Architecture

qjs4j is organized into modular packages:

- **core** contains the public Java API for runtimes, contexts, JavaScript values, native functions and property descriptors. Its subpackages group engine features such as module loading, script evaluation and global built-in initialization.
- **vm**: Virtual machine with bytecode execution and stack management
- **builtins** groups JavaScript constructors, prototypes, and their shared operations by family. For example, `builtins.array` contains the array and typed array operations, and `builtins.iterator` contains iterators and generators.
- **compiler**: Parser, lexer, bytecode compiler, and AST

Key technical features:
- Shape-based optimization with hidden classes
- Proper SameValueZero equality for Map/Set
- Complete iterator and async iterator protocols
- Full prototype-based inheritance
- Ephemeron-correct `WeakMap`/`WeakSet`: entries live on the key, so a value cannot keep its own
  key alive

## License

Apache License 2.0 - see [LICENSE](LICENSE) file for details.
