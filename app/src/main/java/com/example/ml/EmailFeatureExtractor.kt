package com.example.ml

import java.util.Locale
import kotlin.math.min

/**
 * Extracts normalized NLP tokens (unigrams, high-signal bigrams, semantic buckets),
 * sender domain characteristics, and structural email heuristics for Naive Bayes classification.
 */
object EmailFeatureExtractor {

    private val STOP_WORDS = setOf(
        "a", "an", "and", "are", "as", "at", "be", "been", "by", "can", "could", "did", "do",
        "does", "for", "from", "had", "has", "have", "he", "her", "him", "his", "how", "i",
        "if", "in", "into", "is", "it", "its", "just", "me", "my", "no", "not", "of", "on",
        "or", "our", "out", "she", "should", "so", "some", "such", "than", "that", "the",
        "their", "them", "then", "there", "these", "they", "this", "those", "to", "too", "up",
        "us", "was", "we", "were", "what", "when", "where", "which", "who", "will", "with",
        "would", "you", "your", "hi", "hello", "dear", "regards", "thanks", "thank", "please",
        "am", "pm", "about", "also", "been", "being", "but", "get", "got", "let", "like", "may",
        "more", "must", "one", "only", "over", "see", "very", "well", "while", "any", "all"
    )

    private val SUSPICIOUS_TLDS = setOf(
        "xyz", "top", "click", "gq", "tk", "ml", "cf", "ga", "work", "loan", "win", "bid",
        "stream", "download", "review", "buzz", "support", "rest", "icu", "vip"
    )

    private val TRUSTED_CORPORATE_TLDS = setOf("edu", "gov", "org")

    private val URL_SHORTENERS = setOf(
        "bit.ly", "tinyurl.com", "t.co", "goo.gl", "ow.ly", "rb.gy", "is.gd", "shorturl.at", "cutt.ly"
    )

    private val SPOOFED_BRAND_KEYWORDS = listOf(
        "paypal", "amazon", "apple", "microsoft", "google", "netflix", "chase", "wellsfargo",
        "bankofamerica", "dhl", "fedex", "ups", "irs", "coinbase", "binance", "stripe", "metamask"
    )

    private val LEGIT_ROOT_DOMAINS = setOf(
        "paypal.com", "amazon.com", "apple.com", "microsoft.com", "google.com", "netflix.com",
        "chase.com", "wellsfargo.com", "bankofamerica.com", "dhl.com", "fedex.com", "ups.com",
        "irs.gov", "coinbase.com", "binance.com", "stripe.com", "github.com", "slack.com",
        "notion.so", "linear.app", "figma.com", "zoom.us", "delta.com", "united.com", "airbnb.com",
        "spotify.com", "linkedin.com", "salesforce.com", "dropbox.com"
    )

    private val URL_REGEX = Regex("""https?://[^\s<>"')]+|www\.[^\s<>"')]+""", RegexOption.IGNORE_CASE)
    private val IP_URL_REGEX = Regex("""https?://\d{1,3}(?:\.\d{1,3}){3}""")
    private val MONEY_REGEX = Regex("""\$\s?\d[\d,]*(?:\.\d{2})?|USD\s?\d[\d,]*|€\s?\d[\d,]*|\d+\s?(?:BTC|ETH|USDT)""", RegexOption.IGNORE_CASE)
    private val PERCENT_REGEX = Regex("""\b\d{2,3}\s?%\s?(?:off|discount|bonus|return|apy|guaranteed)?""", RegexOption.IGNORE_CASE)
    private val WORD_REGEX = Regex("""[a-zA-Z][a-zA-Z0-9'-]{1,28}""")
    private val EMAIL_DOMAIN_REGEX = Regex("""@([a-zA-Z0-9.-]+\.[a-zA-Z]{2,})""")

    fun extractDomain(sender: String): String {
        val match = EMAIL_DOMAIN_REGEX.find(sender.lowercase(Locale.US))
        if (match != null) return match.groupValues[1].trim('.')
        val cleaned = sender.trim().lowercase(Locale.US)
        return if (cleaned.contains('.') && !cleaned.contains(' ')) cleaned else "unknown.local"
    }

