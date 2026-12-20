package com.example.data.catalog

import com.example.domain.model.BloatIntel
import com.example.domain.model.PackageCategory
import com.example.domain.model.PartitionType
import com.example.domain.model.SafetyTier

/**
 * Curated offline package safety & intelligence database inspired by
 * Universal Android Debloater Next Generation (UAD-ng), paired with a
 * deterministic heuristic analyzer for unlisted packages.
 */
object BloatCatalog {

    private data class CatalogEntry(
        val tier: SafetyTier,
        val category: PackageCategory,
        val summary: String,
        val impactNote: String
    )

    private val curatedMap: Map<String, CatalogEntry> = mapOf(
        // --- AOSP / Core Critical System (UNSAFE) ---
        "android" to CatalogEntry(
            SafetyTier.UNSAFE, PackageCategory.AOSP_CORE,
            "Core Android Framework (framework-res). Fundamental OS runtime.",
            "Removing causes immediate irreversible bootloop."
        ),
        "com.android.systemui" to CatalogEntry(
            SafetyTier.UNSAFE, PackageCategory.AOSP_CORE,
            "Android System UI: status bar, notifications, lockscreen, and navigation.",
            "Removing renders the interface completely unusable."
        ),
        "com.android.settings" to CatalogEntry(
            SafetyTier.UNSAFE, PackageCategory.AOSP_CORE,
            "Primary Android system settings application.",
            "Removing blocks all device configuration."
        ),
        "com.android.phone" to CatalogEntry(
            SafetyTier.UNSAFE, PackageCategory.AOSP_CORE,
            "Core telephony and cellular radio service stack.",
            "Removing breaks cellular calls, SMS, and mobile data."
        ),
        "com.android.providers.settings" to CatalogEntry(
            SafetyTier.UNSAFE, PackageCategory.AOSP_CORE,
            "Database provider storing global, secure, and system preferences.",
            "Critical OS provider; removing causes bootloop."
        ),
        "com.android.providers.telephony" to CatalogEntry(
            SafetyTier.UNSAFE, PackageCategory.AOSP_CORE,
            "Stores SMS/MMS messages and APN carrier configuration.",
            "Removing breaks cellular data and messaging."
        ),
        "com.android.providers.media" to CatalogEntry(
            SafetyTier.UNSAFE, PackageCategory.AOSP_CORE,
            "MediaStore indexing and scoped storage provider.",
            "Removing breaks gallery, ringtones, camera saving, and file pickers."
        ),
        "com.android.providers.media.module" to CatalogEntry(
            SafetyTier.UNSAFE, PackageCategory.AOSP_CORE,
            "Mainline MediaStore & Photo Picker system module.",
            "Removing breaks file access and media pickers across all apps."
        ),
        "com.android.keychain" to CatalogEntry(
            SafetyTier.UNSAFE, PackageCategory.AOSP_CORE,
            "System cryptographic credential and TLS certificate manager.",
            "Removing breaks VPNs, Wi-Fi EAP, and secure authentication."
        ),
        "com.android.packageinstaller" to CatalogEntry(
            SafetyTier.UNSAFE, PackageCategory.AOSP_CORE,
            "System package installation and removal dialog handler.",
            "Removing prevents installing or uninstalling apps."
        ),
        "com.google.android.packageinstaller" to CatalogEntry(
            SafetyTier.UNSAFE, PackageCategory.AOSP_CORE,
            "Google-signed system package installer & uninstaller handler.",
            "Removing prevents installing or uninstalling apps."
        ),
        "com.android.permissioncontroller" to CatalogEntry(
            SafetyTier.UNSAFE, PackageCategory.AOSP_CORE,
            "Runtime permission prompt and privacy dashboard controller.",
            "Removing breaks runtime permission grants for all apps."
        ),
        "com.google.android.permissioncontroller" to CatalogEntry(
            SafetyTier.UNSAFE, PackageCategory.AOSP_CORE,
            "Google Mainline permission controller module.",
            "Removing breaks runtime permission prompts."
        ),
        "com.android.shell" to CatalogEntry(
            SafetyTier.UNSAFE, PackageCategory.AOSP_CORE,
            "ADB shell endpoint and developer command bridge.",
            "Removing breaks ADB access and recovery commands."
        ),
        "com.android.bluetooth" to CatalogEntry(
            SafetyTier.UNSAFE, PackageCategory.AOSP_CORE,
            "Core Bluetooth hardware service stack.",
            "Removing disables all Bluetooth peripherals and audio."
        ),
        "com.android.networkstack" to CatalogEntry(
            SafetyTier.UNSAFE, PackageCategory.AOSP_CORE,
            "Core DHCP, captive portal, and IP networking stack.",
            "Removing disables Wi-Fi and internet connectivity."
        ),
        "com.google.android.networkstack" to CatalogEntry(
            SafetyTier.UNSAFE, PackageCategory.AOSP_CORE,
            "Google Mainline IP networking and connectivity stack.",
            "Removing disables Wi-Fi and mobile connectivity."
        ),
        "com.android.webview" to CatalogEntry(
            SafetyTier.UNSAFE, PackageCategory.AOSP_CORE,
            "System WebView engine rendering web content inside native apps.",
            "Removing crashes apps relying on embedded web views."
        ),
        "com.google.android.webview" to CatalogEntry(
            SafetyTier.EXPERT, PackageCategory.GOOGLE_SUITE,
            "Android System WebView component provided by Google.",
            "Do not remove unless another WebView provider (e.g. Chrome/Bromite) is active."
        ),
        "com.android.inputmethod.latin" to CatalogEntry(
            SafetyTier.EXPERT, PackageCategory.AOSP_CORE,
            "Default AOSP soft keyboard (IME).",
            "Ensure another keyboard is installed and enabled before removing."
        ),
        "com.google.android.inputmethod.latin" to CatalogEntry(
            SafetyTier.EXPERT, PackageCategory.GOOGLE_SUITE,
            "Gboard — Google Keyboard.",
            "Install and activate an alternative keyboard first or you will have no IME."
        ),

        // --- AOSP / Emulator Safe & Optional Packages ---
        "com.android.egg" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.AOSP_CORE,
            "Hidden Android version Easter Egg mini-game in Settings.",
            "Purely cosmetic novelty; 100% safe to remove."
        ),
        "com.android.dreams.basic" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.MEDIA_UTILITY,
            "Basic Daydream screensaver animations (Colors/Clock).",
            "Only affects screensaver while docked/charging."
        ),
        "com.android.dreams.phototable" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.MEDIA_UTILITY,
            "Photo Table & Photo Frame screensaver.",
            "Safe to remove if you do not use photo screensavers."
        ),
        "com.android.wallpaper.livepicker" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.MEDIA_UTILITY,
            "Live Wallpaper selector utility.",
            "Only needed if you apply animated live wallpapers."
        ),
        "com.android.bookmarkprovider" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.AOSP_CORE,
            "Legacy browser bookmark provider for partner preloads.",
            "Safe to remove; modern browsers maintain their own bookmarks."
        ),
        "com.android.providers.partnerbookmarks" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Preloaded OEM/carrier browser bookmarks database.",
            "Safe to remove; only removes promotional default bookmarks."
        ),
        "com.android.bips" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.MEDIA_UTILITY,
            "Built-in IPP Wi-Fi printing service.",
            "Safe if you never print directly from your phone."
        ),
        "com.android.printspooler" to CatalogEntry(
            SafetyTier.ADVANCED, PackageCategory.MEDIA_UTILITY,
            "Android Print Spooler & Save-as-PDF dialog.",
            "Disabling removes Print and Save as PDF options in apps."
        ),
        "com.android.traceur" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY,
            "System Tracing developer diagnostic recorder.",
            "Only used by developers capturing Perfetto traces."
        ),
        "com.android.stk" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.CARRIER,
            "SIM Toolkit carrier menu applet.",
            "Legacy carrier menu; safe unless your carrier requires SIM banking menus."
        ),
        "com.android.simappdialog" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.CARRIER,
            "Prompts to install carrier companion apps upon SIM insertion.",
            "Safe to remove; stops unwanted carrier app install prompts."
        ),
        "com.android.calllogbackup" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY,
            "Backs up call history to cloud backup transports.",
            "Safe if you do not use cloud call-log sync."
        ),
        "com.android.sharedstoragebackup" to CatalogEntry(
            SafetyTier.ADVANCED, PackageCategory.AOSP_CORE,
            "Legacy OBB/shared storage backup helper for adb backup.",
            "Safe unless using full legacy ADB device backups."
        ),
        "com.android.htmlviewer" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.MEDIA_UTILITY,
            "Minimal offline HTML file viewer.",
            "Safe to remove; standard browsers open HTML files."
        ),
        "com.android.managedprovisioning" to CatalogEntry(
            SafetyTier.ADVANCED, PackageCategory.AOSP_CORE,
            "Enterprise Work Profile and MDM device provisioning.",
            "Safe on personal devices without corporate Work Profiles."
        ),
        "com.android.emergency" to CatalogEntry(
            SafetyTier.EXPERT, PackageCategory.AOSP_CORE,
            "Emergency medical info & SOS dialer shortcut.",
            "Keep enabled if you want lock-screen emergency ICE contacts."
        ),
        "com.android.companiondevicemanager" to CatalogEntry(
            SafetyTier.ADVANCED, PackageCategory.AOSP_CORE,
            "Pairing helper for smartwatches and Bluetooth companion accessories.",
            "Keep if you pair Wear OS watches or fitness trackers."
        ),
        "com.android.quicksearchbox" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.AOSP_CORE,
            "Legacy AOSP Search widget bar.",
            "Safe to remove if unused."
        ),
        "com.android.music" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.MEDIA_UTILITY,
            "Legacy AOSP Music player.",
            "Safe to remove when using a modern audio player."
        ),
        "com.android.gallery3d" to CatalogEntry(
            SafetyTier.ADVANCED, PackageCategory.MEDIA_UTILITY,
            "Stock AOSP photo gallery.",
            "Safe if another gallery app is installed."
        ),
        "com.android.deskclock" to CatalogEntry(
            SafetyTier.ADVANCED, PackageCategory.MEDIA_UTILITY,
            "Stock alarm clock and timer app.",
            "Only remove if replaced by another alarm app."
        ),
        "com.android.calculator2" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.MEDIA_UTILITY,
            "Stock AOSP Calculator.",
            "Safe to remove or replace."
        ),
        "com.android.calendar" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.MEDIA_UTILITY,
            "Stock AOSP Calendar.",
            "Safe to remove if using another calendar client."
        ),
        "com.android.contacts" to CatalogEntry(
            SafetyTier.ADVANCED, PackageCategory.AOSP_CORE,
            "Contacts UI application (data lives in Contacts Storage).",
            "Only remove if using a third-party contacts manager."
        ),
        "com.android.dialer" to CatalogEntry(
            SafetyTier.EXPERT, PackageCategory.AOSP_CORE,
            "Default Phone dialer UI.",
            "Ensure a replacement default dialer is active before removing."
        ),
        "com.android.messaging" to CatalogEntry(
            SafetyTier.ADVANCED, PackageCategory.AOSP_CORE,
            "Default AOSP SMS/MMS messaging app.",
            "Safe if another SMS app is set as default."
        ),
        "com.android.camera2" to CatalogEntry(
            SafetyTier.ADVANCED, PackageCategory.MEDIA_UTILITY,
            "Stock AOSP Camera.",
            "Only remove if another camera app is installed."
        ),
        "com.android.vpndialogs" to CatalogEntry(
            SafetyTier.EXPERT, PackageCategory.AOSP_CORE,
            "VPN connection confirmation prompt dialog.",
            "Removing breaks VPN apps from establishing tunnels."
        ),

        // --- Google Suite & Google Services ---
        "com.google.android.feedback" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY,
            "Google Market Feedback Agent that uploads crash logs and diagnostics.",
            "Safe to remove; stops automatic crash report submission."
        ),
        "com.google.android.partnersetup" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY,
            "Google Partner Setup helper for carrier/OEM app promotions.",
            "Safe to remove after initial device setup."
        ),
        "com.google.android.printservice.recommendation" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.GOOGLE_SUITE,
            "Suggests printer plugin apps on Wi-Fi networks.",
            "Safe to remove; zero impact on daily use."
        ),
        "com.google.android.videos" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.GOOGLE_SUITE,
            "Google TV / Play Movies & TV streaming app.",
            "Safe to remove if you do not stream via Google TV."
        ),
        "com.google.android.apps.youtube.music" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.GOOGLE_SUITE,
            "YouTube Music streaming client.",
            "Safe to remove if using another music player."
        ),
        "com.google.android.apps.tachyon" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.GOOGLE_SUITE,
            "Google Meet / Duo video calling app.",
            "Safe to remove if you do not use Google Meet."
        ),
        "com.google.android.apps.books" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.GOOGLE_SUITE,
            "Google Play Books reader.",
            "Safe to remove."
        ),
        "com.google.android.apps.magazines" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.GOOGLE_SUITE,
            "Google News & Magazines aggregator.",
            "Safe to remove."
        ),
        "com.google.android.apps.podcasts" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.GOOGLE_SUITE,
            "Google Podcasts client.",
            "Safe to remove."
        ),
        "com.google.android.apps.wellbeing" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY,
            "Digital Wellbeing screen-time monitor that continuously tracks app usage.",
            "Safe to remove; can improve background battery usage."
        ),
        "com.google.android.apps.turbo" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY,
            "Device Health Services predicting battery estimates.",
            "Safe to remove; standard Android battery percentage remains unaffected."
        ),
        "com.google.android.apps.restore" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.GOOGLE_SUITE,
            "Initial setup data transfer tool (Android Switch).",
            "Safe to remove once device migration is complete."
        ),
        "com.google.android.marvin.talkback" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.GOOGLE_SUITE,
            "Android Accessibility Suite (TalkBack screen reader).",
            "Safe to remove only if you do not use screen-reader accessibility features."
        ),
        "com.google.android.apps.googleassistant" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.GOOGLE_SUITE,
            "Google Assistant trigger launcher.",
            "Safe to remove if you do not use voice assistant."
        ),
        "com.google.android.youtube" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.GOOGLE_SUITE,
            "Official YouTube video streaming app.",
            "Safe to remove or replace with browser/alternative client."
        ),
        "com.google.android.gm" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.GOOGLE_SUITE,
            "Gmail email client.",
            "Safe to remove if you use another email client."
        ),
        "com.google.android.apps.docs" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.GOOGLE_SUITE,
            "Google Drive cloud storage client.",
            "Safe to remove if you don't use Drive on-device."
        ),
        "com.google.android.apps.photos" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.GOOGLE_SUITE,
            "Google Photos gallery and cloud backup.",
            "Safe to remove if using an offline gallery app."
        ),
        "com.google.android.apps.maps" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.GOOGLE_SUITE,
            "Google Maps navigation.",
            "Safe to remove if using OSMAnd or alternative maps."
        ),
        "com.google.android.keep" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.GOOGLE_SUITE,
            "Google Keep notes app.",
            "Safe to remove."
        ),
        "com.google.android.calendar" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.GOOGLE_SUITE,
            "Google Calendar client.",
            "Safe to remove if using another calendar."
        ),
        "com.google.android.apps.messaging" to CatalogEntry(
            SafetyTier.ADVANCED, PackageCategory.GOOGLE_SUITE,
            "Google Messages (SMS/RCS).",
            "Only remove if another SMS app is installed and set as default."
        ),
        "com.android.chrome" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.GOOGLE_SUITE,
            "Google Chrome web browser.",
            "Safe to remove if another browser (and WebView) is available."
        ),
        "com.google.android.googlequicksearchbox" to CatalogEntry(
            SafetyTier.ADVANCED, PackageCategory.GOOGLE_SUITE,
            "Google App (Discover feed, Lens, Voice search, Assistant backend).",
            "Removing disables Discover feed, Assistant, and Lens search widgets."
        ),
        "com.google.android.as" to CatalogEntry(
            SafetyTier.ADVANCED, PackageCategory.TELEMETRY,
            "Android System Intelligence (Live Caption, Smart Reply, Now Playing).",
            "Safe to remove for privacy; disables Live Caption and Smart Text Selection."
        ),
        "com.google.android.as.oss" to CatalogEntry(
            SafetyTier.ADVANCED, PackageCategory.TELEMETRY,
            "Private Compute Services bridge for Android System Intelligence.",
            "Safe to remove alongside Android System Intelligence."
        ),
        "com.google.android.adservices.api" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY,
            "Android Privacy Sandbox / AdServices API module.",
            "Safe to disable if you want to opt out of Topics/Protected Audience APIs."
        ),
        "com.google.android.ondevicepersonalization.services" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY,
            "On-Device Personalization profiling service.",
            "Safe to disable for reduced background profiling."
        ),
        "com.google.android.gms" to CatalogEntry(
            SafetyTier.UNSAFE, PackageCategory.GOOGLE_SUITE,
            "Google Play Services core runtime (FCM push, auth, Play APIs).",
            "Removing breaks Play Store, push notifications, and most commercial apps."
        ),
        "com.google.android.gsf" to CatalogEntry(
            SafetyTier.UNSAFE, PackageCategory.GOOGLE_SUITE,
            "Google Services Framework account & GSF ID backbone.",
            "Removing breaks Google Play Services and account authentication."
        ),
        "com.android.vending" to CatalogEntry(
            SafetyTier.EXPERT, PackageCategory.GOOGLE_SUITE,
            "Google Play Store app marketplace and licensing verification.",
            "Removing breaks app updates and paid license checks."
        ),
        "com.google.android.gms.location.history" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY,
            "Google Location History timeline tracker.",
            "Safe to remove; does not affect GPS or Maps navigation."
        ),
        "com.google.android.apps.safetyhub" to CatalogEntry(
            SafetyTier.ADVANCED, PackageCategory.GOOGLE_SUITE,
            "Personal Safety (car crash detection & emergency sharing).",
            "Safe to remove if you don't use Personal Safety alerts."
        ),
        "com.google.android.projection.gearhead" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.GOOGLE_SUITE,
            "Android Auto vehicle projection service.",
            "Safe to remove if you do not connect to Android Auto head units."
        ),
        "com.google.android.tts" to CatalogEntry(
            SafetyTier.ADVANCED, PackageCategory.GOOGLE_SUITE,
            "Google Speech Recognition & Text-to-Speech synthesis.",
            "Removing disables voice typing and spoken navigation directions."
        ),
        "com.google.android.apps.nbu.files" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.GOOGLE_SUITE,
            "Files by Google storage cleaner.",
            "Safe to remove; Android's built-in DocumentsUI remains available."
        ),
        "com.google.android.deskclock" to CatalogEntry(
            SafetyTier.ADVANCED, PackageCategory.GOOGLE_SUITE,
            "Google Clock alarm & stopwatch app.",
            "Ensure you have another alarm clock before removing."
        ),

        // --- Samsung One UI Bloat ---
        "com.samsung.android.bixby.agent" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Samsung Bixby Voice Assistant engine.",
            "100% safe to remove; frees RAM and background wakeups."
        ),
        "com.samsung.android.bixby.wakeup" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Bixby hotword microphone listener ('Hi Bixby').",
            "Safe to remove; saves standby battery."
        ),
        "com.samsung.android.bixbyvision.framework" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Bixby Vision camera overlay scanner.",
            "Safe to remove."
        ),
        "com.samsung.android.app.spage" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Samsung Free / Bixby Home news feed swipe pane.",
            "Safe to remove."
        ),
        "com.samsung.android.aremoji" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Samsung AR Emoji 3D avatar studio.",
            "Safe to remove; reclaims substantial storage."
        ),
        "com.samsung.android.ardrawing" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Samsung AR Doodle camera drawing overlay.",
            "Safe to remove."
        ),
        "com.samsung.android.game.gos" to CatalogEntry(
            SafetyTier.ADVANCED, PackageCategory.OEM_BLOAT,
            "Samsung Game Optimizing Service (thermal/FPS throttling daemon).",
            "Often disabled by gamers for peak frame rates; monitor device thermals."
        ),
        "com.samsung.android.game.gametools" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Samsung Game Booster overlay.",
            "Safe to remove."
        ),
        "com.samsung.android.game.gamehome" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Samsung Gaming Hub launcher.",
            "Safe to remove."
        ),
        "com.samsung.android.kidsinstaller" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Samsung Kids stub installer.",
            "Safe to remove."
        ),
        "com.samsung.android.rubin.app" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY,
            "Samsung Customization Service behavioral profiling & analytics.",
            "Safe to remove; significantly reduces background telemetry."
        ),
        "com.samsung.android.app.tips" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Samsung Tips onboarding guide.",
            "Safe to remove."
        ),
        "com.samsung.android.scloud" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Samsung Cloud backup & gallery sync.",
            "Safe if you do not rely on Samsung Cloud backups."
        ),
        "com.samsung.android.samsungpass" to CatalogEntry(
            SafetyTier.ADVANCED, PackageCategory.OEM_BLOAT,
            "Samsung Pass biometric autofill vault.",
            "Safe if using Bitwarden, 1Password, or Google Password Manager."
        ),
        "com.samsung.android.beaconmanager" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY,
            "Nearby BLE beacon scanning for Samsung SmartThings promotions.",
            "Safe to remove."
        ),
        "com.samsung.android.mdx" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Link to Windows / Microsoft Your Phone background bridge.",
            "Safe if you do not link your phone with Windows PC."
        ),
        "com.sec.android.app.sbrowser" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Samsung Internet browser.",
            "Safe to remove if using another browser."
        ),
        "com.sec.android.daemonapp" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Samsung Weather widget background daemon.",
            "Safe to remove if not using the Samsung Weather widget."
        ),

        // --- Xiaomi / MIUI / HyperOS Bloat ---
        "com.miui.analytics" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY,
            "MIUI Analytics telemetry tracker and ad attribution daemon.",
            "Highly recommended to remove for privacy and battery life."
        ),
        "com.miui.msa.global" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY,
            "MIUI System Ads (MSA) ad-serving framework inside system apps.",
            "Highly recommended to remove; eliminates MIUI system ads."
        ),
        "com.miui.daemon" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY,
            "MIUI background diagnostic and usage statistics collector.",
            "Safe to remove."
        ),
        "com.xiaomi.mipicks" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Xiaomi GetApps store pushing promotional app notifications.",
            "Safe to remove when using Play Store / F-Droid."
        ),
        "com.miui.yellowpage" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Xiaomi Yellow Pages caller directory.",
            "Safe to remove."
        ),
        "com.miui.hybrid" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Xiaomi Quick Apps instant web-app framework.",
            "Safe to remove; also reduces background ad triggers."
        ),
        "com.miui.bugreport" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY,
            "MIUI feedback & crash log uploader.",
            "Safe to remove."
        ),
        "com.miui.miservice" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Xiaomi Services & Feedback portal.",
            "Safe to remove."
        ),
        "com.miui.player" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Mi Music player (ad-supported).",
            "Safe to remove."
        ),
        "com.miui.videoplayer" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Mi Video player (ad-supported).",
            "Safe to remove."
        ),
        "com.xiaomi.glgm" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Xiaomi Games promotional game center.",
            "Safe to remove."
        ),
        "com.xiaomi.joyose" to CatalogEntry(
            SafetyTier.ADVANCED, PackageCategory.TELEMETRY,
            "Xiaomi cloud-controlled gaming thermal profile & telemetry daemon.",
            "Safe to remove for privacy; gaming cloud profiles will default to local."
        ),

        // --- OnePlus / Oppo / Realme / ColorOS ---
        "com.heytap.browser" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Oppo/Realme/OnePlus HeyTap Internet Browser.",
            "Safe to remove."
        ),
        "com.heytap.market" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "HeyTap App Market store.",
            "Safe to remove."
        ),
        "com.heytap.cloud" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "HeyTap Cloud backup service.",
            "Safe if you don't use HeyTap Cloud."
        ),
        "com.oplus.crashbox" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY,
            "ColorOS/OxygenOS crash report collector.",
            "Safe to remove."
        ),
        "com.oplus.logkit" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY,
            "OEM debug logging & diagnostic dump utility.",
            "Safe to remove."
        ),
        "com.nearme.statistics.rom" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY,
            "Oppo/Realme ROM telemetry and usage statistics uploader.",
            "Highly recommended to remove."
        ),
        "com.coloros.gamespace" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "ColorOS Games hub overlay.",
            "Safe to remove."
        ),
        "com.oneplus.brickmode" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "OnePlus Zen Mode lock-out timer.",
            "Safe to remove if unused."
        ),

        // --- Social, Partner & Carrier Preloads ---
        "com.facebook.system" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.SOCIAL_PRELOAD,
            "Meta App Installer privileged preload daemon.",
            "Highly recommended to remove; silently updates/reinstalls Meta apps."
        ),
        "com.facebook.appmanager" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.SOCIAL_PRELOAD,
            "Meta App Manager background updater.",
            "Highly recommended to remove; runs persistently even without Facebook installed."
        ),
        "com.facebook.services" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.SOCIAL_PRELOAD,
            "Meta Services background helper.",
            "Highly recommended to remove."
        ),
        "com.facebook.katana" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.SOCIAL_PRELOAD,
            "Facebook preloaded social client.",
            "Safe to remove."
        ),
        "com.netflix.partner.activation" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.SOCIAL_PRELOAD,
            "Netflix OEM partner pre-activation stub.",
            "Safe to remove; does not affect manually installed Netflix."
        ),
        "com.microsoft.appmanager" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.SOCIAL_PRELOAD,
            "Your Phone Companion / Link to Windows preload.",
            "Safe to remove if unused."
        ),
        "com.microsoft.skydrive" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.SOCIAL_PRELOAD,
            "Preloaded Microsoft OneDrive cloud client.",
            "Safe to remove."
        ),
        "com.linkedin.android" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.SOCIAL_PRELOAD,
            "Preloaded LinkedIn client.",
            "Safe to remove."
        ),
        "com.amazon.appmanager" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.SOCIAL_PRELOAD,
            "Amazon OEM silent preload installer.",
            "Highly recommended to remove."
        ),
        "com.amazon.mShop.android.shopping" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.SOCIAL_PRELOAD,
            "Preloaded Amazon Shopping stub.",
            "Safe to remove."
        ),
        "com.vzw.hss.myverizon" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.CARRIER,
            "Verizon account and diagnostic bloatware.",
            "Safe to remove."
        ),
        "com.verizon.mips.services" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.CARRIER,
            "Verizon App Manager silent bloatware installer.",
            "Highly recommended to remove."
        ),
        "com.att.myWireless" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.CARRIER,
            "AT&T account management preload.",
            "Safe to remove."
        ),
        "com.dti.att" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.CARRIER,
            "Digital Turbine / AT&T sponsored app installer.",
            "Highly recommended to remove; installs sponsored games."
        ),
        "com.tmobile.pr.adapt" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.CARRIER,
            "T-Mobile AppSelector / Diagnostic preload.",
            "Highly recommended to remove."
        ),
        "com.ironsrc.aura.tmo" to CatalogEntry(
            SafetyTier.RECOMMENDED, PackageCategory.CARRIER,
            "ironSource Aura carrier ad/app installer.",
            "Highly recommended to remove."
        )
    )

    fun classifyPackage(
        packageName: String,
        isSystemApp: Boolean,
        isPersistent: Boolean,
        partition: PartitionType,
        hasBootReceiver: Boolean,
        syncedOverrides: Map<String, com.example.data.local.UadCatalogEntryEntity> = emptyMap(),
        targetFormFactor: com.example.domain.model.DeviceFormFactor = com.example.domain.model.DeviceFormFactor.PHONE
    ): BloatIntel {
        // Priority 1: Live synced or imported UAD-ng JSON catalog rule
        syncedOverrides[packageName]?.let { synced ->
            val mappedTier = when (synced.removalTier.lowercase()) {
                "recommended" -> SafetyTier.RECOMMENDED
                "advanced" -> SafetyTier.ADVANCED
                "expert" -> SafetyTier.EXPERT
                "unsafe" -> SafetyTier.UNSAFE
                else -> SafetyTier.UNLISTED
            }
            val mappedCat = when (synced.listCategory.lowercase()) {
                "oem" -> PackageCategory.OEM_BLOAT
                "carrier" -> PackageCategory.CARRIER
                "google" -> PackageCategory.GOOGLE_SUITE
                "aosp" -> PackageCategory.AOSP_CORE
                else -> {
                    val lower = packageName.lowercase()
                    if (lower.contains("analytics") || lower.contains("telemetry") || lower.contains("feedback") || lower.contains("diag")) {
                        PackageCategory.TELEMETRY
                    } else {
                        PackageCategory.MISC_SYSTEM
                    }
                }
            }
            val neededBy = synced.neededBy()
            val deps = synced.dependencies()
            val impact = if (neededBy.isNotEmpty()) {
                "Required by: ${neededBy.take(3).joinToString(", ")}${if (neededBy.size > 3) " (+${neededBy.size - 3} more)" else ""}."
            } else {
                mappedTier.guidance
            }
            return BloatIntel(
                safetyTier = mappedTier,
                category = mappedCat,
                summary = synced.description,
                impactNote = impact,
                isCurated = true,
                sourceTag = synced.sourceTag,
                dependencies = deps,
                neededBy = neededBy
            )
        }

        // Priority 1b: Specialized multi-form-factor & extended OEM packs
        FormFactorBloatPacks.lookup(packageName, targetFormFactor)?.let { return it }

        // Priority 2: Exact match in built-in offline catalog
        curatedMap[packageName]?.let { entry ->
            return BloatIntel(
                safetyTier = entry.tier,
                category = entry.category,
                summary = entry.summary,
                impactNote = entry.impactNote,
                isCurated = true,
                sourceTag = "Built-in UAD"
            )
        }

        FormFactorBloatPacks.heuristicMatch(packageName)?.let { return it }

        val lower = packageName.lowercase()

        // Heuristic prefix & keyword classification for unlisted packages
        if (lower.startsWith("com.aura.oobe") || lower.startsWith("com.dti.") ||
            lower.contains("ironsrc") || lower.contains("appselector") ||
            lower.contains("carrierapp") || lower.contains(".vzw.") ||
            lower.contains(".att.") || lower.contains(".tmobile.")
        ) {
            return BloatIntel(
                safetyTier = SafetyTier.RECOMMENDED,
                category = PackageCategory.CARRIER,
                summary = "Detected carrier-bundled installer or promotional preload service.",
                impactNote = "Safe to disable or remove; stops background carrier recommendations.",
                isCurated = false
            )
        }

        if (lower.contains("analytics") || lower.contains("telemetry") ||
            lower.contains("metrics") || lower.contains("feedback") ||
            lower.contains("bugreport") || lower.contains("diag") ||
            lower.contains("logkit") || lower.contains("crashbox") ||
            lower.contains("adservices") || lower.contains("statistics")
        ) {
            return BloatIntel(
                safetyTier = if (isPersistent) SafetyTier.EXPERT else SafetyTier.RECOMMENDED,
                category = PackageCategory.TELEMETRY,
                summary = "Diagnostic, analytics, or telemetry reporting package.",
                impactNote = if (isPersistent) {
                    "Marked persistent by ROM; verify no OEM service depends on it before disabling."
                } else {
                    "Likely safe to disable to reduce background network telemetry."
                },
                isCurated = false
            )
        }

        if (lower.startsWith("com.facebook.") || lower.startsWith("com.meta.") ||
            lower.contains("partner.activation") || lower.contains("preload")
        ) {
            return BloatIntel(
                safetyTier = SafetyTier.RECOMMENDED,
                category = PackageCategory.SOCIAL_PRELOAD,
                summary = "Preloaded partner or social companion stub.",
                impactNote = "Safe to remove if you do not actively use this service.",
                isCurated = false
            )
        }

        if (isPersistent ||
            lower.startsWith("com.android.internal.") ||
            lower.startsWith("com.android.providers.") ||
            lower.startsWith("com.android.server.") ||
            lower.startsWith("com.android.se") ||
            lower.startsWith("com.android.nfc") ||
            lower.startsWith("com.android.wifi") ||
            lower.startsWith("com.google.android.wifi") ||
            lower.contains(".overlay") ||
            partition == PartitionType.APEX
        ) {
            return BloatIntel(
                safetyTier = SafetyTier.UNSAFE,
                category = PackageCategory.AOSP_CORE,
                summary = if (partition == PartitionType.APEX) {
                    "Core Android APEX mainline system module."
                } else if (isPersistent) {
                    "Persistent OS daemon locked in memory by Android runtime."
                } else {
                    "Low-level Android framework provider or hardware interface."
                },
                impactNote = "Do not remove. Critical to system stability and hardware operation.",
                isCurated = false
            )
        }

        if (!isSystemApp) {
            val bootNote = if (hasBootReceiver) {
                "Registers a boot-start receiver; uninstalling reclaims RAM and startup time."
            } else {
                "Standard user-installed application. Can be directly uninstalled on-device."
            }
            return BloatIntel(
                safetyTier = SafetyTier.UNLISTED,
                category = PackageCategory.USER_APP,
                summary = "User-installed application located in /data/app.",
                impactNote = bootNote,
                isCurated = false
            )
        }

        // System OEM apps in /product or /vendor or /system
        val isOemPrefix = lower.startsWith("com.samsung.") || lower.startsWith("com.sec.") ||
            lower.startsWith("com.miui.") || lower.startsWith("com.xiaomi.") ||
            lower.startsWith("com.oplus.") || lower.startsWith("com.heytap.") ||
            lower.startsWith("com.coloros.") || lower.startsWith("com.oneplus.") ||
            lower.startsWith("com.huawei.") || lower.startsWith("com.motorola.")

        if (isOemPrefix) {
            return BloatIntel(
                safetyTier = if (partition == PartitionType.PRODUCT) SafetyTier.ADVANCED else SafetyTier.EXPERT,
                category = PackageCategory.OEM_BLOAT,
                summary = "Manufacturer-bundled system package on ${partition.mountPath}.",
                impactNote = "Inspect components & permissions first; disable before uninstalling to test stability.",
                isCurated = false
            )
        }

        if (lower.startsWith("com.google.android.")) {
            return BloatIntel(
                safetyTier = if (partition == PartitionType.PRODUCT) SafetyTier.ADVANCED else SafetyTier.EXPERT,
                category = PackageCategory.GOOGLE_SUITE,
                summary = "Google system component installed on ${partition.mountPath}.",
                impactNote = "Check dependencies before disabling; disabling is safer than uninstalling.",
                isCurated = false
            )
        }

        return BloatIntel(
            safetyTier = SafetyTier.EXPERT,
            category = PackageCategory.MISC_SYSTEM,
            summary = "System package installed in ${partition.mountPath}.",
            impactNote = "Unlisted system component. Review permissions and components before taking action.",
            isCurated = false
        )
    }
}
