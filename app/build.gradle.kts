import java.util.Properties

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    `maven-publish`
}

android {
    namespace = "com.rv.framework"
    compileSdk = 34

    sourceSets {
        getByName("main") {
            java.srcDirs("src/main/java", "src/main/kotlin")
        }
    }

    defaultConfig {
        minSdk = 21
        targetSdk = 34

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions {
        jvmTarget = "1.8"
    }
}

dependencies {
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar"))))
    implementation(files("libs/autolib.jar"))
    // 引入 Flutter Engine 依赖（compileOnly）
    // ⚠️ 版本兼容声明：当前使用 Flutter Engine 1.0.0-f73bfc45
    // 消费者需确保宿主 App 的 Flutter Engine 版本与此兼容
    // 如果不使用 EqualizerManager / FlutterChannelManager，可安全排除此依赖
    compileOnly(libs.flutter.embedding.debug)
    implementation(libs.vioserial)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    
    // ViewModel & LiveData 支持
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.livedata.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}

// =============================================================================
// Maven 发布配置 → GitHub Packages
// =============================================================================
// 发布命令: ./gradlew :app:publish
// 认证: 在 local.properties 中配置（已 gitignore，不会提交）:
//         gpr.user=<GitHub用户名>
//         gpr.key=<GitHub Token，需 write:packages 权限>
//       备选: gradle.properties / 环境变量 GITHUB_ACTOR + GITHUB_TOKEN
// =============================================================================

// 解析凭证：local.properties > gradle.properties > 环境变量 > 空字符串
// 注意：local.properties 不在 Gradle 标准属性链中，需要显式读取
fun resolveCredential(property: String, env: String): String {
    // 1) 优先从 local.properties 读取（已 gitignore）
    val localProps = Properties()
    val localFile = rootProject.file("local.properties")
    if (localFile.exists()) {
        localFile.inputStream().use { localProps.load(it) }
        val localValue = localProps.getProperty(property)
        if (!localValue.isNullOrBlank()) return localValue
    }
    // 2) 项目 gradle.properties
    val projectValue = project.findProperty(property) as String?
    if (!projectValue.isNullOrBlank()) return projectValue
    // 3) 环境变量
    val envValue = System.getenv(env)
    if (!envValue.isNullOrBlank()) return envValue
    // 4) 空字符串兜底（避免 Gradle 8.x 配置校验报错）
    return ""
}

val artifactGroupId: String by project
val artifactVersion: String by project

publishing {
    publications {
        create<MavenPublication>("release") {
            groupId = artifactGroupId
            artifactId = "framework"
            version = artifactVersion

            afterEvaluate {
                from(components["release"])
            }

            pom {
                name.set("RvFramework")
                description.set("车机（IVI）Android 中间件库 — 串口通信、MCU 交互、Flutter 桥接、事件总线")
                url.set("https://github.com/DS-Management/rv_framework_repo")

                licenses {
                    license {
                        name.set("The Apache License, Version 2.0")
                        url.set("http://www.apache.org/licenses/LICENSE-2.0.txt")
                    }
                }
            }
        }
    }

    repositories {
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/DS-Management/rv_framework_repo")
            credentials {
                username = resolveCredential("gpr.user", "GITHUB_ACTOR")
                password = resolveCredential("gpr.key", "GITHUB_TOKEN")
            }
        }
    }
}