    fun extract(input: EmailInput): ExtractedFeatures {
        val weights = mutableMapOf<String, Float>()
        val signals = mutableListOf<RiskSignal>()
        var heuristicScore = 0f
        var senderScore = 0f

        val domain = extractDomain(input.sender)
        val tld = domain.substringAfterLast('.', "")
        val rootDomain = domain.split('.').takeLast(2).joinToString(".")
        val localPart = input.sender.substringBefore('@', "").lowercase(Locale.US)

        // Add sender domain feature (weighted strongly for online learning when user gives feedback)
        if (domain != "unknown.local") {
            addWeight(weights, "dom:$rootDomain", 2.0f)
            if (domain != rootDomain) {
                addWeight(weights, "dom_full:$domain", 1.2f)
            }
            addWeight(weights, "tld:$tld", 0.8f)
        }

        // Sender local part hints (e.g., security, billing, support, noreply)
        WORD_REGEX.findAll(localPart).forEach { match ->
            val word = match.value.lowercase(Locale.US)
            if (word.length >= 3 && word !in STOP_WORDS) {
                addWeight(weights, "snd:$word", 0.9f)
            }
        }

        // Sender domain heuristics
        if (tld in SUSPICIOUS_TLDS) {
            senderScore += 1.45f
            signals += RiskSignal(
                id = "sig_suspicious_tld",
                title = "High-risk sender TLD",
                detail = "Domain ends in .$tld, frequently used in spam campaigns.",
                logOddsImpact = 1.45f,
                isThreat = true
            )
        } else if (tld in TRUSTED_CORPORATE_TLDS) {
            senderScore -= 0.75f
            signals += RiskSignal(
                id = "sig_trusted_tld",
                title = "Institutional domain",
                detail = "Verified .$tld top-level domain carries lower spam risk.",
                logOddsImpact = -0.75f,
                isThreat = false
            )
        }

        // Brand spoofing detection (e.g. paypal-verify-account.xyz or support@amazon-billing.top)
        val matchedBrand = SPOOFED_BRAND_KEYWORDS.firstOrNull { brand ->
            domain.contains(brand) && rootDomain !in LEGIT_ROOT_DOMAINS
        }
        if (matchedBrand != null) {
            senderScore += 2.35f
            addWeight(weights, "__BRAND_SPOOF__", 1.8f)
            signals += RiskSignal(
                id = "sig_brand_spoof",
                title = "Possible brand spoofing",
                detail = "Domain mentions \"$matchedBrand\" outside its official root domain ($rootDomain).",
                logOddsImpact = 2.35f,
                isThreat = true
            )
        }

        // Excessive hyphens or digits in sender domain
        val domainDigits = domain.count { it.isDigit() }
        val domainHyphens = domain.count { it == '-' }
        if (domainDigits >= 3 || domainHyphens >= 2) {
            senderScore += 0.95f
            signals += RiskSignal(
                id = "sig_domain_noise",
                title = "Synthetic domain pattern",
                detail = "Sender domain contains multiple digits or hyphens ($domain).",
                logOddsImpact = 0.95f,
                isThreat = true
            )
        }

        if (rootDomain in LEGIT_ROOT_DOMAINS && domainHyphens == 0) {
            senderScore -= 1.05f
            signals += RiskSignal(
                id = "sig_known_domain",
                title = "Recognized sender domain",
                detail = "$rootDomain matches a known legitimate service domain.",
                logOddsImpact = -1.05f,
                isThreat = false
            )
        }

        // Tokenize subject (2.1x weight) & body (1.0x weight)
        val subjectTokens = tokenize(input.subject)
        val bodyTokens = tokenize(input.body)

        subjectTokens.forEach { token ->
            addWeight(weights, "sub:$token", 2.0f)
        }
        // Subject bigrams
        subjectTokens.windowed(2, 1, partialWindows = false).forEach { pair ->
            addWeight(weights, "sub_bg:${pair[0]}_${pair[1]}", 1.5f)
        }

        // Body unigrams (capped frequency per email to avoid long spam padding)
        val bodyCounts = bodyTokens.groupingBy { it }.eachCount()
        bodyCounts.forEach { (token, count) ->
            val tf = min(count.toFloat(), 3.0f)
            addWeight(weights, "txt:$token", tf)
        }
        // Body bigrams
        bodyTokens.windowed(2, 1, partialWindows = false)
            .groupingBy { "${it[0]}_${it[1]}" }
            .eachCount()
            .forEach { (bg, count) ->
                addWeight(weights, "bg:$bg", min(count * 0.9f, 1.8f))
            }

        val combinedText = "${input.subject}\n${input.body}"

        // Structural heuristics
        val subjectLetters = input.subject.filter { it.isLetter() }
        val uppercaseRatio = if (subjectLetters.isNotEmpty()) {
            subjectLetters.count { it.isUpperCase() }.toFloat() / subjectLetters.length
        } else 0f

        if (subjectLetters.length >= 10 && uppercaseRatio > 0.55f) {
            val pct = (uppercaseRatio * 100).toInt()
            heuristicScore += 0.9f
            addWeight(weights, "__ALL_CAPS_SUBJ__", 1.0f)
            signals += RiskSignal(
                id = "sig_caps_subject",
                title = "Excessive capitalization",
                detail = "$pct% of subject line letters are uppercase.",
                logOddsImpact = 0.9f,
                isThreat = true
            )
        }

        val exclamationCount = combinedText.count { it == '!' }
        if (exclamationCount >= 3) {
            val impact = min(0.45f + (exclamationCount - 2) * 0.22f, 1.35f)
            heuristicScore += impact
            addWeight(weights, "__MULTI_EXCLAM__", 1.0f)
            signals += RiskSignal(
                id = "sig_exclamations",
                title = "Urgent punctuation density",
                detail = "Detected $exclamationCount exclamation marks across subject and body.",
                logOddsImpact = impact,
                isThreat = true
            )
        }

        // URL analysis
        val urls = URL_REGEX.findAll(combinedText).map { it.value.lowercase(Locale.US) }.toList()
        val hasIpUrl = IP_URL_REGEX.containsMatchIn(combinedText)
        val hasShortener = urls.any { url -> URL_SHORTENERS.any { short -> url.contains(short) } }

        if (hasIpUrl) {
            heuristicScore += 1.9f
            addWeight(weights, "__IP_URL__", 1.5f)
            signals += RiskSignal(
                id = "sig_ip_url",
                title = "Direct IP address link",
                detail = "Link targets a raw IP address instead of a named domain.",
                logOddsImpact = 1.9f,
                isThreat = true
            )
        }
        if (hasShortener) {
            heuristicScore += 1.25f
            addWeight(weights, "__SHORT_URL__", 1.3f)
            signals += RiskSignal(
                id = "sig_short_url",
                title = "Obfuscated short URL",
                detail = "Message contains a link shortener hiding the true destination.",
                logOddsImpact = 1.25f,
                isThreat = true
            )
        }

        val moneyMatches = MONEY_REGEX.findAll(combinedText).count()
        if (moneyMatches >= 2) {
            heuristicScore += 0.65f
            addWeight(weights, "__MULTI_CURRENCY__", 1.1f)
            signals += RiskSignal(
                id = "sig_currency",
                title = "Multiple monetary figures",
                detail = "Contains $moneyMatches currency or crypto amount references.",
                logOddsImpact = 0.65f,
                isThreat = true
            )
        } else if (moneyMatches == 1) {
            addWeight(weights, "__CURRENCY__", 0.5f)
        }

        if (PERCENT_REGEX.containsMatchIn(combinedText)) {
            addWeight(weights, "__PCT_PROMO__", 0.9f)
        }

        // Credential/phishing phrase detection
        val lower = combinedText.lowercase(Locale.US)
        val hasCredentialAsk = listOf(
            "verify your account", "confirm your identity", "enter your password",
            "suspended within 24", "locked within 24", "update your billing",
            "click here immediately", "claim your prize", "seed phrase", "private key",
            "wire transfer", "gift card", "act now", "unusual sign-in"
        ).count { lower.contains(it) }

        if (hasCredentialAsk >= 1) {
            val impact = min(0.75f * hasCredentialAsk, 1.85f)
            heuristicScore += impact
            signals += RiskSignal(
                id = "sig_phish_phrase",
                title = "High-pressure phishing cue",
                detail = "Detected $hasCredentialAsk phrase(s) associated with urgency or credential harvesting.",
                logOddsImpact = impact,
                isThreat = true
            )
        }

        // Unsubscribe link or structured business footer hint (mild safe cue for legitimate newsletters)
        if (lower.contains("pull request") || lower.contains("meeting notes") ||
            lower.contains("standup") || lower.contains("attached agenda") ||
            lower.contains("receipt for") || lower.contains("booking confirmation")
        ) {
            heuristicScore -= 0.7f
            signals += RiskSignal(
                id = "sig_legit_pattern",
                title = "Structured benign context",
                detail = "Contains phrasing typical of routine work, travel, or receipt emails.",
                logOddsImpact = -0.7f,
                isThreat = false
            )
        }

        return ExtractedFeatures(
            senderDomain = domain,
            tokenWeights = weights,
            structuralSignals = signals,
            heuristicLogOdds = heuristicScore.coerceIn(-2.5f, 4.5f),
            senderLogOdds = senderScore.coerceIn(-2.0f, 3.8f),
            uppercaseRatio = uppercaseRatio,
            exclamationCount = exclamationCount,
            urlCount = urls.size
        )
    }

