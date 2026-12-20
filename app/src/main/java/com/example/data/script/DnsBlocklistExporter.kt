// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example.data.script

import com.example.domain.model.DevicePackage
import com.example.domain.model.DnsExportFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Maps detected PurgeOS tracker, ad, and telemetry SDK labels to real
 * DNS domains for Pi-hole, AdGuard Home, NextDNS, RethinkDNS, or hosts files.
 */
object DnsBlocklistExporter {

    private val trackerDomainMap: Map<String, List<String>> = mapOf(
        "MIUI Analytics" to listOf("tracking.miui.com", "data.mistat.xiaomi.com", "data.mistat.intl.xiaomi.com", "sdkconfig.ad.xiaomi.com"),
        "MIUI System Ads" to listOf("ad.xiaomi.com", "api.ad.xiaomi.com", "globalapi.ad.xiaomi.com", "sdkconfig.ad.intl.xiaomi.com"),
        "Samsung Rubin" to listOf("rubin.samsung.com", "config.samsungads.com", "events.samsungads.com"),
        "Samsung DiagMon" to listOf("dc.di.atlas.samsung.com", "dls-udc.dqa.samsung.com", "smetrics.samsung.com"),
        "Amazon Ads" to listOf("aax.amazon-adsystem.com", "c.amazon-adsystem.com", "device-metrics-us.amazon.com", "fls-na.amazon.com"),
        "AppsFlyer" to listOf("t.appsflyer.com", "attr.appsflyer.com", "events.appsflyer.com", "launches.appsflyer.com"),
        "Adjust" to listOf("app.adjust.com", "analytics.adjust.com", "gdpr.adjust.com"),
        "AppLovin" to listOf("d.applovin.com", "ms.applovin.com", "rt.applovin.com"),
        "ironSource" to listOf("init.supersonicads.com", "logs.supersonic.com", "outcome-ssp.supersonicads.com"),
        "ironSource Aura" to listOf("aura.ironsrc.com", "api.ironsrc.com"),
        "Digital Turbine" to listOf("cdn.digitalturbine.com", "api.digitalturbine.com"),
        "Unity Ads" to listOf("ads.unity3d.com", "config.unityads.unity3d.com", "auction.unityads.unity3d.com"),
        "Unity Services" to listOf("cdp.cloud.unity3d.com", "events.data.unity3d.com"),
        "Pangle / ByteDance Ads" to listOf("api-access.pangolin-sdk-toutiao.com", "log.byteoversea.com"),
        "Vungle / Liftoff" to listOf("ads.api.vungle.com", "events.api.vungle.com"),
        "InMobi" to listOf("config.inmobi.com", "telemetry.sdk.inmobi.com"),
        "Chartboost" to listOf("live.chartboost.com", "da.chartboost.com"),
        "Mintegral" to listOf("net.rayjump.com", "analytics.rayjump.com"),
        "Meta Audience Network" to listOf("graph.facebook.com", "an.facebook.com"),
        "Meta App Events" to listOf("connect.facebook.net", "pixel.facebook.com"),
        "Meta Analytics" to listOf("graph.facebook.com"),
        "Firebase Analytics" to listOf("app-measurement.com", "firebase-settings.crashlytics.com"),
        "Google Measurement" to listOf("app-measurement.com", "google-analytics.com"),
        "Google AdMob" to listOf("googleads.g.doubleclick.net", "pagead2.googlesyndication.com", "adservice.google.com"),
        "Google Ads" to listOf("googleads.g.doubleclick.net", "pagead2.googlesyndication.com"),
        "Crashlytics" to listOf("firebase-settings.crashlytics.com", "reports.crashlytics.com"),
        "Mixpanel" to listOf("api.mixpanel.com", "decide.mixpanel.com"),
        "Amplitude" to listOf("api.amplitude.com", "api2.amplitude.com"),
        "Flurry Analytics" to listOf("data.flurry.com", "analytics.flurry.com"),
        "Segment" to listOf("api.segment.io", "cdn.segment.com"),
        "Braze" to listOf("sdk.iad-01.braze.com", "sdk.iad-03.braze.com"),
        "Braze / Appboy" to listOf("sdk.iad-01.braze.com"),
        "OneSignal" to listOf("api.onesignal.com", "onesignal.com"),
        "Branch Metrics" to listOf("api2.branch.io", "bnc.lt"),
        "Kochava" to listOf("control.kochava.com", "kvinit-prod.api.kochava.com"),
        "Singular" to listOf("sdk-api-v1.singular.net"),
        "CleverTap" to listOf("in1.clevertap-prod.com", "eu1.clevertap-prod.com"),
        "MoEngage" to listOf("sdk-01.moengage.com"),
        "AppMetrica" to listOf("startup.mobile.yandex.net", "report.appmetrica.yandex.net"),
        "Huawei HMS Analytics" to listOf("metrics.data.hicloud.com", "logservice.hicloud.com"),
        "Criteo" to listOf("bidder.criteo.com", "static.criteo.net"),
        "Datadog" to listOf("logs.browser-intake-datadoghq.com"),
        "New Relic" to listOf("mobile-collector.newrelic.com"),
        "Sentry" to listOf("o0.ingest.sentry.io")
    )

    private val baselineTelemetryDomains = listOf(
        "adservice.google.com",
        "tracking.miui.com",
        "metrics.data.hicloud.com",
        "device-metrics-us.amazon.com"
    )

    fun domainsForTrackers(trackers: Collection<String>): List<String> {
        return trackers
            .flatMap { trackerDomainMap[it].orEmpty() }
            .distinct()
            .sorted()
    }

    fun domainsForPackages(packages: List<DevicePackage>): List<String> {
        val detected = packages.flatMap { it.risk.detectedTrackers }
        val resolved = domainsForTrackers(detected)
        return if (resolved.isNotEmpty()) resolved else baselineTelemetryDomains
    }

    fun exportBlocklist(
        packages: List<DevicePackage>,
        format: DnsExportFormat,
        title: String = "PurgeOS Telemetry Shield"
    ): String {
        val domains = domainsForPackages(packages)
        val ts = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        return buildString {
            appendLine("# $title")
            appendLine("# Format: ${format.label} | Domains: ${domains.size} | Generated: $ts")
            appendLine("# Compatible with NextDNS, AdGuard Home, Pi-hole, RethinkDNS & NetGuard")
            appendLine("# License: MIT — https://github.com/Konstrukturmx")
            appendLine()
            domains.forEach { domain ->
                when (format) {
                    DnsExportFormat.ADGUARD_NEXTDNS -> appendLine("||$domain^")
                    DnsExportFormat.PIHOLE_DOMAINS -> appendLine(domain)
                    DnsExportFormat.HOSTS_FILE -> appendLine("0.0.0.0 $domain")
                    DnsExportFormat.RETHINK_DOMAINS -> appendLine(domain)
                }
            }
        }.trimEnd()
    }
}
