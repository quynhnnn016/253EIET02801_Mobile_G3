import java.util.Properties
import java.net.NetworkInterface
import java.net.Inet4Address

plugins {
    alias(libs.plugins.android.application)
}

// Chỉ apply google-services khi đã có file cấu hình Firebase (google-services.json).
// Nhờ đó project vẫn build được khi teammate chưa tải file này về.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
} else {
    logger.warn("google-services.json not found in app/ — Firebase (FCM) will be disabled in this build.")
}

fun getLocalIpAddress(): String {
    try {
        val interfaces = NetworkInterface.getNetworkInterfaces()
        while (interfaces.hasMoreElements()) {
            val iface = interfaces.nextElement()
            if (iface.isLoopback || !iface.isUp) continue
            val addresses = iface.inetAddresses
            while (addresses.hasMoreElements()) {
                val addr = addresses.nextElement()
                if (addr is Inet4Address && !addr.isLoopbackAddress) {
                    val ip = addr.hostAddress
                    // Ưu tiên dải IP phổ biến của Wifi/LAN
                    if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) {
                        return ip
                    }
                }
            }
        }
    } catch (e: Exception) {
        // ignore
    }
    return "10.0.2.2" // Mặc định cho Emulator nếu không tìm thấy
}

val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localPropertiesFile.inputStream().use { stream ->
        localProperties.load(stream)
    }
}

// Ưu tiên lấy từ local.properties, nếu không có thì tự động dò tìm IP máy tính
val localIp = localProperties.getProperty("api.local_ip") ?: getLocalIpAddress()

android {
    namespace = "com.group3.lostnfoundapplication"
    compileSdk = 36

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        applicationId = "com.group3.lostnfoundapplication"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "LOCAL_IP", "\"$localIp\"")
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
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    // AndroidX
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.browser)

    // Retrofit2 + Gson Converter
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.gson)

    // Glide (image loading)
    implementation(libs.glide)
    annotationProcessor(libs.glide.compiler)

    // ZXing Android Embedded (QR / barcode scanner)
    implementation(libs.zxing.android.embedded)

    // Socket.IO client (chat realtime)
    implementation(libs.socket.io.client) {
        exclude(group = "org.json", module = "json")
    }

    // Firebase Cloud Messaging (push notification broadcast)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)

    // Tests
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}