    private fun tokenize(text: String): List<String> {
        return WORD_REGEX.findAll(text.lowercase(Locale.US))
            .map { it.value.trim('\'', '-') }
            .filter { it.length >= 3 && it !in STOP_WORDS }
            .toList()
    }

    private fun addWeight(map: MutableMap<String, Float>, key: String, amount: Float) {
        map[key] = (map[key] ?: 0f) + amount
    }

    fun formatTokenLabel(rawKey: String): Pair<String, String> {
        return when {
            rawKey.startsWith("sub_bg:") -> rawKey.removePrefix("sub_bg:").replace('_', ' ') to "SUBJECT"
            rawKey.startsWith("sub:") -> rawKey.removePrefix("sub:") to "SUBJECT"
            rawKey.startsWith("dom_full:") -> rawKey.removePrefix("dom_full:") to "SENDER"
            rawKey.startsWith("dom:") -> rawKey.removePrefix("dom:") to "SENDER"
            rawKey.startsWith("tld:") -> ".${rawKey.removePrefix("tld:")}" to "SENDER"
            rawKey.startsWith("snd:") -> rawKey.removePrefix("snd:") to "SENDER"
            rawKey.startsWith("bg:") -> rawKey.removePrefix("bg:").replace('_', ' ') to "BODY"
            rawKey.startsWith("txt:") -> rawKey.removePrefix("txt:") to "BODY"
            rawKey == "__ALL_CAPS_SUBJ__" -> "ALL CAPS subject" to "HEURISTIC"
            rawKey == "__MULTI_EXCLAM__" -> "Multiple exclamations" to "HEURISTIC"
            rawKey == "__IP_URL__" -> "Raw IP link" to "HEURISTIC"
            rawKey == "__SHORT_URL__" -> "Shortened URL" to "HEURISTIC"
            rawKey == "__BRAND_SPOOF__" -> "Brand mismatch" to "SENDER"
            rawKey == "__MULTI_CURRENCY__" -> "Multiple currency tags" to "HEURISTIC"
            rawKey == "__CURRENCY__" -> "Currency mention" to "HEURISTIC"
            rawKey == "__PCT_PROMO__" -> "Discount % offer" to "HEURISTIC"
            else -> rawKey to "BODY"
        }
    }
}
