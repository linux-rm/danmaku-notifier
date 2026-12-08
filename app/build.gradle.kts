import java.util.Properties
import java.io.File
plugins {
	alias(libs.plugins.android.application)
	alias(libs.plugins.compose.compiler)
}
android {
	namespace = "com.linuxrm.danmaku.notifier"
	compileSdk = 37
	compileSdkMinor = 2
	defaultConfig {
		applicationId = "com.linuxrm.danmaku.notifier"
		minSdk = 24
		targetSdk = 37
		versionCode = 1
		versionName = "1.0"
	}
	val localProperties = Properties()
	val localFile = rootProject.file("local.properties")
	if (localFile.exists()) {
		localProperties.load(localFile.inputStream())
	}
	val customKeystore = File(System.getProperty("user.home"), "my-release-key.jks")
	val hasSigningKey = customKeystore.exists() && localProperties.containsKey("KEYSTORE_PASS")
	if (hasSigningKey) {
		signingConfigs.create("release") {
			enableV2Signing = true
			enableV3Signing = true
			storeFile = customKeystore
			storePassword = localProperties.getProperty("KEYSTORE_PASS")
			keyPassword = localProperties.getProperty("KEY_PASS")
			keyAlias = localProperties.getProperty("KEY_ALIAS")
		}
	}
	buildFeatures {
		compose = true
	}
	compileOptions {
		sourceCompatibility = JavaVersion.VERSION_21
		targetCompatibility = JavaVersion.VERSION_21
	}
	buildTypes {
		release {
			isDebuggable = false
			isMinifyEnabled = true
			isShrinkResources = true
			if (hasSigningKey) {
				signingConfig = signingConfigs.getByName("release")
			}
			proguardFiles(
				getDefaultProguardFile("proguard-android-optimize.txt"),
				"proguard-rules.pro",
			)
		}
	}
	packaging {
		resources {
			excludes += setOf(
				"/META-INF/*.version",
				"/META-INF/*.kotlin_module",
				"/META-INF/androidx/**",
				"/DebugProbesKt.bin",
				"/kotlin-tooling-metadata.json"
			)
		}
	}
}
dependencies {
	implementation(platform(libs.androidx.compose.bom))
	implementation(libs.androidx.compose.ui)
	implementation(libs.androidx.compose.ui.graphics)
	implementation(libs.androidx.compose.ui.tooling.preview)
	implementation(libs.androidx.compose.material3)
	implementation(libs.androidx.activity.compose)
	implementation(libs.material)
	implementation(libs.androidx.core.ktx)
	implementation(libs.androidx.compose.material.icons.core)
}
