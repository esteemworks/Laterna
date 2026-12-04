# Third-party notices

Laterna contains the work of others. Each keeps its own license; the full texts come with the projects linked below.
Read from the release build's dependencies (`stlaternaReleaseRuntimeClasspath`) and their published license entries,
04.12.2026.

## The base

| Project | License |
| --- | --- |
| [SmartTube](https://github.com/yuliskov/SmartTube), with MediaServiceCore and SharedModules, by yuliskov | MIT |
| ExoPlayer 2.10.6 (Amazon port), Leanback 1.0.0, chatkit, filepicker-lib, slidableactivity (copies in this repository) | Apache 2.0 |
| doubletapplayerview by Viktor Krez (copy in this repository) | MIT |
| Bricolage Grotesque (font) | SIL Open Font License 1.1, text in `smarttubetv/src/main/assets/licenses` |

## Libraries

| Library | License |
| --- | --- |
| AndroidX, Material Components, Flexbox | Apache 2.0 |
| Kotlin standard library, kotlinx coroutines | Apache 2.0 |
| OkHttp, Okio, Retrofit, logging interceptor, okhttp-brotli, okhttp-dnsoverhttps | Apache 2.0 |
| Gson, Guava, error-prone annotations, J2ObjC annotations, JSR 305 | Apache 2.0 |
| RxJava 1 and 2, RxAndroid 1 and 2 | Apache 2.0 |
| Glide 4.11 with its decoders, GlideWebpDecoder | BSD 2-Clause and Apache 2.0 |
| Cronet (Chromium network stack), cronet-okhttp | BSD 3-Clause (Chromium and its built-in dependencies), Apache 2.0 |
| Protocol Buffers javalite | BSD 3-Clause |
| Conscrypt, NetCipher, json-path, json-smart, accessors-smart, DiskLruCache, ProcessPhoenix, okhttpprofiler, speech (gotev), 52Kit | Apache 2.0 |
| nanojson | MIT or Apache 2.0 |
| dnsjava | BSD 2-Clause |
| Brotli decoder, SLF4J API, Checker Framework qualifiers | MIT |
| QR Code generator library 1.8.0 by Project Nayuki | MIT |
| ASM 5 | BSD 3-Clause |
| Reactive Streams | CC0 |
| J2V8 6.2.1 | Eclipse Public License 1.0. Unmodified; its source is at [eclipsesource/J2V8](https://github.com/eclipsesource/J2V8) |
| com.florianingerl.util.regex 1.1.11 | Its repository says MIT, its published package says GPL 2. The code is derived from OpenJDK's `java.util.regex`, whose files carry GPL 2 with the Classpath Exception. Unmodified; its source is at [florianingerl/com.florianingerl.util.regex](https://github.com/florianingerl/com.florianingerl.util.regex) |

The regex library is used by SmartTube's modules for one pattern when reading YouTube's player (`NSigExtractor`).
